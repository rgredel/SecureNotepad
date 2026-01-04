package pl.edu.pk.securenotepad.data.repository;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileNotFoundException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertNotNull;

/**
 * Testy instrumentowane dla NoteRepository.
 * Wymagają uruchomienia na prawdziwym urządzeniu lub emulatorze (Android Keystore).
 */
@RunWith(AndroidJUnit4.class)
public class NoteRepositoryTest {

    private Context context;
    private NoteRepository repository;

    @Before
    public void setUp() throws Exception {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        repository = new NoteRepository(context);
        // Cleanup przed testem
        repository.deleteNote();
    }

    @After
    public void tearDown() {
        // Cleanup po teście
        if (repository != null) {
            repository.deleteNote();
        }
    }

    @Test
    public void testConstructor_withValidContext_succeeds() throws Exception {
        NoteRepository repo = new NoteRepository(context);
        assertNotNull("Repository should be created", repo);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructor_withNullContext_throwsException() throws Exception {
        new NoteRepository(null);
    }

    @Test
    public void testSaveNote_createsEncryptedFile() throws Exception {
        String testNote = "This is a test note";

        repository.saveNote(testNote);

        assertTrue("Note file should exist after save", repository.noteExists());
    }

    @Test
    public void testSaveAndLoadNote_roundTrip() throws Exception {
        String originalNote = "This is my secret note with some special characters: !@#$%^&*()";

        repository.saveNote(originalNote);
        String loadedNote = repository.loadNote();

        assertEquals("Loaded note should match saved note", originalNote, loadedNote);
    }

    @Test
    public void testSaveNote_overwritesPreviousNote() throws Exception {
        String firstNote = "First note";
        String secondNote = "Second note that should overwrite the first";

        repository.saveNote(firstNote);
        repository.saveNote(secondNote);
        String loadedNote = repository.loadNote();

        assertEquals("Should load the second note", secondNote, loadedNote);
    }

    @Test
    public void testLoadNote_withoutSaving_throwsFileNotFoundException() {
        try {
            repository.loadNote();
            assertTrue("Should have thrown FileNotFoundException", false);
        } catch (FileNotFoundException e) {
            // Expected
            assertTrue(true);
        } catch (Exception e) {
            assertTrue("Should throw FileNotFoundException, got: " + e.getClass(), false);
        }
    }

    @Test
    public void testNoteExists_returnsFalseWhenNoNote() {
        assertFalse("Note should not exist initially", repository.noteExists());
    }

    @Test
    public void testNoteExists_returnsTrueAfterSave() throws Exception {
        repository.saveNote("Test note");
        assertTrue("Note should exist after save", repository.noteExists());
    }

    @Test
    public void testDeleteNote_removesNote() throws Exception {
        repository.saveNote("Note to delete");

        boolean deleted = repository.deleteNote();

        assertTrue("Delete should return true", deleted);
        assertFalse("Note should not exist after delete", repository.noteExists());
    }

    @Test
    public void testDeleteNote_withoutNote_returnsFalse() {
        boolean deleted = repository.deleteNote();
        assertFalse("Delete of non-existent note should return false", deleted);
    }

    @Test
    public void testSaveNote_withEmptyString() throws Exception {
        String emptyNote = "";

        repository.saveNote(emptyNote);
        String loadedNote = repository.loadNote();

        assertEquals("Empty note should be saved and loaded correctly", emptyNote, loadedNote);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSaveNote_withNull_throwsException() throws Exception {
        repository.saveNote(null);
    }

    @Test
    public void testSaveNote_withLongText() throws Exception {
        StringBuilder longText = new StringBuilder();
        for (int i = 0; i < 10000; i++) {
            longText.append("This is line ").append(i).append(" of a very long note.\n");
        }
        String originalNote = longText.toString();

        repository.saveNote(originalNote);
        String loadedNote = repository.loadNote();

        assertEquals("Long note should be saved and loaded correctly", originalNote, loadedNote);
    }

    @Test
    public void testSaveNote_withUnicodeCharacters() throws Exception {
        String unicodeNote = "Zażółć gęślą jaźń 🔐 密码 пароль";

        repository.saveNote(unicodeNote);
        String loadedNote = repository.loadNote();

        assertEquals("Unicode characters should be preserved", unicodeNote, loadedNote);
    }

    @Test
    public void testSaveNote_withNewlines() throws Exception {
        String multilineNote = "Line 1\nLine 2\nLine 3\n\nLine 5";

        repository.saveNote(multilineNote);
        String loadedNote = repository.loadNote();

        assertEquals("Newlines should be preserved", multilineNote, loadedNote);
    }

    @Test
    public void testMultipleSaveLoadCycles() throws Exception {
        for (int i = 0; i < 10; i++) {
            String note = "Note iteration " + i;
            repository.saveNote(note);
            String loaded = repository.loadNote();
            assertEquals("Iteration " + i + " should match", note, loaded);
        }
    }

    @Test
    public void testSaveLoadDelete_fullCycle() throws Exception {
        String testNote = "Full cycle test note";

        // Save
        assertFalse("Note should not exist initially", repository.noteExists());
        repository.saveNote(testNote);
        assertTrue("Note should exist after save", repository.noteExists());

        // Load
        String loadedNote = repository.loadNote();
        assertEquals("Loaded note should match", testNote, loadedNote);

        // Delete
        boolean deleted = repository.deleteNote();
        assertTrue("Delete should succeed", deleted);
        assertFalse("Note should not exist after delete", repository.noteExists());
    }

    @Test
    public void testConcurrentRepository_usingSameKeystore() throws Exception {
        // Test że dwa instancje repository używają tego samego klucza z Keystore
        NoteRepository repo1 = new NoteRepository(context);
        NoteRepository repo2 = new NoteRepository(context);

        String originalNote = "Note saved by repo1";
        repo1.saveNote(originalNote);

        // repo2 powinno móc odczytać notatkę zapisaną przez repo1
        String loadedByRepo2 = repo2.loadNote();
        assertEquals("repo2 should be able to decrypt note from repo1", originalNote, loadedByRepo2);

        repo1.deleteNote();
    }

    @Test
    public void testClearAllData_removesNoteAndKey() throws Exception {
        // Arrange: Zapisz notatkę
        String testNote = "Secret note to be cleared";
        repository.saveNote(testNote);
        assertTrue("Note should exist before clearing", repository.noteExists());

        // Act: Wyczyść wszystkie dane
        repository.clearAllData();

        // Assert: Notatka została usunięta
        assertFalse("Note file should be deleted", repository.noteExists());

        // Assert: Nowy klucz został utworzony - stare dane nie mogą być odszyfrowane
        // Zapisz nową notatkę (utworzy nowy klucz)
        String newNote = "New note after clearing";
        repository.saveNote(newNote);
        String loadedNote = repository.loadNote();
        assertEquals("New note should be saved and loaded correctly", newNote, loadedNote);

        // Cleanup
        repository.deleteNote();
    }

    @Test
    public void testClearAllData_whenNoNote_shouldNotFail() throws Exception {
        // Arrange: Upewnij się, że nie ma notatki
        if (repository.noteExists()) {
            repository.deleteNote();
        }

        // Act & Assert: Czyszczenie bez notatki nie powinno rzucić wyjątku
        repository.clearAllData();
        assertFalse("Note should still not exist", repository.noteExists());
    }

    @Test
    public void testClearAllData_permanentlyDestroysData() throws Exception {
        // Arrange: Zapisz notatkę i zachowaj zaszyfrowane dane
        String originalNote = "Sensitive data that must be destroyed";
        repository.saveNote(originalNote);

        // Symulacja odczytu zaszyfrowanych danych przed usunięciem
        byte[] encryptedDataBeforeClear = FileHelper.readFile(context, "encrypted_note.dat");
        assertTrue("Encrypted data should exist", encryptedDataBeforeClear.length > 0);

        // Act: Permanentnie wyczyść dane
        repository.clearAllData();

        // Assert: Plik nie istnieje
        assertFalse("File should be deleted", repository.noteExists());

        // Assert: Stare zaszyfrowane dane nie mogą być odszyfrowane nawet jeśli ktoś je zachował
        // (bo klucz został usunięty z Keystore)
        // Próba zapisania tych danych z powrotem i odczytania zakończy się błędem
        FileHelper.saveFile(context, "encrypted_note.dat", encryptedDataBeforeClear);

        boolean decryptionFailed = false;
        try {
            repository.loadNote();
        } catch (Exception e) {
            // Oczekiwany błąd - stary klucz został usunięty
            decryptionFailed = true;
        }

        assertTrue("Old encrypted data should not be decryptable after clearAllData",
                  decryptionFailed);

        // Cleanup
        repository.deleteNote();
    }

    @Test
    public void testExportImport_roundTrip() throws Exception {
        // Arrange: Zapisz notatkę
        String originalNote = "Exported note content with special chars: @#$%^&*()";
        repository.saveNote(originalNote);

        char[] password = "ExportPassword123!".toCharArray();
        File exportFile = new File(context.getFilesDir(), "test_export.enc");

        // Act: Eksportuj
        repository.exportNote(password, exportFile);
        assertTrue("Export file should exist", exportFile.exists());
        assertTrue("Export file should not be empty", exportFile.length() > 0);

        // Usuń oryginalną notatkę
        repository.deleteNote();
        assertFalse("Original note should be deleted", repository.noteExists());

        // Importuj z powrotem
        repository.importNote(password, exportFile);

        // Assert: Zaimportowana notatka powinna być identyczna
        String importedNote = repository.loadNote();
        assertEquals("Imported note should match original", originalNote, importedNote);

        // Cleanup
        repository.deleteNote();
        exportFile.delete();
    }

    @Test
    public void testExport_createsPasswordProtectedFile() throws Exception {
        // Arrange
        String noteContent = "Secret note for export";
        repository.saveNote(noteContent);

        char[] password = "password123".toCharArray();
        File exportFile = new File(context.getFilesDir(), "test_export2.enc");

        // Act
        repository.exportNote(password, exportFile);

        // Assert: Plik istnieje i zawiera zaszyfrowane dane
        assertTrue("Export file should exist", exportFile.exists());

        // Weryfikuj że zawartość pliku NIE jest plaintext
        byte[] fileContent = FileHelper.readFile(context, exportFile.getName());
        String fileAsString = new String(fileContent);
        assertFalse("File should not contain plaintext", fileAsString.contains(noteContent));

        // Cleanup
        repository.deleteNote();
        exportFile.delete();
    }

    @Test
    public void testImport_withWrongPassword_fails() throws Exception {
        // Arrange: Eksportuj z jednym hasłem
        repository.saveNote("Test note");
        char[] correctPassword = "correct123".toCharArray();
        char[] wrongPassword = "wrong456".toCharArray();
        File exportFile = new File(context.getFilesDir(), "test_export3.enc");

        repository.exportNote(correctPassword, exportFile);
        repository.deleteNote();

        // Act & Assert: Import z błędnym hasłem powinien zakończyć się błędem
        boolean importFailed = false;
        try {
            repository.importNote(wrongPassword, exportFile);
        } catch (Exception e) {
            importFailed = true;
        }

        assertTrue("Import with wrong password should fail", importFailed);
        assertFalse("Note should not be created after failed import", repository.noteExists());

        // Cleanup
        exportFile.delete();
    }

    @Test
    public void testExport_withoutNote_fails() throws Exception {
        // Arrange: Upewnij się że notatka nie istnieje
        if (repository.noteExists()) {
            repository.deleteNote();
        }

        char[] password = "password".toCharArray();
        File exportFile = new File(context.getFilesDir(), "test_export4.enc");

        // Act & Assert
        boolean exportFailed = false;
        try {
            repository.exportNote(password, exportFile);
        } catch (Exception e) {
            exportFailed = true;
        }

        assertTrue("Export without note should fail", exportFailed);
        assertFalse("Export file should not be created", exportFile.exists());

        // Cleanup
        exportFile.delete();
    }

    @Test
    public void testImport_overwritesExistingNote() throws Exception {
        // Arrange: Zapisz notatkę, potem eksportuj inną
        String existingNote = "Existing note";
        repository.saveNote(existingNote);

        String exportedNote = "Exported note - different content";
        NoteRepository tempRepo = new NoteRepository(context);
        tempRepo.saveNote(exportedNote);

        char[] password = "pass123".toCharArray();
        File exportFile = new File(context.getFilesDir(), "test_export5.enc");
        tempRepo.exportNote(password, exportFile);
        tempRepo.deleteNote();

        // Act: Importuj (powinno nadpisać istniejącą notatkę)
        repository.importNote(password, exportFile);

        // Assert
        String currentNote = repository.loadNote();
        assertEquals("Imported note should overwrite existing", exportedNote, currentNote);
        assertNotEquals("Should not contain old note", existingNote, currentNote);

        // Cleanup
        repository.deleteNote();
        exportFile.delete();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testExport_withNullPassword_throwsException() throws Exception {
        repository.saveNote("test");
        File exportFile = new File(context.getFilesDir(), "test.enc");
        repository.exportNote(null, exportFile);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testImport_withNullPassword_throwsException() throws Exception {
        File importFile = new File(context.getFilesDir(), "test.enc");
        repository.importNote(null, importFile);
    }
}
