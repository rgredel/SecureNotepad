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
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.io.File;

import pl.edu.pk.securenotepad.R;
import pl.edu.pk.securenotepad.security.SecurityCheckResult;
import pl.edu.pk.securenotepad.security.SecurityChecker;
import pl.edu.pk.securenotepad.ui.util.BiometricHelper;
import pl.edu.pk.securenotepad.ui.util.PasswordDialog;
import pl.edu.pk.securenotepad.util.FileHelper;

/**
 * MainActivity - główny ekran edycji notatki.
 *
 * Odpowiedzialności (MVVM):
 * - Obsługa UI (widoki, dialogi, toasty)
 * - Obsługa lifecycle
 * - Delegacja logiki biznesowej do ViewModel
 */
public class MainActivity extends AppCompatActivity {
    
    private EditText etTitle;
    private EditText etNoteContent;
    private Button btnSave;
    private Button btnExport;
    private Button btnDelete;
    private SwitchMaterial switchAutosave;
    private ProgressBar progressBar;
    private MainViewModel viewModel;
    private FileHelper fileHelper;

    private ActivityResultLauncher<String> exportFileLauncher;
    private ActivityResultLauncher<String[]> importFileLauncher;
    private char[] pendingExportPassword = null;
    private Uri pendingExportUri = null;
    private String noteId = null;

