package pl.edu.pk.securenotepad.ui.main;

import android.content.Context;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;

import pl.edu.pk.securenotepad.data.repository.NoteRepository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Testy E2E dla eksportu/importu/czyszczenia notatek.
 * Weryfikują pełny flow: UI → ViewModel → Repository → File/Keystore
 */
@RunWith(AndroidJUnit4.class)
public class MainActivityExportImportTest {

    @Rule
    public ActivityScenarioRule<MainActivity> activityRule =
            new ActivityScenarioRule<>(MainActivity.class);

    private Context context;
    private NoteRepository repository;

    @Before
    public void setUp() throws Exception {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        repository = new NoteRepository(context);

        // Cleanup przed testami
        if (repository.noteExists()) {
            repository.deleteNote();
        }
    }

    @After
    public void tearDown() {
        // Cleanup po testach
        try {
            if (repository.noteExists()) {
                repository.deleteNote();
            }
        } catch (Exception e) {
            // Ignore
        }
    }

    @Test
    public void testExportImportRoundTrip() throws Exception {
        // Arrange: Zapisz notatkę
        String originalNote = "Test note for export/import round-trip";
        repository.saveNote(originalNote);
        assertTrue("Note should exist", repository.noteExists());

        char[] password = "testPassword123".toCharArray();
        File exportFile = new File(context.getCacheDir(), "test_export_roundtrip.enc");

        // Act: Eksportuj
        repository.exportNote(password, exportFile);
        assertTrue("Export file should exist", exportFile.exists());
        assertTrue("Export file should not be empty", exportFile.length() > 0);

        // Usuń oryginalną notatkę i klucz
        repository.clearAllData();
        assertFalse("Note should be deleted after clearAllData", repository.noteExists());

        // Act: Importuj
        char[] importPassword = "testPassword123".toCharArray();
        repository.importNote(importPassword, exportFile);

        // Assert: Zaimportowana notatka powinna być identyczna
        String importedNote = repository.loadNote();
        assertEquals("Imported note should match original", originalNote, importedNote);

        // Cleanup
        exportFile.delete();
        repository.deleteNote();
    }

    @Test
    public void testExportWithWrongPasswordOnImport_fails() throws Exception {
        // Arrange
        repository.saveNote("Secret note");
        char[] correctPassword = "correct123".toCharArray();
        File exportFile = new File(context.getCacheDir(), "test_wrong_password.enc");

        // Export z prawidłowym hasłem
        repository.exportNote(correctPassword, exportFile);
        repository.deleteNote();

        // Act & Assert: Import z błędnym hasłem powinien zakończyć się błędem
        char[] wrongPassword = "wrong456".toCharArray();
        boolean importFailed = false;
        try {
            repository.importNote(wrongPassword, exportFile);
        } catch (Exception e) {
            importFailed = true;
        }

        assertTrue("Import with wrong password should fail", importFailed);
        assertFalse("Note should not be imported after failed import", repository.noteExists());

        // Cleanup
        exportFile.delete();
    }

    @Test
    public void testClearAllData_removesEverything() throws Exception {
        // Arrange: Zapisz notatkę
        repository.saveNote("Note to be cleared");
        assertTrue("Note should exist", repository.noteExists());

        // Act: Wyczyść wszystkie dane
        repository.clearAllData();

        // Assert: Notatka i klucz zostały usunięte
        assertFalse("Note should be deleted", repository.noteExists());

        // Assert: Można zapisać nową notatkę (nowy klucz został utworzony)
        String newNote = "New note after clear";
        repository.saveNote(newNote);
        String loaded = repository.loadNote();
        assertEquals("New note should be saved correctly", newNote, loaded);

        // Cleanup
        repository.deleteNote();
    }

    @Test
    public void testExportNonexistentNote_fails() throws Exception {
        // Arrange: Upewnij się że notatka nie istnieje
        if (repository.noteExists()) {
            repository.deleteNote();
        }

        // Act & Assert: Eksport bez notatki powinien zakończyć się błędem
        char[] password = "password".toCharArray();
        File exportFile = new File(context.getCacheDir(), "test_nonexistent.enc");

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
    public void testImportOverwritesExistingNote() throws Exception {
        // Arrange: Zapisz oryginalną notatkę
        String originalNote = "Original note";
        repository.saveNote(originalNote);

        // Przygotuj plik do importu z inną treścią
        String exportedNote = "Exported note - different content";
        repository.saveNote(exportedNote);
        char[] password = "pass123".toCharArray();
        File exportFile = new File(context.getCacheDir(), "test_overwrite.enc");
        repository.exportNote(password, exportFile);

        // Przywróć oryginalną notatkę
        repository.saveNote(originalNote);

        // Act: Importuj (powinno nadpisać)
        char[] importPassword = "pass123".toCharArray();
        repository.importNote(importPassword, exportFile);

        // Assert: Aktualna notatka powinna być zaimportowana
        String currentNote = repository.loadNote();
        assertEquals("Imported note should overwrite existing", exportedNote, currentNote);

        // Cleanup
        exportFile.delete();
        repository.deleteNote();
    }
}

