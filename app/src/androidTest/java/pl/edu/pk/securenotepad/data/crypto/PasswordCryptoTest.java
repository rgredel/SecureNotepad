package pl.edu.pk.securenotepad.data.crypto;

import androidx.test.ext.junit.runners.AndroidJUnit4;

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
 * Testy instrumentowane dla PasswordCrypto.
 * Weryfikują szyfrowanie oparte na haśle (PBKDF2).
 */
@RunWith(AndroidJUnit4.class)
public class PasswordCryptoTest {

    @Test
    public void testEncryptDecrypt_roundTrip() throws Exception {
        String originalText = "Secret data encrypted with password!";
        char[] password = "MySecurePassword123!".toCharArray();

        // Encrypt
        ByteArrayInputStream inputStream = new ByteArrayInputStream(
            originalText.getBytes(StandardCharsets.UTF_8)
        );
        ByteArrayOutputStream encryptedStream = new ByteArrayOutputStream();
        PasswordCrypto.encrypt(password, inputStream, encryptedStream);

        byte[] encryptedData = encryptedStream.toByteArray();
        assertTrue("Encrypted data should not be empty", encryptedData.length > 0);
        assertTrue("Encrypted data should be longer than original",
                   encryptedData.length > originalText.length());

        // Decrypt
        ByteArrayInputStream decryptInputStream = new ByteArrayInputStream(encryptedData);
        ByteArrayOutputStream decryptedStream = new ByteArrayOutputStream();
        PasswordCrypto.decrypt(password, decryptInputStream, decryptedStream);

        String decryptedText = decryptedStream.toString(StandardCharsets.UTF_8);
        assertEquals("Decrypted text should match original", originalText, decryptedText);
    }

    @Test
    public void testEncrypt_producesDifferentOutputForSameInput() throws Exception {
        String testData = "Same input data";
        char[] password = "password123".toCharArray();

        // Encrypt twice
        ByteArrayOutputStream output1 = new ByteArrayOutputStream();
        PasswordCrypto.encrypt(
            password,
            new ByteArrayInputStream(testData.getBytes(StandardCharsets.UTF_8)),
            output1
        );

        ByteArrayOutputStream output2 = new ByteArrayOutputStream();
        PasswordCrypto.encrypt(
            password,
            new ByteArrayInputStream(testData.getBytes(StandardCharsets.UTF_8)),
            output2
        );

        byte[] encrypted1 = output1.toByteArray();
        byte[] encrypted2 = output2.toByteArray();

        assertFalse("Two encryptions should produce different outputs (randomized salt)",
                    Arrays.equals(encrypted1, encrypted2));
    }

    @Test
    public void testDecrypt_withWrongPassword_fails() throws Exception {
        String originalText = "Secret text";
        char[] correctPassword = "correct123".toCharArray();
        char[] wrongPassword = "wrong456".toCharArray();

        // Encrypt with correct password
        ByteArrayOutputStream encryptedStream = new ByteArrayOutputStream();
        PasswordCrypto.encrypt(
            correctPassword,
            new ByteArrayInputStream(originalText.getBytes(StandardCharsets.UTF_8)),
            encryptedStream
        );

        // Try to decrypt with wrong password
        boolean decryptionFailed = false;
        try {
            ByteArrayOutputStream decryptedStream = new ByteArrayOutputStream();
            PasswordCrypto.decrypt(
                wrongPassword,
                new ByteArrayInputStream(encryptedStream.toByteArray()),
                decryptedStream
            );
        } catch (Exception e) {
            // Expected - wrong password should fail
            decryptionFailed = true;
        }

        assertTrue("Decryption with wrong password should fail", decryptionFailed);
    }

    @Test
    public void testEncryptDecrypt_emptyData() throws Exception {
        String emptyText = "";
        char[] password = "password".toCharArray();

        ByteArrayOutputStream encryptedStream = new ByteArrayOutputStream();
        PasswordCrypto.encrypt(
            password,
            new ByteArrayInputStream(emptyText.getBytes(StandardCharsets.UTF_8)),
            encryptedStream
        );

        ByteArrayOutputStream decryptedStream = new ByteArrayOutputStream();
        PasswordCrypto.decrypt(
            password,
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
            largeText.append("Large data test with password. ");
        }
        String originalText = largeText.toString();
        char[] password = "strongPassword!@#".toCharArray();

        ByteArrayOutputStream encryptedStream = new ByteArrayOutputStream();
        PasswordCrypto.encrypt(
            password,
            new ByteArrayInputStream(originalText.getBytes(StandardCharsets.UTF_8)),
            encryptedStream
        );

        ByteArrayOutputStream decryptedStream = new ByteArrayOutputStream();
        PasswordCrypto.decrypt(
            password,
            new ByteArrayInputStream(encryptedStream.toByteArray()),
            decryptedStream
        );

        assertEquals("Large data should encrypt and decrypt correctly",
                    originalText,
                    decryptedStream.toString(StandardCharsets.UTF_8));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testEncrypt_withNullPassword_throwsException() throws Exception {
        PasswordCrypto.encrypt(
            null,
            new ByteArrayInputStream("test".getBytes(StandardCharsets.UTF_8)),
            new ByteArrayOutputStream()
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testEncrypt_withEmptyPassword_throwsException() throws Exception {
        PasswordCrypto.encrypt(
            new char[0],
            new ByteArrayInputStream("test".getBytes(StandardCharsets.UTF_8)),
            new ByteArrayOutputStream()
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testDecrypt_withNullPassword_throwsException() throws Exception {
        PasswordCrypto.decrypt(
            null,
            new ByteArrayInputStream("test".getBytes(StandardCharsets.UTF_8)),
            new ByteArrayOutputStream()
        );
    }
}

