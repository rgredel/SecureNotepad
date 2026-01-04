package pl.edu.pk.securenotepad.data.crypto;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Testy instrumentowane dla NativeCrypto (JNI + C++).
 * 
 * UWAGA: Wymagają skompilowanej biblioteki native-crypto.so (NDK).
 * Jeśli NDK nie jest zainstalowane, testy będą failować z UnsatisfiedLinkError.
 */
@RunWith(AndroidJUnit4.class)
public class NativeCryptoTest {

    private Context context;
    private NativeCrypto nativeCrypto;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        nativeCrypto = new NativeCrypto();
    }

    @Test
    public void testNativeLibraryLoaded() {
        // Sprawdź czy biblioteka natywna została załadowana
        boolean isLoaded = nativeCrypto.isNativeLibraryLoaded();
        assertTrue("Native library should be loaded", isLoaded);
    }

    @Test
    public void testGetLibraryInfo() {
        String info = nativeCrypto.getLibraryInfo();
        assertNotNull("Library info should not be null", info);
        assertTrue("Info should contain library name", info.contains("SecureNotepad"));
        assertTrue("Info should contain version", info.contains("Version"));
    }

    @Test
    public void testGenerateXorKey() {
        String deviceId = "test-device-12345";
        long timestamp = System.currentTimeMillis();
        
        byte[] key = nativeCrypto.generateXorKey(deviceId, timestamp);
        
        assertNotNull("Key should not be null", key);
        assertEquals("Key should be 32 bytes", 32, key.length);
    }

    @Test
    public void testGenerateXorKey_consistency() {
        // Ten sam device ID i timestamp powinien dać ten sam klucz
        String deviceId = "test-device-12345";
        long timestamp = 1234567890L;
        
        byte[] key1 = nativeCrypto.generateXorKey(deviceId, timestamp);
        byte[] key2 = nativeCrypto.generateXorKey(deviceId, timestamp);
        
        assertArrayEquals("Keys should be identical for same inputs", key1, key2);
    }

    @Test
    public void testGenerateXorKey_differentForDifferentInputs() {
        String deviceId1 = "device-1";
        String deviceId2 = "device-2";
        long timestamp = System.currentTimeMillis();
        
        byte[] key1 = nativeCrypto.generateXorKey(deviceId1, timestamp);
        byte[] key2 = nativeCrypto.generateXorKey(deviceId2, timestamp);
        
        assertFalse("Keys should be different for different device IDs",
                   Arrays.equals(key1, key2));
    }

    @Test
    public void testXorEncryptDecrypt_roundTrip() {
        byte[] plainData = "Hello, Native Crypto!".getBytes();
        byte[] key = "secret-key-32-bytes-long-xor!".getBytes();
        
        // Encrypt
        byte[] encrypted = nativeCrypto.xorEncrypt(plainData, key);
        assertNotNull("Encrypted data should not be null", encrypted);
        assertEquals("Encrypted data should have same length", plainData.length, encrypted.length);
        
        // Decrypt
        byte[] decrypted = nativeCrypto.xorDecrypt(encrypted, key);
        assertNotNull("Decrypted data should not be null", decrypted);
        
        // Verify round-trip
        assertArrayEquals("Decrypted data should match original", plainData, decrypted);
    }

    @Test
    public void testXorEncrypt_differentOutputForSameInput() {
        // XOR z tym samym kluczem daje ten sam output, ale inny niż input
        byte[] plainData = "Test data".getBytes();
        byte[] key = "key123".getBytes();
        
        byte[] encrypted = nativeCrypto.xorEncrypt(plainData, key);
        
        assertFalse("Encrypted should be different from plaintext",
                   Arrays.equals(plainData, encrypted));
    }

    @Test
    public void testXorIsSymmetric() {
        // XOR encryption i decryption to ta sama operacja
        byte[] data = "Symmetric test".getBytes();
        byte[] key = "mykey".getBytes();
        
        byte[] result1 = nativeCrypto.xorEncrypt(data, key);
        byte[] result2 = nativeCrypto.xorDecrypt(data, key);
        
        assertArrayEquals("XOR encrypt and decrypt should be identical", result1, result2);
    }

    @Test
    public void testEncryptWithNativeLayer_roundTrip() {
        byte[] plainData = "Test data for high-level API".getBytes();
        
        // Encrypt with native layer (includes timestamp)
        byte[] encrypted = nativeCrypto.encryptWithNativeLayer(context, plainData);
        
        assertNotNull("Encrypted data should not be null", encrypted);
        assertTrue("Encrypted data should be longer (includes 8-byte timestamp)",
                  encrypted.length > plainData.length);
        
        // Decrypt with native layer
        byte[] decrypted = nativeCrypto.decryptWithNativeLayer(context, encrypted);
        
        assertNotNull("Decrypted data should not be null", decrypted);
        assertArrayEquals("Decrypted data should match original", plainData, decrypted);
    }

    @Test
    public void testEncryptWithNativeLayer_differentDeviceIdGivesDifferentOutput() {
        // Symulacja różnych urządzeń - w rzeczywistości device ID jest stały,
        // ale tutaj testujemy że timestamp zmienia output
        byte[] plainData = "Test".getBytes();
        
        byte[] encrypted1 = nativeCrypto.encryptWithNativeLayer(context, plainData);
        
        // Poczekaj 1ms aby timestamp się zmienił
        try {
            Thread.sleep(2);
        } catch (InterruptedException e) {
            // Ignore
        }
        
        byte[] encrypted2 = nativeCrypto.encryptWithNativeLayer(context, plainData);
        
        // Outputs powinny być różne (różne timestampy)
        assertFalse("Encrypted data should be different due to different timestamps",
                   Arrays.equals(encrypted1, encrypted2));
    }

    @Test
    public void testEncryptWithNativeLayer_emptyDataThrows() {
        try {
            nativeCrypto.encryptWithNativeLayer(context, new byte[0]);
            assertTrue("Should throw IllegalArgumentException for empty data", false);
        } catch (IllegalArgumentException e) {
            // Expected
            assertTrue(true);
        }
    }

    @Test
    public void testDecryptWithNativeLayer_tooShortDataThrows() {
        try {
            // Data musi mieć co najmniej 9 bajtów (8 timestamp + 1 data)
            nativeCrypto.decryptWithNativeLayer(context, new byte[5]);
            assertTrue("Should throw IllegalArgumentException for too short data", false);
        } catch (IllegalArgumentException e) {
            // Expected
            assertTrue(true);
        }
    }

    @Test
    public void testXorEncrypt_largeData() {
        // Test z większymi danymi (1KB)
        byte[] plainData = new byte[1024];
        for (int i = 0; i < plainData.length; i++) {
            plainData[i] = (byte)(i % 256);
        }
        
        byte[] key = "test-key-for-large-data-xor32".getBytes();
        
        byte[] encrypted = nativeCrypto.xorEncrypt(plainData, key);
        byte[] decrypted = nativeCrypto.xorDecrypt(encrypted, key);
        
        assertArrayEquals("Large data round-trip should work", plainData, decrypted);
    }
}

