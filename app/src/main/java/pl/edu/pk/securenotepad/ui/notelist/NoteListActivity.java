package pl.edu.pk.securenotepad.ui.notelist;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

import pl.edu.pk.securenotepad.R;
import pl.edu.pk.securenotepad.data.model.NoteData;
import pl.edu.pk.securenotepad.provider.NotesContentProvider;
import pl.edu.pk.securenotepad.security.SecurityCheckResult;
import pl.edu.pk.securenotepad.security.SecurityChecker;
import pl.edu.pk.securenotepad.ui.main.MainActivity;
import pl.edu.pk.securenotepad.ui.main.MainViewModelFactory;
import pl.edu.pk.securenotepad.ui.util.BiometricHelper;
import pl.edu.pk.securenotepad.ui.util.PasswordDialog;

/**
 * NoteListActivity - ekran główny z listą notatek.
 * Sprint 6: Multi-Note Support
 *
 * To jest nowy LAUNCHER activity - punkt wejścia do aplikacji.
 */
public class NoteListActivity extends AppCompatActivity implements NotesAdapter.OnNoteClickListener {

    private RecyclerView rvNotes;
    private TextView tvEmptyState;
    private ProgressBar progressBar;
    private FloatingActionButton fabAddNote;

    private NoteListViewModel viewModel;
    private NotesAdapter adapter;

    // Import launcher
    private ActivityResultLauncher<String[]> importFileLauncher;

    // Content Provider auth broadcast receiver
    private BroadcastReceiver authRequestReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Security check
        performSecurityCheck();

