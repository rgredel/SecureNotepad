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
    
    private EditText etNoteContent;
    private Button btnSave;
    private Button btnClear;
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
    private String lastSavedContent = "";
    private boolean contentChanged = false;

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

        etNoteContent = findViewById(R.id.et_note_content);
        btnSave = findViewById(R.id.btn_save);
        btnClear = findViewById(R.id.btn_clear);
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
        etNoteContent.setEnabled(!isLoading);
        btnSave.setEnabled(!isLoading);
        btnClear.setEnabled(!isLoading);
    }

    private void updateNoteContent(String content) {
        String currentText = etNoteContent.getText().toString();
        if (!currentText.equals(content)) {
            etNoteContent.setText(content);
            if (content != null) {
                etNoteContent.setSelection(content.length());
            }
            lastSavedContent = content;
        }
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void showMessage(int stringResId) {
        Toast.makeText(this, stringResId, Toast.LENGTH_SHORT).show();
    }

    private void setupListeners() {
        btnSave.setOnClickListener(v -> {
            String text = etNoteContent.getText().toString();
            requireBiometricAuthenticationForSave(text);
        });

        btnClear.setOnClickListener(v -> viewModel.clearNote());

        setupAutoSave();
    }

    private void setupAutoSave() {
        etNoteContent.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                autoSaveHandler.removeCallbacks(autoSaveRunnable);
                contentChanged = true;
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (autoSaveRunnable == null) {
                    autoSaveRunnable = MainActivity.this::performAutoSave;
                }
                autoSaveHandler.postDelayed(autoSaveRunnable, 3000);
            }
        });
    }

    private void performAutoSave() {
        String currentContent = etNoteContent.getText().toString();

        if (!currentContent.equals(lastSavedContent) && contentChanged) {
            viewModel.saveNote(currentContent);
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

        if (noteContent.isEmpty()) {
            showMessage(R.string.share_empty_note);
            return;
        }

        String title = extractTitleFromContent(noteContent);

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, title);
        shareIntent.putExtra(Intent.EXTRA_TEXT, noteContent);

        startActivity(Intent.createChooser(shareIntent, getString(R.string.share_chooser_title)));
    }

    private String extractTitleFromContent(String content) {
        String[] lines = content.split("\n");
        if (lines.length > 0 && !lines[0].trim().isEmpty()) {
            String title = lines[0].trim();
            return title.length() > 50 ? title.substring(0, 47) + "..." : title;
        }
        return getString(R.string.default_note_title);
    }

    @Override
    protected void onPause() {
        super.onPause();

        autoSaveHandler.removeCallbacks(autoSaveRunnable);

        String currentContent = etNoteContent.getText().toString();
        if (!currentContent.equals(lastSavedContent) && contentChanged) {
            viewModel.saveNote(currentContent);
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
