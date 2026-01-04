package pl.edu.pk.securenotepad.data.crypto;

import android.content.Context;
import android.provider.Settings;

/**
 * NativeCrypto - JNI wrapper dla natywnej biblioteki C++ (native-crypto.so).
 *
 * Funkcjonalność:
 * - XOR encryption/decryption jako dodatkowa warstwa przed AES
 * - Generowanie klucza XOR opartego na device ID i timestamp
 * - Kod natywny (C++) - kompilowany do kodu maszynowego, nie bajtowego
 *
 * Utrudnia reverse engineering i analizę algorytmów szyfrowania.
 * Spełnia wymóg Sprint 5 z dokumentacji projektu.
 */
public class NativeCrypto {

    // Ładowanie natywnej biblioteki
    static {
        System.loadLibrary("native-crypto");
    }

    // ========== Native Methods (JNI) ==========

    /**
     * XOR encryption - natywna implementacja w C++.
     *
     * @param data Dane do zaszyfrowania
     * @param key Klucz XOR
     * @return Zaszyfrowane dane
     */
    public native byte[] xorEncrypt(byte[] data, byte[] key);

    /**
     * XOR decryption - natywna implementacja w C++.
     * XOR jest symetryczny - ta sama operacja co encrypt.
     *
     * @param data Dane do odszyfrowania
     * @param key Klucz XOR
     * @return Odszyfrowane dane
     */
    public native byte[] xorDecrypt(byte[] data, byte[] key);

    /**
     * Generuje klucz XOR bazując na device ID i timestamp.
     * Natywna implementacja w C++ - utrudnia reverse engineering.
     *
     * @param deviceId Android device ID (unikalne dla urządzenia)
     * @param timestamp Timestamp (System.currentTimeMillis())
     * @return 32-bajtowy klucz XOR
     */
    public native byte[] generateXorKey(String deviceId, long timestamp);

    /**
     * Zwraca informacje o natywnej bibliotece (dla testów).
     *
     * @return String z informacjami o wersji i algorytmie
     */
    public native String getLibraryInfo();

    // ========== High-level API (Java) ==========

    /**
     * Pobiera Android Device ID (Settings.Secure.ANDROID_ID).
     * Używany do generowania klucza XOR.
     *
     * @param context Context aplikacji
     * @return Device ID jako String
     */
    private String getDeviceId(Context context) {
        return Settings.Secure.getString(
            context.getContentResolver(),
            Settings.Secure.ANDROID_ID
        );
    }

    /**
     * High-level API: Szyfruje dane z automatycznym generowaniem klucza.
     * Klucz bazuje na device ID + timestamp.
     *
     * UWAGA: Timestamp jest zapisywany w pierwszych 8 bajtach zaszyfrowanych danych,
     * aby można było później odtworzyć ten sam klucz podczas deszyfrowania.
     *
     * @param context Context aplikacji
     * @param data Dane do zaszyfrowania
     * @return Zaszyfrowane dane (8 bajtów timestamp + encrypted data)
     */
    public byte[] encryptWithNativeLayer(Context context, byte[] data) {
        if (data == null || data.length == 0) {
            throw new IllegalArgumentException("Data cannot be null or empty");
        }

        String deviceId = getDeviceId(context);
        long timestamp = System.currentTimeMillis();

        // Generuj klucz XOR
        byte[] xorKey = generateXorKey(deviceId, timestamp);

        // Szyfruj dane
        byte[] encrypted = xorEncrypt(data, xorKey);

        // Dołącz timestamp na początku (8 bajtów) - potrzebny do deszyfrowania
        byte[] result = new byte[8 + encrypted.length];

        // Zapisz timestamp (big-endian)
        for (int i = 0; i < 8; i++) {
            result[i] = (byte)((timestamp >> (56 - i * 8)) & 0xFF);
        }

        // Skopiuj zaszyfrowane dane
        System.arraycopy(encrypted, 0, result, 8, encrypted.length);

        return result;
    }

    /**
     * High-level API: Odszyfrowuje dane z automatycznym odtworzeniem klucza.
     * Odczytuje timestamp z pierwszych 8 bajtów i generuje ten sam klucz.
     *
     * @param context Context aplikacji
     * @param encryptedData Zaszyfrowane dane (8 bajtów timestamp + encrypted data)
     * @return Odszyfrowane dane
     */
    public byte[] decryptWithNativeLayer(Context context, byte[] encryptedData) {
        if (encryptedData == null || encryptedData.length < 9) {
            throw new IllegalArgumentException("Encrypted data is invalid (too short)");
        }

        // Odczytaj timestamp z pierwszych 8 bajtów (big-endian)
        long timestamp = 0;
        for (int i = 0; i < 8; i++) {
            timestamp = (timestamp << 8) | (encryptedData[i] & 0xFF);
        }

        String deviceId = getDeviceId(context);

        // Regeneruj ten sam klucz XOR (device ID + timestamp)
        byte[] xorKey = generateXorKey(deviceId, timestamp);

        // Wydziel zaszyfrowane dane (pomijając 8 bajtów timestamp)
        byte[] encrypted = new byte[encryptedData.length - 8];
        System.arraycopy(encryptedData, 8, encrypted, 0, encrypted.length);

        // Odszyfruj dane
        return xorDecrypt(encrypted, xorKey);
    }

    /**
     * Sprawdza czy natywna biblioteka została poprawnie załadowana.
     *
     * @return true jeśli biblioteka działa poprawnie
     */
    public boolean isNativeLibraryLoaded() {
        try {
            String info = getLibraryInfo();
            return info != null && info.contains("SecureNotepad");
        } catch (UnsatisfiedLinkError e) {
            return false;
        }
    }
}

