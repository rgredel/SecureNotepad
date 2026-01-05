package pl.edu.pk.securenotepad.ui.main;

import java.io.File;

/**
 * Wynik operacji eksportu/importu.
 * Używany przez ViewModel do komunikacji z UI.
 */
public class ExportImportResult {

    private final boolean success;
    private final String error;
    private final File tempFile;

    private ExportImportResult(boolean success, String error, File tempFile) {
        this.success = success;
        this.error = error;
        this.tempFile = tempFile;
    }

    public static ExportImportResult success(File tempFile) {
        return new ExportImportResult(true, null, tempFile);
    }

    public static ExportImportResult success() {
        return new ExportImportResult(true, null, null);
    }

    public static ExportImportResult error(String error) {
        return new ExportImportResult(false, error, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getError() {
        return error;
    }

    public File getTempFile() {
        return tempFile;
    }
}

