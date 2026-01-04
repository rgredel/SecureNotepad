package pl.edu.pk.securenotepad.data.repository;

import android.content.Context;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

import pl.edu.pk.securenotepad.data.crypto.CryptoManager;
import pl.edu.pk.securenotepad.data.crypto.PasswordCrypto;

/**
 * Repozytorium do zarządzania zaszyfrowanymi notatkami.
 * Fasada łącząca CryptoManager (szyfrowanie) i FileHelper (zapis do plików).
 *
 * Implementuje wzorzec Repository jako "single source of truth" dla danych notatki.
 */
public class NoteRepository {

    private static final String ENCRYPTED_NOTE_FILE = "encrypted_note.dat";

    private final Context context;
    private final CryptoManager cryptoManager;

    /**
     * Konstruktor repozytorium.
     *
     * @param context Kontekst aplikacji (zalecany: ApplicationContext dla uniknięcia wycieków pamięci)
     * @throws GeneralSecurityException Błąd inicjalizacji CryptoManager
     * @throws IOException Błąd dostępu do Keystore
     */
    public NoteRepository(Context context) throws GeneralSecurityException, IOException {
        if (context == null) {
            throw new IllegalArgumentException("Context cannot be null");
        }
        this.context = context.getApplicationContext();
        this.cryptoManager = CryptoManager.getInstance();
    }

    /**
     * Zapisuje notatkę w zaszyfrowanej formie.
     * Proces: text → UTF-8 bytes → encrypt (AES-GCM) → save to file
     *
     * @param text Treść notatki do zapisania
     * @throws IOException Błąd zapisu pliku
     * @throws GeneralSecurityException Błąd szyfrowania
     * @throws IllegalArgumentException Jeśli text jest null
     */
    public void saveNote(String text) throws IOException, GeneralSecurityException {
        if (text == null) {
            throw new IllegalArgumentException("Text cannot be null");
        }

        byte[] plainTextBytes = text.getBytes(StandardCharsets.UTF_8);

        ByteArrayInputStream inputStream = new ByteArrayInputStream(plainTextBytes);
        ByteArrayOutputStream encryptedStream = new ByteArrayOutputStream();

        cryptoManager.encrypt(inputStream, encryptedStream);

        byte[] encryptedData = encryptedStream.toByteArray();
        FileHelper.saveFile(context, ENCRYPTED_NOTE_FILE, encryptedData);
    }

    /**
     * Odczytuje i deszyfruje notatkę.
     * Proces: read from file → decrypt (AES-GCM) → UTF-8 bytes → text
     *
     * @return Treść notatki (może być pusty String jeśli notatka była pusta)
     * @throws FileNotFoundException Jeśli notatka nie istnieje
     * @throws IOException Błąd odczytu pliku
     * @throws GeneralSecurityException Błąd deszyfrowania (np. uszkodzony plik, błędny klucz)
     */
    public String loadNote() throws IOException, GeneralSecurityException {
        if (!noteExists()) {
            throw new FileNotFoundException("Note file does not exist");
        }

        byte[] encryptedData = FileHelper.readFile(context, ENCRYPTED_NOTE_FILE);

        ByteArrayInputStream encryptedStream = new ByteArrayInputStream(encryptedData);
        ByteArrayOutputStream decryptedStream = new ByteArrayOutputStream();

        cryptoManager.decrypt(encryptedStream, decryptedStream);

        byte[] decryptedBytes = decryptedStream.toByteArray();
        return new String(decryptedBytes, StandardCharsets.UTF_8);
    }

    /**
     * Sprawdza, czy notatka istnieje w storage.
     *
     * @return true jeśli zaszyfrowany plik notatki istnieje, false w przeciwnym wypadku
     */
    public boolean noteExists() {
        return FileHelper.fileExists(context, ENCRYPTED_NOTE_FILE);
    }

    /**
     * Usuwa zaszyfrowaną notatkę z storage.
     * Uwaga: Ta operacja jest nieodwracalna. Klucz szyfrowania pozostaje w Keystore.
     *
     * @return true jeśli notatka została usunięta, false jeśli nie istniała
     */
    public boolean deleteNote() {
        return FileHelper.deleteFile(context, ENCRYPTED_NOTE_FILE);
    }

    /**
     * Permanentnie czyści wszystkie dane aplikacji:
     * - Usuwa zaszyfrowaną notatkę z storage
     * - Usuwa klucz szyfrowania z AndroidKeyStore
     *
     * Ta operacja jest nieodwracalna i spełnia wymogi bezpieczeństwa 2b.
     *
     * @throws GeneralSecurityException Błąd dostępu do Keystore
     */
    public void clearAllData() throws GeneralSecurityException {
        // Usuń plik z notatką
        deleteNote();
        // Usuń klucz kryptograficzny
        cryptoManager.deleteKey();
    }

    /**
     * Eksportuje notatkę do pliku zabezpieczonego hasłem.
     * Używa PBKDF2 do derywacji klucza z hasła (niezależnie od AndroidKeyStore).
     *
     * @param password Hasło do zaszyfrowania eksportu
     * @param exportFile Plik docelowy eksportu
     * @throws IOException Błąd zapisu pliku
     * @throws GeneralSecurityException Błąd szyfrowania
     * @throws FileNotFoundException Jeśli notatka nie istnieje
     */
    public void exportNote(char[] password, File exportFile)
            throws IOException, GeneralSecurityException {

        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }

        if (!noteExists()) {
            throw new FileNotFoundException("Cannot export: note does not exist");
        }

        // Odczytaj i odszyfruj notatkę (używając AndroidKeyStore)
        String noteContent = loadNote();
        byte[] plainTextBytes = noteContent.getBytes(StandardCharsets.UTF_8);

        // Zaszyfruj hasłem użytkownika (PBKDF2)
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(plainTextBytes);
             FileOutputStream outputStream = new FileOutputStream(exportFile)) {

            PasswordCrypto.encrypt(password, inputStream, outputStream);
        }
    }

    /**
     * Importuje notatkę z pliku zabezpieczonego hasłem.
     * Zastępuje obecną notatkę zaimportowaną zawartością.
     *
     * @param password Hasło do odszyfrowania importu
     * @param importFile Plik źródłowy importu
     * @throws IOException Błąd odczytu pliku
     * @throws GeneralSecurityException Błąd deszyfrowania (np. błędne hasło)
     */
    public void importNote(char[] password, File importFile)
            throws IOException, GeneralSecurityException {

        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }

        if (!importFile.exists()) {
            throw new FileNotFoundException("Import file does not exist: " + importFile.getPath());
        }

        // Odszyfruj plik hasłem użytkownika (PBKDF2)
        ByteArrayOutputStream decryptedStream = new ByteArrayOutputStream();
        try (FileInputStream inputStream = new FileInputStream(importFile)) {
            PasswordCrypto.decrypt(password, inputStream, decryptedStream);
        }

        // Konwertuj na tekst
        String noteContent = new String(decryptedStream.toByteArray(), StandardCharsets.UTF_8);

        // Zapisz jako zwykłą notatkę (używając AndroidKeyStore)
        saveNote(noteContent);
    }
}