    private final Handler autoSaveHandler = new Handler(Looper.getMainLooper());
    private Runnable autoSaveRunnable;
    private String lastSavedTitle = "";
    private String lastSavedContent = "";
    private boolean contentChanged = false;
    private boolean autosaveEnabled = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        performSecurityCheck();

        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        );

        setContentView(R.layout.activity_main);

        fileHelper = new FileHelper(this);

        extractNoteIdFromIntent();

        initActivityResultLaunchers();
        initViews();
        initViewModel();
        setupObservers();
        setupListeners();

        requireBiometricAuthenticationForLoad();
    }
    
    private void extractNoteIdFromIntent() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("NOTE_ID")) {
            noteId = intent.getStringExtra("NOTE_ID");
        }
    }

    private void initActivityResultLaunchers() {
        exportFileLauncher = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/octet-stream"),
            uri -> {
                if (uri != null && pendingExportPassword != null) {
                    performExport(uri, pendingExportPassword.clone());
                    PasswordDialog.clearPassword(pendingExportPassword);
                    pendingExportPassword = null;
                } else if (pendingExportPassword != null) {
                    PasswordDialog.clearPassword(pendingExportPassword);
                    pendingExportPassword = null;
                }
            }
        );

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
        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        etTitle = findViewById(R.id.et_title);
        etNoteContent = findViewById(R.id.et_note_content);
        btnSave = findViewById(R.id.btn_save);
        btnExport = findViewById(R.id.btn_export);
        btnDelete = findViewById(R.id.btn_delete);
        switchAutosave = findViewById(R.id.switch_autosave);
        progressBar = findViewById(R.id.progress_bar);
    }

    private void initViewModel() {
        MainViewModelFactory factory = new MainViewModelFactory(this);
        viewModel = new ViewModelProvider(this, factory).get(MainViewModel.class);
        viewModel.setNoteId(noteId);
    }
    
    private void setupObservers() {
        viewModel.getNoteState().observe(this, this::handleNoteState);
        viewModel.getExportResult().observe(this, this::handleExportResult);
        viewModel.getImportResult().observe(this, this::handleImportResult);
    }

    private void handleNoteState(NoteState state) {
        if (state == null) return;

        updateLoadingState(state.isLoading());

        if (state.hasContent()) {
            updateNoteContent(state.getNoteContent());
        }
        
        if (state.hasError()) {
            showError(state.getError());
        }

        if (state.isJustSaved()) {
            showMessage(R.string.note_saved);
        }
    }

    private void handleExportResult(ExportImportResult result) {
        if (result == null) return;

        if (result.isSuccess()) {
            copyTempFileToUri(result.getTempFile(), pendingExportUri);
            showMessage(R.string.export_success);
        } else {
            showError(result.getError());
        }
        pendingExportUri = null;
    }

    private void handleImportResult(ExportImportResult result) {
        if (result == null) return;

        if (result.isSuccess()) {
            showMessage(R.string.import_success);
            finish();
        } else {
            showError(result.getError());
        }
    }

    private void updateLoadingState(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        etTitle.setEnabled(!isLoading);
        etNoteContent.setEnabled(!isLoading);
        btnSave.setEnabled(!isLoading);
        btnExport.setEnabled(!isLoading);
        btnDelete.setEnabled(!isLoading);
    }

    private void updateNoteContent(String fullContent) {
        if (fullContent == null) fullContent = "";

        // Parsuj tytuł (pierwsza linia) i treść (reszta)
        String title = "";
        String content = "";

        int separatorIndex = fullContent.indexOf("\n---\n");
        if (separatorIndex != -1) {
            title = fullContent.substring(0, separatorIndex);
            content = fullContent.substring(separatorIndex + 5); // skip "\n---\n"
        } else {
            // Stary format - pierwsza linia to tytuł
            int newlineIndex = fullContent.indexOf('\n');
            if (newlineIndex != -1) {
                title = fullContent.substring(0, newlineIndex);
                content = fullContent.substring(newlineIndex + 1);
            } else {
                title = fullContent;
            }
        }

        String currentTitle = etTitle.getText().toString();
        String currentContent = etNoteContent.getText().toString();

        if (!currentTitle.equals(title)) {
            etTitle.setText(title);
        }
        if (!currentContent.equals(content)) {
            etNoteContent.setText(content);
        }

        lastSavedTitle = title;
        lastSavedContent = content;
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void showMessage(int stringResId) {
        Toast.makeText(this, stringResId, Toast.LENGTH_SHORT).show();
    }

    private void setupListeners() {
        btnSave.setOnClickListener(v -> {
            String fullText = buildFullNoteText();
            requireBiometricAuthenticationForSave(fullText);
        });

        btnExport.setOnClickListener(v -> showExportDialog());

        btnDelete.setOnClickListener(v -> showDeleteNoteDialog());

        switchAutosave.setOnCheckedChangeListener((buttonView, isChecked) -> {
            autosaveEnabled = isChecked;
            if (!isChecked) {
                autoSaveHandler.removeCallbacks(autoSaveRunnable);
            }
        });

        setupAutoSave();
    }

    private String buildFullNoteText() {
        String title = etTitle.getText().toString().trim();
        String content = etNoteContent.getText().toString();

        if (title.isEmpty()) {
            return content;
        }
        return title + "\n---\n" + content;
    }

    private void showDeleteNoteDialog() {
        new MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_note)
            .setMessage(R.string.delete_note_confirm)
            .setPositiveButton(R.string.btn_delete, (dialog, which) -> {
                viewModel.clearNote();
                finish();
            })
            .setNegativeButton(R.string.btn_cancel, null)
            .show();
    }

    private void setupAutoSave() {
        TextWatcher autoSaveWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (autoSaveRunnable != null) {
                    autoSaveHandler.removeCallbacks(autoSaveRunnable);
                }
                contentChanged = true;
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (!autosaveEnabled) return;

                if (autoSaveRunnable == null) {
                    autoSaveRunnable = MainActivity.this::performAutoSave;
                }
                autoSaveHandler.postDelayed(autoSaveRunnable, 3000);
            }
        };

        etTitle.addTextChangedListener(autoSaveWatcher);
        etNoteContent.addTextChangedListener(autoSaveWatcher);
    }

    private void performAutoSave() {
        if (!autosaveEnabled) return;

        String currentTitle = etTitle.getText().toString();
        String currentContent = etNoteContent.getText().toString();

        boolean titleChanged = !currentTitle.equals(lastSavedTitle);
        boolean contentTextChanged = !currentContent.equals(lastSavedContent);

        if ((titleChanged || contentTextChanged) && contentChanged) {
            String fullText = buildFullNoteText();
            viewModel.saveNote(fullText);
            lastSavedTitle = currentTitle;
            lastSavedContent = currentContent;
            contentChanged = false;
            showMessage(R.string.auto_saved);
        }
    }

    private void requireBiometricAuthenticationForLoad() {
        if (noteId == null) {
            viewModel.loadNote();
            return;
        }

        if (!BiometricHelper.isBiometricAvailable(this)) {
            viewModel.loadNote();
            return;
        }

        BiometricHelper.showBiometricPrompt(this,
            getString(R.string.biometric_title),
            getString(R.string.biometric_subtitle_load),
            getString(R.string.biometric_description),
            getString(R.string.btn_cancel),
            new BiometricHelper.BiometricCallback() {
                @Override
                public void onAuthenticationSucceeded() {
                    viewModel.loadNote();
                }

                @Override
                public void onAuthenticationCancelled() {
                    finish();
                }

                @Override
                public void onAuthenticationError(int errorCode, String errorMessage) {
                    showError(getString(R.string.biometric_error) + ": " + errorMessage);
                    finish();
                }
            }
        );
    }

    private void requireBiometricAuthenticationForSave(String text) {
        if (!BiometricHelper.isBiometricAvailable(this)) {
            viewModel.saveNote(text);
            return;
        }

        BiometricHelper.showBiometricPrompt(this,
            getString(R.string.biometric_title),
            getString(R.string.biometric_subtitle_save),
            getString(R.string.biometric_description),
            getString(R.string.btn_cancel),
            new BiometricHelper.BiometricCallback() {
                @Override
                public void onAuthenticationSucceeded() {
                    viewModel.saveNote(text);
                }

                @Override
                public void onAuthenticationCancelled() {
                    showMessage(R.string.save_cancelled);
                }

                @Override
                public void onAuthenticationError(int errorCode, String errorMessage) {
                    showError(getString(R.string.biometric_error) + ": " + errorMessage);
                }
            }
        );
    }

    private void performSecurityCheck() {
        SecurityCheckResult result = SecurityChecker.performSecurityCheck(this);
        if (result.isUnsafe()) {
            showSecurityWarningDialog(result);
        }
    }

    private void showSecurityWarningDialog(SecurityCheckResult result) {
        new MaterialAlertDialogBuilder(this)
            .setTitle(R.string.security_warning_title)
            .setMessage(getString(R.string.security_warning_message, result.getThreatsAsString()))
            .setPositiveButton(R.string.security_warning_accept, null)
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
        } else if (id == R.id.menu_import) {
            showImportFilePicker();
            return true;
        } else if (id == R.id.menu_clear_all) {
            showClearAllDialog();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void showExportDialog() {
        if (!viewModel.noteExists()) {
            showMessage(R.string.export_no_note);
            return;
        }

        PasswordDialog.newInstance(
            getString(R.string.menu_export),
            getString(R.string.dialog_password_subtitle),
            new PasswordDialog.PasswordCallback() {
                @Override
                public void onPasswordEntered(char[] password) {
                    pendingExportPassword = password;
                    exportFileLauncher.launch(getString(R.string.export_file_name));
                }

                @Override
                public void onPasswordCancelled() {}
            }
        ).show(getSupportFragmentManager(), "PasswordDialog");
    }

    private void performExport(Uri uri, char[] password) {
        pendingExportUri = uri;
        File tempFile = fileHelper.createTempFile("temp_export.enc");
        viewModel.exportNote(password, tempFile);
    }

    private void copyTempFileToUri(File tempFile, Uri destinationUri) {
        if (tempFile == null || destinationUri == null) return;

        new Thread(() -> {
            try {
                fileHelper.copyFileToUri(tempFile, destinationUri);
                fileHelper.deleteIfExists(tempFile);
            } catch (Exception e) {
                runOnUiThread(() -> showError(getString(R.string.error_export_failed) + ": " + e.getMessage()));
            }
        }).start();
    }

    private void showImportFilePicker() {
        importFileLauncher.launch(new String[]{"*/*"});
    }

    private void askPasswordForImport(Uri uri) {
        PasswordDialog.newInstance(
            getString(R.string.menu_import),
            getString(R.string.dialog_password_subtitle),
            new PasswordDialog.PasswordCallback() {
                @Override
                public void onPasswordEntered(char[] password) {
                    performImport(uri, password);
                }

                @Override
                public void onPasswordCancelled() {}
            }
        ).show(getSupportFragmentManager(), "PasswordDialog");
    }

    private void performImport(Uri uri, char[] password) {
        new Thread(() -> {
            File tempFile = null;
            try {
                tempFile = fileHelper.createTempFile("temp_import.enc");
                fileHelper.copyUriToFile(uri, tempFile);

                File finalTempFile = tempFile;
                runOnUiThread(() -> viewModel.importNote(password, finalTempFile));
            } catch (Exception e) {
                java.util.Arrays.fill(password, '0');
                fileHelper.deleteIfExists(tempFile);
                runOnUiThread(() -> showError(getString(R.string.error_import_failed) + ": " + e.getMessage()));
            }
        }).start();
    }


    private void showClearAllDialog() {
        new MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_clear_all_title)
            .setMessage(R.string.dialog_clear_all_message)
            .setPositiveButton(R.string.btn_clear_all, (dialog, which) -> {
                viewModel.clearAllData();
                showMessage(R.string.clear_all_success);
            })
            .setNegativeButton(R.string.btn_cancel, null)
            .show();
    }

    private void shareNote() {
        String noteContent = etNoteContent.getText().toString();
        String title = etTitle.getText().toString().trim();

        if (noteContent.isEmpty()) {
            showMessage(R.string.share_empty_note);
            return;
        }

        if (title.isEmpty()) {
            title = getString(R.string.default_note_title);
        }

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, title);
        shareIntent.putExtra(Intent.EXTRA_TEXT, noteContent); // Tylko treść, bez tytułu

        startActivity(Intent.createChooser(shareIntent, getString(R.string.share_chooser_title)));
    }

    @Override
    protected void onPause() {
        super.onPause();

        autoSaveHandler.removeCallbacks(autoSaveRunnable);

        String currentTitle = etTitle.getText().toString();
        String currentContent = etNoteContent.getText().toString();

        boolean titleChanged = !currentTitle.equals(lastSavedTitle);
        boolean contentTextChanged = !currentContent.equals(lastSavedContent);

        if ((titleChanged || contentTextChanged) && contentChanged) {
            String fullText = buildFullNoteText();
            viewModel.saveNote(fullText);
            lastSavedTitle = currentTitle;
            lastSavedContent = currentContent;
            contentChanged = false;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        autoSaveHandler.removeCallbacks(autoSaveRunnable);
    }
}
