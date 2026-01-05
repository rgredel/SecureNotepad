package pl.edu.pk.securenotepad.util;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Helper do operacji na plikach.
 * Obsługuje konwersję między Uri (ContentResolver) a File.
 */
public class FileHelper {

    private static final int BUFFER_SIZE = 8192;

    private final Context context;

    public FileHelper(@NonNull Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Kopiuje plik z Uri do pliku tymczasowego.
     *
     * @param sourceUri Uri źródłowego pliku
     * @param targetFile Plik docelowy
     * @throws Exception Błąd kopiowania
     */
    public void copyUriToFile(@NonNull Uri sourceUri, @NonNull File targetFile) throws Exception {
        if (targetFile.exists()) {
            targetFile.delete();
        }

        try (InputStream in = context.getContentResolver().openInputStream(sourceUri);
             FileOutputStream out = new FileOutputStream(targetFile)) {

            if (in == null) {
                throw new Exception("Nie można otworzyć pliku źródłowego");
            }

            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
            out.flush();
        }

        if (!targetFile.exists() || targetFile.length() == 0) {
            throw new Exception("Plik jest pusty");
        }
    }

    /**
     * Kopiuje plik do Uri (np. do lokalizacji wybranej przez użytkownika).
     *
     * @param sourceFile Plik źródłowy
     * @param targetUri Uri docelowe
     * @throws Exception Błąd kopiowania
     */
    public void copyFileToUri(@NonNull File sourceFile, @NonNull Uri targetUri) throws Exception {
        if (!sourceFile.exists() || sourceFile.length() == 0) {
            throw new Exception("Plik źródłowy nie istnieje lub jest pusty");
        }

        try (InputStream in = new FileInputStream(sourceFile);
             OutputStream out = context.getContentResolver().openOutputStream(targetUri, "wt")) {

            if (out == null) {
                throw new Exception("Nie można otworzyć pliku docelowego");
            }

            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
            out.flush();
        }
    }

    /**
     * Tworzy plik tymczasowy w katalogu cache aplikacji.
     *
     * @param fileName Nazwa pliku
     * @return Plik tymczasowy
     */
    public File createTempFile(@NonNull String fileName) {
        return new File(context.getCacheDir(), fileName);
    }

    /**
     * Usuwa plik jeśli istnieje.
     *
     * @param file Plik do usunięcia
     */
    public void deleteIfExists(File file) {
        if (file != null && file.exists()) {
            file.delete();
        }
    }
}

