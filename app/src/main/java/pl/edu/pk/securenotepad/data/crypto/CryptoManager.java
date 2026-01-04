package pl.edu.pk.securenotepad.data.crypto;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.CipherOutputStream;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Zarządza szyfrowaniem i deszyfrowaniem danych przy użyciu Android Keystore.
 * Implementacja singleton zapewniająca bezpieczne przechowywanie kluczy.
 *
 * Używa algorytmu AES/GCM/NoPadding (256-bit) dla authenticated encryption.
 */
public class CryptoManager {

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "SecureNotepadKey";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int KEY_SIZE = 256;
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    private static CryptoManager instance;
    private final KeyStore keyStore;

    private CryptoManager() throws GeneralSecurityException, IOException {
        keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);
    }

    public static synchronized CryptoManager getInstance() throws GeneralSecurityException, IOException {
        if (instance == null) {
            instance = new CryptoManager();
        }
        return instance;
    }

    /**
     * Pobiera klucz z Keystore lub generuje nowy, jeśli nie istnieje.
     */
    private SecretKey getOrCreateKey() throws GeneralSecurityException {
        if (keyStore.containsAlias(KEY_ALIAS)) {
            return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
        }
        return generateKey();
    }

    private SecretKey generateKey() throws GeneralSecurityException {
        KeyGenerator keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        );

        KeyGenParameterSpec keySpec = new KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_SIZE)
            .setRandomizedEncryptionRequired(true)
            .build();

        keyGenerator.init(keySpec);
        return keyGenerator.generateKey();
    }

    /**
     * Szyfruje dane ze strumienia wejściowego do strumienia wyjściowego.
     * Format: [12 bajtów IV][zaszyfrowane dane][16 bajtów GCM tag]
     *
     * @param inputStream Strumień z danymi do zaszyfrowania
     * @param outputStream Strumień, do którego zapisane zostaną zaszyfrowane dane
     * @throws GeneralSecurityException Błąd operacji kryptograficznych
     * @throws IOException Błąd operacji I/O
     */
    public void encrypt(InputStream inputStream, OutputStream outputStream)
            throws GeneralSecurityException, IOException {
        SecretKey key = getOrCreateKey();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key);

        byte[] iv = cipher.getIV();
        if (iv.length != GCM_IV_LENGTH) {
            throw new GeneralSecurityException("IV length must be " + GCM_IV_LENGTH + " bytes");
        }

        outputStream.write(iv);

        try (CipherOutputStream cipherOutputStream = new CipherOutputStream(outputStream, cipher)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                cipherOutputStream.write(buffer, 0, bytesRead);
            }
        }
    }

    /**
     * Odszyfrowuje dane ze strumienia wejściowego do strumienia wyjściowego.
     * Odczytuje IV z pierwszych 12 bajtów zaszyfrowanych danych.
     *
     * @param inputStream Strumień z zaszyfrowanymi danymi (z IV na początku)
     * @param outputStream Strumień, do którego zapisane zostaną odszyfrowane dane
     * @throws GeneralSecurityException Błąd operacji kryptograficznych
     * @throws IOException Błąd operacji I/O
     */
    public void decrypt(InputStream inputStream, OutputStream outputStream)
            throws GeneralSecurityException, IOException {
        SecretKey key = getOrCreateKey();

        byte[] iv = new byte[GCM_IV_LENGTH];
        int ivBytesRead = inputStream.read(iv);
        if (ivBytesRead != GCM_IV_LENGTH) {
            throw new IOException("Failed to read IV from encrypted data");
        }

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.DECRYPT_MODE, key, gcmSpec);

        try (CipherInputStream cipherInputStream = new CipherInputStream(inputStream, cipher)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = cipherInputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
        }
    }

    /**
     * Usuwa klucz kryptograficzny z AndroidKeyStore.
     * Używane przy czyszczeniu wszystkich danych aplikacji.
     *
     * @throws GeneralSecurityException Błąd operacji na Keystore
     */
    public void deleteKey() throws GeneralSecurityException {
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS);
        }
    }
}
