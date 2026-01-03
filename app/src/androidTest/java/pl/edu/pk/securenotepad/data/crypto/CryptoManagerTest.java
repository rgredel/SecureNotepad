package pl.edu.pk.securenotepad.data.crypto;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Testy instrumentowane dla CryptoManager.
 * Wymagają uruchomienia na prawdziwym urządzeniu lub emulatorze z Android Keystore.
 */
@RunWith(AndroidJUnit4.class)
public class CryptoManagerTest {

    private CryptoManager cryptoManager;

    @Before
    public void setUp() throws Exception {
        cryptoManager = CryptoManager.getInstance();
    }

    @Test
    public void testGetInstance_returnsSingleton() throws Exception {
        CryptoManager instance1 = CryptoManager.getInstance();
        CryptoManager instance2 = CryptoManager.getInstance();

        assertEquals("getInstance should return the same instance", instance1, instance2);
    }

    @Test
    public void testEncryptDecrypt_roundTrip() throws Exception {
        String originalText = "This is a secret message that should be encrypted and decrypted correctly!";

        ByteArrayInputStream inputStream = new ByteArrayInputStream(
            originalText.getBytes(StandardCharsets.UTF_8)
        );
        ByteArrayOutputStream encryptedStream = new ByteArrayOutputStream();
        cryptoManager.encrypt(inputStream, encryptedStream);

        byte[] encryptedData = encryptedStream.toByteArray();
        assertTrue("Encrypted data should not be empty", encryptedData.length > 0);
        assertTrue("Encrypted data should be longer than original",
                   encryptedData.length > originalText.length());

        ByteArrayInputStream decryptInputStream = new ByteArrayInputStream(encryptedData);
        ByteArrayOutputStream decryptedStream = new ByteArrayOutputStream();
        cryptoManager.decrypt(decryptInputStream, decryptedStream);

        String decryptedText = decryptedStream.toString(StandardCharsets.UTF_8);
        assertEquals("Decrypted text should match original", originalText, decryptedText);
    }

    @Test
    public void testEncrypt_producesDifferentOutputForSameInput() throws Exception {
        String testData = "Same input data";

        ByteArrayOutputStream output1 = new ByteArrayOutputStream();
        cryptoManager.encrypt(
            new ByteArrayInputStream(testData.getBytes(StandardCharsets.UTF_8)),
            output1
        );

        ByteArrayOutputStream output2 = new ByteArrayOutputStream();
        cryptoManager.encrypt(
            new ByteArrayInputStream(testData.getBytes(StandardCharsets.UTF_8)),
            output2
        );

        byte[] encrypted1 = output1.toByteArray();
        byte[] encrypted2 = output2.toByteArray();

        assertFalse("Two encryptions should produce different outputs (randomized IV)",
                    Arrays.equals(encrypted1, encrypted2));
    }

    @Test
    public void testEncryptDecrypt_emptyData() throws Exception {
        String emptyText = "";

        ByteArrayOutputStream encryptedStream = new ByteArrayOutputStream();
        cryptoManager.encrypt(
            new ByteArrayInputStream(emptyText.getBytes(StandardCharsets.UTF_8)),
            encryptedStream
        );

        ByteArrayOutputStream decryptedStream = new ByteArrayOutputStream();
        cryptoManager.decrypt(
            new ByteArrayInputStream(encryptedStream.toByteArray()),
            decryptedStream
        );

        assertEquals("Empty data should encrypt and decrypt correctly",
                    emptyText,
                    decryptedStream.toString(StandardCharsets.UTF_8));
    }

    @Test
    public void testEncryptDecrypt_largeData() throws Exception {
        StringBuilder largeText = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            largeText.append("Large data test. ");
        }
        String originalText = largeText.toString();

        ByteArrayOutputStream encryptedStream = new ByteArrayOutputStream();
        cryptoManager.encrypt(
            new ByteArrayInputStream(originalText.getBytes(StandardCharsets.UTF_8)),
            encryptedStream
        );

        ByteArrayOutputStream decryptedStream = new ByteArrayOutputStream();
        cryptoManager.decrypt(
            new ByteArrayInputStream(encryptedStream.toByteArray()),
            decryptedStream
        );

        assertEquals("Large data should encrypt and decrypt correctly",
                    originalText,
                    decryptedStream.toString(StandardCharsets.UTF_8));
    }
}

