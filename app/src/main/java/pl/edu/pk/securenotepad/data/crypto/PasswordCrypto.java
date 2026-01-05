package pl.edu.pk.securenotepad.data.crypto;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.security.spec.KeySpec;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Klasa do szyfrowania i deszyfrowania danych przy użyciu hasła użytkownika.
 * Wykorzystuje PBKDF2 do derywacji klucza z hasła.
 *
 * Niezależna od AndroidKeyStore - umożliwia eksport/import danych między urządzeniami.
 */
public class PasswordCrypto {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int KEY_SIZE = 256;
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;
    private static final int SALT_LENGTH = 32;

    // PBKDF2 parameters
    private static final String PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int PBKDF2_ITERATIONS = 100000; // OWASP recommendation

    /**
     * Szyfruje dane przy użyciu hasła.
     * Format: [32B salt][12B IV][encrypted data + GCM tag]
     */
    public static void encrypt(char[] password, InputStream inputStream, OutputStream outputStream)
            throws GeneralSecurityException, IOException {

        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }

        // Read all input data first
        ByteArrayOutputStream inputBuffer = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int bytesRead;
        while ((bytesRead = inputStream.read(buffer)) != -1) {
            inputBuffer.write(buffer, 0, bytesRead);
        }
        byte[] plaintext = inputBuffer.toByteArray();

        // Generate random salt
        byte[] salt = new byte[SALT_LENGTH];
        SecureRandom random = new SecureRandom();
        random.nextBytes(salt);

        // Derive key from password using PBKDF2
        SecretKey key = deriveKey(password, salt);

        // Generate random IV
        byte[] iv = new byte[GCM_IV_LENGTH];
        random.nextBytes(iv);

        // Initialize cipher
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.ENCRYPT_MODE, key, gcmSpec);

        // Encrypt using doFinal (includes GCM tag!)
        byte[] ciphertext = cipher.doFinal(plaintext);

        // Write: salt + IV + ciphertext (with tag)
        outputStream.write(salt);
        outputStream.write(iv);
        outputStream.write(ciphertext);
        outputStream.flush();
    }

    /**
     * Odszyfrowuje dane przy użyciu hasła.
     * Odczytuje salt i IV z początku strumienia.
     */
    public static void decrypt(char[] password, InputStream inputStream, OutputStream outputStream)
            throws GeneralSecurityException, IOException {

        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }

        // Read salt
        byte[] salt = new byte[SALT_LENGTH];
        int saltBytesRead = inputStream.read(salt);
        if (saltBytesRead != SALT_LENGTH) {
            throw new IOException("Failed to read salt from encrypted data");
        }

        // Read IV
        byte[] iv = new byte[GCM_IV_LENGTH];
        int ivBytesRead = inputStream.read(iv);
        if (ivBytesRead != GCM_IV_LENGTH) {
            throw new IOException("Failed to read IV from encrypted data");
        }

        // Read all remaining data (ciphertext + tag)
        ByteArrayOutputStream ciphertextBuffer = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int bytesRead;
        while ((bytesRead = inputStream.read(buffer)) != -1) {
            ciphertextBuffer.write(buffer, 0, bytesRead);
        }
        byte[] ciphertext = ciphertextBuffer.toByteArray();

        // Derive key from password using the same salt
        SecretKey key = deriveKey(password, salt);

        // Initialize cipher
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.DECRYPT_MODE, key, gcmSpec);

        // Decrypt using doFinal (verifies GCM tag!)
        byte[] plaintext = cipher.doFinal(ciphertext);

        outputStream.write(plaintext);
        outputStream.flush();
    }

    /**
     * Derywuje klucz kryptograficzny z hasła przy użyciu PBKDF2.
     */
    private static SecretKey deriveKey(char[] password, byte[] salt)
            throws GeneralSecurityException {

        SecretKeyFactory factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM);
        KeySpec spec = new PBEKeySpec(password, salt, PBKDF2_ITERATIONS, KEY_SIZE);
        SecretKey tmp = factory.generateSecret(spec);
        return new SecretKeySpec(tmp.getEncoded(), "AES");
    }
}

