package pl.edu.pk.securenotepad.ui.main;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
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
import pl.edu.pk.securenotepad.security.SecurityCheckResult;
import pl.edu.pk.securenotepad.security.SecurityChecker;
import pl.edu.pk.securenotepad.ui.util.BiometricHelper;
import pl.edu.pk.securenotepad.ui.util.PasswordDialog;

/**
 * MainActivity - główny ekran aplikacji.
 * Wyświetla zaszyfrowaną notatkę i umożliwia jej edycję.
 * Sprint 7: Auto-save przy wyjściu i z debounce.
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

    // Sprint 6: ID notatki do edycji (null = nowa notatka)
    private String noteId = null;

    // Sprint 7: Auto-save
    private Handler autoSaveHandler = new Handler(Looper.getMainLooper());
    private Runnable autoSaveRunnable;
    private String lastSavedContent = "";
    private boolean contentChanged = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Security check PRZED setContentView - wykryj root/frida
        performSecurityCheck();

        // Włączenie FLAG_SECURE - zapobiega screenshotom, nagrywaniu ekranu
        // i ukrywa zawartość w Android Recents (lista ostatnio używanych aplikacji)
        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        );

        setContentView(R.layout.activity_main);

        // Sprint 6: Odbierz NOTE_ID z intenta
        extractNoteIdFromIntent();

        initActivityResultLaunchers();
        initViews();
        initViewModel();
        setupObservers();
        setupListeners();
        
        // Wymóg biometrii przy starcie (odczyt zaszyfrowanych danych)
        requireBiometricAuthenticationForLoad();
    }
    
    /**
     * Sprawdza intent i wyciąga NOTE_ID (dla edycji istniejącej notatki).
     * Jeśli nie ma NOTE_ID - tworzymy nową notatkę.
     */
    private void extractNoteIdFromIntent() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("NOTE_ID")) {
            noteId = intent.getStringExtra("NOTE_ID");
        }
    }

    private void initActivityResultLaunchers() {
        // Launcher dla eksportu (CREATE_DOCUMENT)
        // MIME type: application/octet-stream (ogólny format binarny)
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

        // Sprint 6: Przekaż noteId do ViewModel
        viewModel.setNoteId(noteId);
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
                // Zapamiętaj ostatnio załadowaną treść
                lastSavedContent = state.getNoteContent();
            }
        }
        
        if (state.hasError()) {
            Toast.makeText(this, state.getError(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void setupListeners() {
        btnSave.setOnClickListener(v -> {
            String text = etNoteContent.getText().toString();
            // Wymóg biometrii przed zapisem (szyfrowanie danych)
            requireBiometricAuthenticationForSave(text);
        });
        
        btnClear.setOnClickListener(v -> viewModel.clearNote());

        // Sprint 7: Auto-save setup
        setupAutoSave();
    }

    /**
     * Sprint 7: Konfiguracja auto-save z debounce (3 sekundy).
     * Zapisuje automatycznie po 3 sekundach od ostatniej zmiany.
     */
    private void setupAutoSave() {
        // TextWatcher dla debounce
        etNoteContent.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Nie potrzebne
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Anuluj poprzedni auto-save jeśli użytkownik dalej pisze
                autoSaveHandler.removeCallbacks(autoSaveRunnable);
                contentChanged = true;
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Zaplanuj auto-save za 3 sekundy
                if (autoSaveRunnable == null) {
                    autoSaveRunnable = () -> performAutoSave();
                }
                autoSaveHandler.postDelayed(autoSaveRunnable, 3000); // 3 sekundy debounce
            }
        });
    }

    /**
     * Sprint 7: Wykonuje auto-save jeśli treść się zmieniła.
     */
    private void performAutoSave() {
        String currentContent = etNoteContent.getText().toString();

        // Sprawdź czy treść się zmieniła
        if (!currentContent.equals(lastSavedContent) && contentChanged) {
            // Zapisz bez biometrii (auto-save w tle)
            viewModel.saveNote(currentContent);
            lastSavedContent = currentContent;
            contentChanged = false;

            // Subtelny Toast
            Toast.makeText(this, R.string.auto_saved, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Wymaga uwierzytelnienia biometrycznego przed załadowaniem notatki (odczyt zaszyfrowanych danych).
     * Spełnia wymóg 3.5 z dokumentacji.
     */
    private void requireBiometricAuthenticationForLoad() {
        if (!BiometricHelper.isBiometricAvailable(this)) {
            // Biometria niedostępna - załaduj bez autoryzacji (fallback)
            int status = BiometricHelper.getBiometricStatus(this);
            String message = BiometricHelper.getBiometricStatusMessage(this, status);
            Toast.makeText(this, "Biometria niedostępna: " + message + "\nŁadowanie bez autoryzacji.",
                          Toast.LENGTH_LONG).show();
            viewModel.loadNote();
            return;
        }

        BiometricHelper.showBiometricPrompt(
            this,
            "Uwierzytelnienie wymagane",
            "Potwierdź swoją tożsamość aby odczytać notatkę",
            "Użyj odcisku palca lub innej metody biometrycznej",
            "Anuluj",
            new BiometricHelper.BiometricCallback() {
                @Override
                public void onAuthenticationSucceeded() {
                    // Sukces - załaduj notatkę
                    viewModel.loadNote();
                }

                @Override
                public void onAuthenticationCancelled() {
                    // Anulowano - nie ładuj notatki
                    Toast.makeText(MainActivity.this, "Uwierzytelnienie anulowane",
                                  Toast.LENGTH_SHORT).show();
                    finish(); // Zamknij aplikację
                }

                @Override
                public void onAuthenticationError(int errorCode, String errorMessage) {
                    // Błąd - nie ładuj notatki
                    Toast.makeText(MainActivity.this, "Błąd uwierzytelnienia: " + errorMessage,
                                  Toast.LENGTH_LONG).show();
                    finish(); // Zamknij aplikację
                }
            }
        );
    }

    /**
     * Wymaga uwierzytelnienia biometrycznego przed zapisem notatki (szyfrowanie danych).
     * Spełnia wymóg 3.5 z dokumentacji.
     */
    private void requireBiometricAuthenticationForSave(String text) {
        if (!BiometricHelper.isBiometricAvailable(this)) {
            // Biometria niedostępna - zapisz bez autoryzacji (fallback)
            viewModel.saveNote(text);
            return;
        }

        BiometricHelper.showBiometricPrompt(
            this,
            "Uwierzytelnienie wymagane",
            "Potwierdź swoją tożsamość aby zapisać notatkę",
            "Użyj odcisku palca lub innej metody biometrycznej",
            "Anuluj",
            new BiometricHelper.BiometricCallback() {
                @Override
                public void onAuthenticationSucceeded() {
                    // Sukces - zapisz notatkę
                    viewModel.saveNote(text);
                }

                @Override
                public void onAuthenticationCancelled() {
                    // Anulowano - nie zapisuj
                    Toast.makeText(MainActivity.this, "Zapis anulowany",
                                  Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onAuthenticationError(int errorCode, String errorMessage) {
                    // Błąd - nie zapisuj
                    Toast.makeText(MainActivity.this, "Błąd: " + errorMessage,
                                  Toast.LENGTH_SHORT).show();
                }
            }
        );
    }

    /**
     * Wykonuje sprawdzenie bezpieczeństwa urządzenia (root, frida detection).
     * Jeśli wykryto zagrożenia - wyświetla ostrzeżenie.
     * Spełnia wymóg Sprint 5 z dokumentacji projektu.
     */
    private void performSecurityCheck() {
        SecurityCheckResult result = SecurityChecker.performSecurityCheck(this);
        if (result.isUnsafe()) {
            showSecurityWarningDialog(result);
        }
    }

    /**
     * Wyświetla dialog z ostrzeżeniem bezpieczeństwa.
     * Format: "Twoje urządzenie nie jest bezpieczne bo: ..."
     */
    private void showSecurityWarningDialog(SecurityCheckResult result) {
        String message = "Twoje urządzenie nie jest bezpieczne bo:\n\n";
        message += result.getThreatsAsString();
        message += "\n\nAplikacja może działać niestabilnie lub być podatna na ataki.";
        message += "\n\nKontynuujesz na własne ryzyko.";

        new MaterialAlertDialogBuilder(this)
            .setTitle("⚠️ Ostrzeżenie bezpieczeństwa")
            .setMessage(message)
            .setPositiveButton("Rozumiem ryzyko", null)
            .setCancelable(false)
            .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.menu_share) {
            shareNote();
            return true;
        } else if (id == R.id.menu_export) {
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

    // T-7.2: Udostępnianie notatki przez Android Share Sheet
    private void shareNote() {
        String noteContent = etNoteContent.getText().toString();

        if (noteContent.isEmpty()) {
            Toast.makeText(this, "Notatka jest pusta", Toast.LENGTH_SHORT).show();
            return;
        }

        // Wyciągnij tytuł z pierwszej linii
        String title = "Notatka";
        String[] lines = noteContent.split("\n");
        if (lines.length > 0 && !lines[0].trim().isEmpty()) {
            title = lines[0].trim();
            if (title.length() > 50) {
                title = title.substring(0, 47) + "...";
            }
        }

        // Utwórz Intent do udostępniania
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, title);
        shareIntent.putExtra(Intent.EXTRA_TEXT, noteContent);

        // Pokaż chooser
        Intent chooser = Intent.createChooser(shareIntent, "Udostępnij notatkę przez");
        startActivity(chooser);
    }

    @Override
    protected void onPause() {
        super.onPause();

        // Sprint 7: Auto-save przy wyjściu z activity
        // Anuluj zaplanowany auto-save
        autoSaveHandler.removeCallbacks(autoSaveRunnable);

        // Zapisz jeśli treść się zmieniła
        String currentContent = etNoteContent.getText().toString();
        if (!currentContent.equals(lastSavedContent) && contentChanged) {
            // Zapisz bez biometrii (auto-save przy wyjściu)
            viewModel.saveNote(currentContent);
            lastSavedContent = currentContent;
            contentChanged = false;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Wyczyść handler przy niszczeniu activity
        autoSaveHandler.removeCallbacks(autoSaveRunnable);
    }
}
