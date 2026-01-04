package pl.edu.pk.securenotepad.ui.main;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import pl.edu.pk.securenotepad.R;
import pl.edu.pk.securenotepad.ui.util.PasswordDialog;

/**
 * MainActivity - główny ekran aplikacji.
 * Wyświetla zaszyfrowaną notatkę i umożliwia jej edycję.
 */
public class MainActivity extends AppCompatActivity {
    
    private EditText etNoteContent;
    private Button btnSave;
    private Button btnClear;
    private ProgressBar progressBar;
    private MainViewModel viewModel;
    
    // Activity Result Launchers dla file picker
    private ActivityResultLauncher<String> exportFileLauncher;
    private ActivityResultLauncher<String[]> importFileLauncher;

    // Tymczasowe hasło do eksportu (przechowywane między callback'ami)
    private char[] pendingExportPassword = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Włączenie FLAG_SECURE - zapobiega screenshotom, nagrywaniu ekranu
        // i ukrywa zawartość w Android Recents (lista ostatnio używanych aplikacji)
        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        );

        setContentView(R.layout.activity_main);

        initActivityResultLaunchers();
        initViews();
        initViewModel();
        setupObservers();
        setupListeners();
        
        viewModel.loadNote();
    }
    
    private void initActivityResultLaunchers() {
        // Launcher dla eksportu (CREATE_DOCUMENT)
        exportFileLauncher = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/octet-stream"),
            uri -> {
                if (uri != null && pendingExportPassword != null) {
                    performExport(uri, pendingExportPassword);
                }
                // Wyczyść hasło
                if (pendingExportPassword != null) {
                    PasswordDialog.clearPassword(pendingExportPassword);
                    pendingExportPassword = null;
                }
            }
        );

        // Launcher dla importu (OPEN_DOCUMENT)
        importFileLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri != null) {
                    askPasswordForImport(uri);
                }
            }
        );
    }

    private void initViews() {
        etNoteContent = findViewById(R.id.et_note_content);
        btnSave = findViewById(R.id.btn_save);
        btnClear = findViewById(R.id.btn_clear);
        progressBar = findViewById(R.id.progress_bar);
    }

    private void initViewModel() {
        MainViewModelFactory factory = new MainViewModelFactory(this);
        viewModel = new ViewModelProvider(this, factory).get(MainViewModel.class);
    }
    
    private void setupObservers() {
        viewModel.getNoteState().observe(this, state -> {
            if (state == null) return;
            
            updateUI(state);
        });
    }
    
    private void updateUI(NoteState state) {
        if (state.isLoading()) {
            progressBar.setVisibility(View.VISIBLE);
            etNoteContent.setEnabled(false);
            btnSave.setEnabled(false);
            btnClear.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            etNoteContent.setEnabled(true);
            btnSave.setEnabled(true);
            btnClear.setEnabled(true);
        }
        
        if (state.hasContent()) {
            String currentText = etNoteContent.getText().toString();
            if (!currentText.equals(state.getNoteContent())) {
                etNoteContent.setText(state.getNoteContent());
                etNoteContent.setSelection(state.getNoteContent().length());
            }
        }
        
        if (state.hasError()) {
            Toast.makeText(this, state.getError(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void setupListeners() {
        btnSave.setOnClickListener(v -> {
            String text = etNoteContent.getText().toString();
            viewModel.saveNote(text);
        });
        
        btnClear.setOnClickListener(v -> viewModel.clearNote());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.menu_export) {
            showExportDialog();
            return true;
        } else if (id == R.id.menu_import) {
            showImportFilePicker();
            return true;
        } else if (id == R.id.menu_clear_all) {
            showClearAllDialog();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    // TODO: T-4.3.3 - Implementacja eksportu
    private void showExportDialog() {
        // Sprawdź czy notatka istnieje
        if (!viewModel.noteExists()) {
            Toast.makeText(this, R.string.export_no_note, Toast.LENGTH_SHORT).show();
            return;
        }

        // Pokaż PasswordDialog
        PasswordDialog dialog = PasswordDialog.newInstance(
            getString(R.string.menu_export),
            getString(R.string.dialog_password_subtitle),
            new PasswordDialog.PasswordCallback() {
                @Override
                public void onPasswordEntered(char[] password) {
                    // Zapisz hasło tymczasowo
                    pendingExportPassword = password;
                    // Otwórz file picker
                    exportFileLauncher.launch(getString(R.string.export_file_name));
                }

                @Override
                public void onPasswordCancelled() {
                    // Użytkownik anulował
                }
            }
        );
        dialog.show(getSupportFragmentManager(), "PasswordDialog");
    }

    private void performExport(Uri uri, char[] password) {
        try {
            // Konwersja Uri → File (tymczasowy plik)
            File tempFile = new File(getCacheDir(), "temp_export.enc");

            // Eksportuj przez ViewModel
            viewModel.exportNote(password, tempFile);

            // Skopiuj tymczasowy plik do wybranej lokalizacji (Uri)
            try (InputStream in = new java.io.FileInputStream(tempFile);
                 OutputStream out = getContentResolver().openOutputStream(uri)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
            }

            // Usuń tymczasowy plik
            tempFile.delete();

            Toast.makeText(this, R.string.export_success, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.error_export_failed + ": " + e.getMessage(),
                          Toast.LENGTH_LONG).show();
        }
    }

    // TODO: T-4.3.4 - Implementacja importu
    private void showImportFilePicker() {
        // Otwórz file picker dla plików
        importFileLauncher.launch(new String[]{"*/*"});
    }

    private void askPasswordForImport(Uri uri) {
        // Pokaż PasswordDialog
        PasswordDialog dialog = PasswordDialog.newInstance(
            getString(R.string.menu_import),
            getString(R.string.dialog_password_subtitle),
            new PasswordDialog.PasswordCallback() {
                @Override
                public void onPasswordEntered(char[] password) {
                    performImport(uri, password);
                }

                @Override
                public void onPasswordCancelled() {
                    // Użytkownik anulował
                }
            }
        );
        dialog.show(getSupportFragmentManager(), "PasswordDialog");
    }

    private void performImport(Uri uri, char[] password) {
        try {
            // Konwersja Uri → File (tymczasowy plik)
            File tempFile = new File(getCacheDir(), "temp_import.enc");

            // Skopiuj z Uri do tymczasowego pliku
            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(tempFile)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
            }

            // Importuj przez ViewModel
            viewModel.importNote(password, tempFile);

            // Usuń tymczasowy plik
            tempFile.delete();

            Toast.makeText(this, R.string.import_success, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.error_import_wrong_password,
                          Toast.LENGTH_LONG).show();
        }
    }

    // TODO: T-4.3.5 - Implementacja czyszczenia
    private void showClearAllDialog() {
        new MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_clear_all_title)
            .setMessage(R.string.dialog_clear_all_message)
            .setPositiveButton(R.string.btn_clear_all, (dialog, which) -> {
                viewModel.clearAllData();
                Toast.makeText(this, R.string.clear_all_success, Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton(R.string.btn_cancel, null)
            .show();
    }
}