        // FLAG_SECURE - blokada screenshotów
        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        );

        setContentView(R.layout.activity_note_list);

        initViews();
        initViewModel();
        setupRecyclerView();
        setupListeners();
        setupObservers();
        initImportLauncher();
        registerAuthReceiver();

        // Załaduj notatki
        viewModel.loadNotes();
    }

    private void registerAuthReceiver() {
        authRequestReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String requestId = intent.getStringExtra(NotesContentProvider.EXTRA_REQUEST_ID);
                String callerPackage = intent.getStringExtra(NotesContentProvider.EXTRA_CALLER_PACKAGE);
                showExternalAccessDialog(requestId, callerPackage);
            }
        };

        IntentFilter filter = new IntentFilter(NotesContentProvider.ACTION_REQUEST_AUTH);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(authRequestReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(authRequestReceiver, filter);
        }
    }

    private void showExternalAccessDialog(String requestId, String callerPackage) {
        new MaterialAlertDialogBuilder(this)
            .setTitle(R.string.external_access_title)
            .setMessage(getString(R.string.external_access_message, callerPackage))
            .setPositiveButton(R.string.external_access_authorize, (dialog, which) -> {
                authenticateForExternalAccess(requestId);
            })
            .setNegativeButton(R.string.external_access_deny, (dialog, which) -> {
                NotesContentProvider provider = NotesContentProvider.getInstance();
                if (provider != null) {
                    provider.onAuthenticationFailure(requestId, "User denied access");
                }
            })
            .setCancelable(false)
            .show();
    }

    private void authenticateForExternalAccess(String requestId) {
        if (!BiometricHelper.isBiometricAvailable(this)) {
            NotesContentProvider provider = NotesContentProvider.getInstance();
            if (provider != null) {
                provider.onAuthenticationSuccess(requestId);
            }
            return;
        }

        BiometricHelper.showBiometricPrompt(this,
            getString(R.string.biometric_title),
            getString(R.string.external_access_title),
            getString(R.string.biometric_description),
            getString(R.string.btn_cancel),
            new BiometricHelper.BiometricCallback() {
                @Override
                public void onAuthenticationSucceeded() {
                    NotesContentProvider provider = NotesContentProvider.getInstance();
                    if (provider != null) {
                        provider.onAuthenticationSuccess(requestId);
                    }
                    Toast.makeText(NoteListActivity.this,
                        "Dostęp autoryzowany", Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onAuthenticationCancelled() {
                    NotesContentProvider provider = NotesContentProvider.getInstance();
                    if (provider != null) {
                        provider.onAuthenticationFailure(requestId, "User cancelled");
                    }
                }

                @Override
                public void onAuthenticationError(int errorCode, String errorMessage) {
                    NotesContentProvider provider = NotesContentProvider.getInstance();
                    if (provider != null) {
                        provider.onAuthenticationFailure(requestId, errorMessage);
                    }
                }
            }
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (authRequestReceiver != null) {
            unregisterReceiver(authRequestReceiver);
        }
    }

    private void initViews() {
        rvNotes = findViewById(R.id.rv_notes);
        tvEmptyState = findViewById(R.id.tv_empty_state);
        progressBar = findViewById(R.id.progress_bar);
        fabAddNote = findViewById(R.id.fab_add_note);

        // Fix #1: Ustaw toolbar jako ActionBar (usuń podwójny header)
        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        // Ustaw tytuł
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.app_name);
        }
    }

    private void initViewModel() {
        MainViewModelFactory factory = new MainViewModelFactory(this);
        // Używamy factory dla dostępu do repository
        viewModel = new ViewModelProvider(this, factory).get(NoteListViewModel.class);
    }

    private void setupRecyclerView() {
        adapter = new NotesAdapter(this);
        rvNotes.setLayoutManager(new LinearLayoutManager(this));
        rvNotes.setAdapter(adapter);
    }

    private void setupListeners() {
        fabAddNote.setOnClickListener(v -> createNewNote());
    }

    private void setupObservers() {
        viewModel.getNotes().observe(this, notes -> {
            if (notes != null && !notes.isEmpty()) {
                adapter.setNotes(notes);
                rvNotes.setVisibility(View.VISIBLE);
                tvEmptyState.setVisibility(View.GONE);
            } else {
                rvNotes.setVisibility(View.GONE);
                tvEmptyState.setVisibility(View.VISIBLE);
            }
        });

        viewModel.getLoading().observe(this, isLoading -> {
            progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        });

        viewModel.getError().observe(this, error -> {
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void createNewNote() {
        // Otwórz MainActivity w trybie "nowa notatka" (bez ID)
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("MODE", "NEW");
        startActivity(intent);
    }

    @Override
    public void onNoteClick(NoteData note) {
        // Otwórz MainActivity z ID notatki do edycji
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("NOTE_ID", note.getId());
        startActivity(intent);
    }

    @Override
    public void onNoteLongClick(NoteData note) {
        // Pokaż dialog z opcjami (Usuń)
        new AlertDialog.Builder(this)
            .setTitle(note.getTitle())
            .setItems(new String[]{"Usuń"}, (dialog, which) -> {
                if (which == 0) {
                    confirmDelete(note);
                }
            })
            .show();
    }

    private void confirmDelete(NoteData note) {
        new AlertDialog.Builder(this)
            .setTitle(R.string.delete_note)
            .setMessage("Czy na pewno usunąć \"" + note.getTitle() + "\"?")
            .setPositiveButton("Usuń", (dialog, which) -> {
                viewModel.deleteNote(note.getId());
                Toast.makeText(this, R.string.note_deleted, Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Anuluj", null)
            .show();
    }

    private void performSecurityCheck() {
        SecurityCheckResult result = SecurityChecker.performSecurityCheck(this);
        if (result.isUnsafe()) {
            showSecurityWarningDialog(result);
        }
    }

    private void showSecurityWarningDialog(SecurityCheckResult result) {
        String message = "Twoje urządzenie nie jest bezpieczne bo:\n\n";
        message += result.getThreatsAsString();
        message += "\n\nAplikacja może działać niestabilnie lub być podatna na ataki.";
        message += "\n\nKontynuujesz na własne ryzyko.";

        new AlertDialog.Builder(this)
            .setTitle("⚠️ Ostrzeżenie bezpieczeństwa")
            .setMessage(message)
            .setPositiveButton("Rozumiem ryzyko", null)
            .setCancelable(false)
            .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Odśwież listę po powrocie z edycji notatki
        viewModel.loadNotes();
    }

    private void initImportLauncher() {
        importFileLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri != null) {
                    askPasswordForImport(uri);
                }
            }
        );
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_note_list, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.menu_import) {
            showImportFilePicker();
            return true;
        } else if (id == R.id.menu_clear_all) {
            showClearAllDialog();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void showImportFilePicker() {
        importFileLauncher.launch(new String[]{"*/*"});
    }

    private void askPasswordForImport(Uri uri) {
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
        new Thread(() -> {
            File tempFile = null;
            try {
                // Konwersja Uri → File (tymczasowy plik)
                tempFile = new File(getCacheDir(), "temp_import.enc");
                
                // Usuń stary plik jeśli istnieje
                if (tempFile.exists()) {
                    tempFile.delete();
                }

                // Skopiuj z Uri do tymczasowego pliku
                InputStream in = getContentResolver().openInputStream(uri);
                if (in == null) {
                    runOnUiThread(() -> Toast.makeText(this, "Nie można otworzyć pliku", Toast.LENGTH_SHORT).show());
                    return;
                }

                FileOutputStream out = new FileOutputStream(tempFile);
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
                out.flush(); // Wymuszenie zapisu
                out.close();
                in.close();

                // Sprawdź czy plik został skopiowany
                if (!tempFile.exists()) {
                    final String error = "Plik tymczasowy nie został utworzony";
                    runOnUiThread(() -> Toast.makeText(this, error, Toast.LENGTH_SHORT).show());
                    return;
                }
                
                if (tempFile.length() == 0) {
                    final String error = "Plik jest pusty (0 bytes)";
                    runOnUiThread(() -> Toast.makeText(this, error, Toast.LENGTH_SHORT).show());
                    return;
                }


                // Importuj przez repository
                pl.edu.pk.securenotepad.data.repository.NoteRepository repo =
                    new pl.edu.pk.securenotepad.data.repository.NoteRepository(this);

                String newNoteId = repo.importNoteAsNew(password, tempFile);

                // Wyczyść hasło
                java.util.Arrays.fill(password, '0');

                // Usuń tymczasowy plik
                tempFile.delete();

                runOnUiThread(() -> {
                    Toast.makeText(this, R.string.import_success, Toast.LENGTH_SHORT).show();
                    viewModel.loadNotes(); // Odśwież listę
                });
            } catch (Exception e) {
                // Wyczyść hasło nawet w przypadku błędu
                java.util.Arrays.fill(password, '0');

                final String errorMsg = getString(R.string.error_import_failed) + ": " + e.getMessage();

                runOnUiThread(() -> Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show());
                
                // Spróbuj usunąć temp file
                if (tempFile != null && tempFile.exists()) {
                    tempFile.delete();
                }
            }
        }).start();
    }

    private void showClearAllDialog() {
        new AlertDialog.Builder(this)
            .setTitle(R.string.dialog_clear_all_title)
            .setMessage(R.string.dialog_clear_all_message)
            .setPositiveButton(R.string.btn_clear_all, (dialog, which) -> {
                // TODO: Zaimplementuj czyszczenie wszystkich notatek
                Toast.makeText(this, "Funkcja w budowie", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton(R.string.btn_cancel, null)
            .show();
    }
}
