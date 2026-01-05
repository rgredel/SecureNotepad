package pl.edu.pk.securenotepad.data.repository;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Klasa pomocnicza do operacji na plikach w internal storage Androida.
 * Wykorzystuje Context.openFileOutput/Input do bezpiecznego zapisu w przestrzeni aplikacji.
 */
public class InternalStorageHelper {

    private static final int BUFFER_SIZE = 8192;

    /**
     * Zapisuje dane do pliku w internal storage aplikacji.
     * Używa MODE_PRIVATE - plik dostępny tylko dla tej aplikacji.
     *
     * @param context Kontekst aplikacji (zalecany: ApplicationContext)
     * @param filename Nazwa pliku (bez ścieżki)
     * @param data Dane do zapisania
     * @throws IOException Błąd zapisu pliku
     */
    public static void saveFile(Context context, String filename, byte[] data) throws IOException {
        if (context == null) {
            throw new IllegalArgumentException("Context cannot be null");
        }
        if (filename == null || filename.trim().isEmpty()) {
            throw new IllegalArgumentException("Filename cannot be null or empty");
        }
        if (data == null) {
            throw new IllegalArgumentException("Data cannot be null");
        }

        try (FileOutputStream fos = context.openFileOutput(filename, Context.MODE_PRIVATE)) {
            fos.write(data);
            fos.flush();
        }
    }

    /**
     * Odczytuje dane z pliku w internal storage aplikacji.
     *
     * @param context Kontekst aplikacji (zalecany: ApplicationContext)
     * @param filename Nazwa pliku (bez ścieżki)
     * @return Zawartość pliku jako tablica bajtów
     * @throws FileNotFoundException Plik nie istnieje
     * @throws IOException Błąd odczytu pliku
     */
    public static byte[] readFile(Context context, String filename) throws IOException {
        if (context == null) {
            throw new IllegalArgumentException("Context cannot be null");
        }
        if (filename == null || filename.trim().isEmpty()) {
            throw new IllegalArgumentException("Filename cannot be null or empty");
        }

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (FileInputStream fis = context.openFileInput(filename)) {
            byte[] data = new byte[BUFFER_SIZE];
            int bytesRead;
            while ((bytesRead = fis.read(data)) != -1) {
                buffer.write(data, 0, bytesRead);
            }
        }
        return buffer.toByteArray();
    }

    /**
     * Sprawdza, czy plik istnieje w internal storage.
     *
     * @param context Kontekst aplikacji
     * @param filename Nazwa pliku
     * @return true jeśli plik istnieje, false w przeciwnym wypadku
     */
    public static boolean fileExists(Context context, String filename) {
        if (context == null || filename == null || filename.trim().isEmpty()) {
            return false;
        }
        return context.getFileStreamPath(filename).exists();
    }

    /**
     * Usuwa plik z internal storage.
     *
     * @param context Kontekst aplikacji
     * @param filename Nazwa pliku
     * @return true jeśli plik został usunięty, false w przeciwnym wypadku
     */
    public static boolean deleteFile(Context context, String filename) {
        if (context == null || filename == null || filename.trim().isEmpty()) {
            return false;
        }
        return context.deleteFile(filename);
    }
}

