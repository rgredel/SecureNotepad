package pl.edu.pk.securenotepad.data.repository;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.FileNotFoundException;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Testy instrumentowane dla FileHelper.
 * Wymagają uruchomienia na prawdziwym urządzeniu lub emulatorze.
 */
@RunWith(AndroidJUnit4.class)
public class FileHelperTest {

    private Context context;
    private static final String TEST_FILENAME = "test_file.txt";

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        // Cleanup przed testem
        FileHelper.deleteFile(context, TEST_FILENAME);
    }

    @After
    public void tearDown() {
        // Cleanup po teście
        FileHelper.deleteFile(context, TEST_FILENAME);
    }

    @Test
    public void testSaveFile_createsFile() throws Exception {
        byte[] data = "Test data".getBytes(StandardCharsets.UTF_8);

        FileHelper.saveFile(context, TEST_FILENAME, data);

        assertTrue("File should exist after save",
                   FileHelper.fileExists(context, TEST_FILENAME));
    }

    @Test
    public void testSaveAndReadFile_roundTrip() throws Exception {
        String originalText = "This is test data for file operations";
        byte[] originalData = originalText.getBytes(StandardCharsets.UTF_8);

        FileHelper.saveFile(context, TEST_FILENAME, originalData);
        byte[] readData = FileHelper.readFile(context, TEST_FILENAME);

        assertArrayEquals("Read data should match saved data", originalData, readData);
        assertEquals("Text should match after round trip",
                    originalText,
                    new String(readData, StandardCharsets.UTF_8));
    }

    @Test
    public void testSaveFile_overwritesExisting() throws Exception {
        byte[] data1 = "First data".getBytes(StandardCharsets.UTF_8);
        byte[] data2 = "Second data".getBytes(StandardCharsets.UTF_8);

        FileHelper.saveFile(context, TEST_FILENAME, data1);
        FileHelper.saveFile(context, TEST_FILENAME, data2);

        byte[] readData = FileHelper.readFile(context, TEST_FILENAME);
        assertArrayEquals("File should contain second data", data2, readData);
    }

    @Test
    public void testFileExists_returnsFalseForNonExistentFile() {
        assertFalse("Non-existent file should return false",
                    FileHelper.fileExists(context, "non_existent_file.txt"));
    }

    @Test
    public void testFileExists_returnsTrueForExistingFile() throws Exception {
        byte[] data = "Test".getBytes(StandardCharsets.UTF_8);
        FileHelper.saveFile(context, TEST_FILENAME, data);

        assertTrue("Existing file should return true",
                   FileHelper.fileExists(context, TEST_FILENAME));
    }

    @Test
    public void testDeleteFile_removesFile() throws Exception {
        byte[] data = "Test data".getBytes(StandardCharsets.UTF_8);
        FileHelper.saveFile(context, TEST_FILENAME, data);

        boolean deleted = FileHelper.deleteFile(context, TEST_FILENAME);

        assertTrue("Delete should return true", deleted);
        assertFalse("File should not exist after delete",
                    FileHelper.fileExists(context, TEST_FILENAME));
    }

    @Test
    public void testDeleteFile_returnsFalseForNonExistentFile() {
        boolean deleted = FileHelper.deleteFile(context, "non_existent.txt");

        assertFalse("Delete of non-existent file should return false", deleted);
    }

    @Test(expected = FileNotFoundException.class)
    public void testReadFile_throwsExceptionForNonExistentFile() throws Exception {
        FileHelper.readFile(context, "non_existent.txt");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSaveFile_throwsExceptionForNullContext() throws Exception {
        FileHelper.saveFile(null, TEST_FILENAME, new byte[0]);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSaveFile_throwsExceptionForNullFilename() throws Exception {
        FileHelper.saveFile(context, null, new byte[0]);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSaveFile_throwsExceptionForEmptyFilename() throws Exception {
        FileHelper.saveFile(context, "", new byte[0]);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSaveFile_throwsExceptionForNullData() throws Exception {
        FileHelper.saveFile(context, TEST_FILENAME, null);
    }

    @Test
    public void testSaveFile_handlesEmptyData() throws Exception {
        byte[] emptyData = new byte[0];

        FileHelper.saveFile(context, TEST_FILENAME, emptyData);
        byte[] readData = FileHelper.readFile(context, TEST_FILENAME);

        assertArrayEquals("Empty data should be saved and read correctly", emptyData, readData);
    }

    @Test
    public void testSaveFile_handlesLargeData() throws Exception {
        byte[] largeData = new byte[1024 * 1024]; // 1 MB
        for (int i = 0; i < largeData.length; i++) {
            largeData[i] = (byte) (i % 256);
        }

        FileHelper.saveFile(context, TEST_FILENAME, largeData);
        byte[] readData = FileHelper.readFile(context, TEST_FILENAME);

        assertArrayEquals("Large data should be saved and read correctly", largeData, readData);
    }
}

