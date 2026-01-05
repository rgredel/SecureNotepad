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
import java.util.List;

import pl.edu.pk.securenotepad.data.crypto.CryptoManager;
import pl.edu.pk.securenotepad.data.crypto.PasswordCrypto;
import pl.edu.pk.securenotepad.data.database.NoteDatabase;
import pl.edu.pk.securenotepad.data.model.NoteData;

/**
 * Repozytorium do zarządzania zaszyfrowanymi notatkami.
 * Fasada łącząca CryptoManager (szyfrowanie) i InternalStorageHelper (zapis do plików).
 *
 * Implementuje wzorzec Repository jako "single source of truth" dla danych notatki.
 */
public class NoteRepository {

    private static final String ENCRYPTED_NOTE_FILE = "encrypted_note.dat";

    private final Context context;
    private final CryptoManager cryptoManager;
    private final NoteDatabase noteDatabase; // Sprint 6: Database dla multi-note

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
        this.noteDatabase = new NoteDatabase(this.context); // Sprint 6
    }

    /**
     * Zapisuje notatkę w zaszyfrowanej formie.
     * Proces: text → UTF-8 bytes → encrypt (AES-GCM) → save to file
     *
     * @deprecated Użyj {@link #saveNote(NoteData)} dla multi-note support (Sprint 6)
     * @param text Treść notatki do zapisania
     * @throws IOException Błąd zapisu pliku
     * @throws GeneralSecurityException Błąd szyfrowania
     * @throws IllegalArgumentException Jeśli text jest null
     */
    @Deprecated
    public void saveNote(String text) throws IOException, GeneralSecurityException {
        if (text == null) {
            throw new IllegalArgumentException("Text cannot be null");
        }

        byte[] plainTextBytes = text.getBytes(StandardCharsets.UTF_8);

        ByteArrayInputStream inputStream = new ByteArrayInputStream(plainTextBytes);
        ByteArrayOutputStream encryptedStream = new ByteArrayOutputStream();

        cryptoManager.encrypt(inputStream, encryptedStream);

        byte[] encryptedData = encryptedStream.toByteArray();
        InternalStorageHelper.saveFile(context, ENCRYPTED_NOTE_FILE, encryptedData);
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

        byte[] encryptedData = InternalStorageHelper.readFile(context, ENCRYPTED_NOTE_FILE);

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
        return InternalStorageHelper.fileExists(context, ENCRYPTED_NOTE_FILE);
    }

    /**
     * Usuwa zaszyfrowaną notatkę z storage.
     * Uwaga: Ta operacja jest nieodwracalna. Klucz szyfrowania pozostaje w Keystore.
     *
     * @return true jeśli notatka została usunięta, false jeśli nie istniała
     */
    public boolean deleteNote() {
        return InternalStorageHelper.deleteFile(context, ENCRYPTED_NOTE_FILE);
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
     * @deprecated Użyj {@link #importNoteAsNew(char[], File)} dla multi-note support (Sprint 7)
     * @param password Hasło do odszyfrowania importu
     * @param importFile Plik źródłowy importu
     * @throws IOException Błąd odczytu pliku
     * @throws GeneralSecurityException Błąd deszyfrowania (np. błędne hasło)
     */
    @Deprecated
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

    // ========== Sprint 6: Multi-Note Methods ==========

    /**
     * Zwraca listę wszystkich notatek (tylko metadane, bez content).
     * Content będzie załadowany później dla wybranej notatki.
     *
     * @return Lista NoteData posortowana po updatedAt DESC
     */
    public List<NoteData> getAllNotes() {
        return noteDatabase.getAll();
    }

    /**
     * Pobiera pojedynczą notatkę wraz z odszyfrow

aną treścią.
     *
     * @param id ID notatki
     * @return NoteData z załadowanym content lub null
     * @throws IOException Błąd odczytu pliku
     * @throws GeneralSecurityException Błąd deszyfrowania
     */
    public NoteData getNote(String id) throws IOException, GeneralSecurityException {
        // Pobierz metadane z bazy
        NoteData note = noteDatabase.getById(id);
        if (note == null) {
            return null;
        }

        // Pobierz ścieżkę do pliku .enc
        String filePath = noteDatabase.getFilePath(id);
        File noteFile = new File(context.getFilesDir(), filePath);

        // Jeśli plik nie istnieje - zwróć notatkę z pustą treścią
        if (!noteFile.exists()) {
            return note;
        }

        // Odszyfruj content z pliku
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        try (FileInputStream inputStream = new FileInputStream(noteFile)) {
            cryptoManager.decrypt(inputStream, outputStream);
        }

        String content = new String(outputStream.toByteArray(), StandardCharsets.UTF_8);
        note.setContent(content);

        return note;
    }

    /**
     * Zapisuje notatkę (nową lub aktualizuje istniejącą).
     *
     * @param note NoteData do zapisania
     * @throws IOException Błąd zapisu
     * @throws GeneralSecurityException Błąd szyfrowania
     */
    public void saveNote(NoteData note) throws IOException, GeneralSecurityException {
        if (note == null) {
            throw new IllegalArgumentException("Note cannot be null");
        }

        // Aktualizuj timestamp
        note.updateTimestamp();

        // Zaszyfruj content
        File notesDir = new File(context.getFilesDir(), "notes");
        if (!notesDir.exists()) {
            notesDir.mkdirs();
        }

        File noteFile = new File(notesDir, note.getId() + ".enc");
        byte[] contentBytes = note.getContent().getBytes(StandardCharsets.UTF_8);

        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(contentBytes);
             FileOutputStream outputStream = new FileOutputStream(noteFile)) {
            cryptoManager.encrypt(inputStream, outputStream);
        }

        // Zapisz/zaktualizuj w bazie
        if (noteDatabase.exists(note.getId())) {
            noteDatabase.update(note);
        } else {
            noteDatabase.insert(note);
        }
    }

    /**
     * Tworzy nową pustą notatkę.
     *
     * @return Nowa NoteData z UUID
     */
    public NoteData createNote() {
        return new NoteData();
    }

    /**
     * Usuwa notatkę (plik + wpis w bazie).
     *
     * @param id ID notatki do usunięcia
     */
    public void deleteNote(String id) {
        // Usuń plik .enc
        String filePath = noteDatabase.getFilePath(id);
        if (filePath != null) {
            File noteFile = new File(context.getFilesDir(), filePath);
            if (noteFile.exists()) {
                noteFile.delete();
            }
        }

        // Usuń z bazy
        noteDatabase.delete(id);
    }

    // ========== Sprint 7: Eksport/Import dla konkretnej notatki ==========

    /**
     * Eksportuje konkretną notatkę do pliku zabezpieczonego hasłem.
     * Sprint 7: Wersja dla multi-note - eksportuje notatkę po ID.
     *
     * @param noteId ID notatki do eksportu
     * @param password Hasło do zaszyfrowania eksportu
     * @param exportFile Plik docelowy eksportu
     * @throws IOException Błąd zapisu pliku
     * @throws GeneralSecurityException Błąd szyfrowania
     */
    public void exportNote(String noteId, char[] password, File exportFile)
            throws IOException, GeneralSecurityException {

        if (noteId == null || noteId.isEmpty()) {
            throw new IllegalArgumentException("Note ID cannot be null or empty");
        }

        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }

        // Załaduj notatkę
        NoteData note = getNote(noteId);
        if (note == null) {
            throw new FileNotFoundException("Cannot export: note does not exist (ID: " + noteId + ")");
        }

        // Przygotuj dane do eksportu (content + metadane)
        String exportData = note.getTitle() + "\n---\n" + note.getContent();
        byte[] plainTextBytes = exportData.getBytes(StandardCharsets.UTF_8);

        // Zaszyfruj hasłem użytkownika (PBKDF2)
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(plainTextBytes);
             FileOutputStream outputStream = new FileOutputStream(exportFile)) {

            PasswordCrypto.encrypt(password, inputStream, outputStream);
        }
    }

    /**
     * Importuje notatkę z pliku zabezpieczonego hasłem.
     * Sprint 7: Tworzy NOWĄ notatkę (nie nadpisuje istniejącej).
     *
     * @param password Hasło do odszyfrowania importu
     * @param importFile Plik źródłowy importu
     * @return ID nowo utworzonej notatki
     * @throws IOException Błąd odczytu pliku
     * @throws GeneralSecurityException Błąd deszyfrowania (np. błędne hasło)
     */
    public String importNoteAsNew(char[] password, File importFile)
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
        String importedData = new String(decryptedStream.toByteArray(), StandardCharsets.UTF_8);

        // Parsuj dane (format: "title\n---\ncontent")
        String title = "Zaimportowana notatka";
        String content = importedData;

        int separatorIndex = importedData.indexOf("\n---\n");
        if (separatorIndex > 0) {
            title = importedData.substring(0, separatorIndex);
            content = importedData.substring(separatorIndex + 5);
        }


        // Utwórz nową notatkę
        NoteData newNote = createNote();
        newNote.setTitle(title);
        newNote.setContent(content);

        // Zapisz
        saveNote(newNote);

        return newNote.getId();
    }
}
