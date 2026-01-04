#include <jni.h>
#include <string>
#include <cstdint>
#include <cstring>
#include <android/log.h>

#define LOG_TAG "NativeCrypto"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

/**
 * XOR encryption/decryption - symetryczny algorytm.
 * Prosty ale skuteczny jako dodatkowa warstwa ochrony przed AES.
 *
 * @param data Dane do zaszyfrowania/odszyfrowania
 * @param length Długość danych
 * @param key Klucz XOR
 * @param key_length Długość klucza
 */
void xor_encrypt_decrypt(uint8_t* data, size_t length, const uint8_t* key, size_t key_length) {
    if (data == nullptr || key == nullptr || key_length == 0) {
        return;
    }

    for (size_t i = 0; i < length; i++) {
        data[i] ^= key[i % key_length];
    }
}

/**
 * JNI: XOR Encryption
 * Szyfruje dane przed głównym AES encryption (dodatkowa warstwa bezpieczeństwa).
 */
extern "C" JNIEXPORT jbyteArray JNICALL
Java_pl_edu_pk_securenotepad_data_crypto_NativeCrypto_xorEncrypt(
    JNIEnv* env,
    jobject /* this */,
    jbyteArray data,
    jbyteArray key) {

    if (data == nullptr || key == nullptr) {
        LOGI("xorEncrypt: null input");
        return nullptr;
    }

    // Pobierz długości
    jsize data_length = env->GetArrayLength(data);
    jsize key_length = env->GetArrayLength(key);

    if (data_length == 0 || key_length == 0) {
        LOGI("xorEncrypt: empty input");
        return nullptr;
    }

    // Pobierz bajty
    jbyte* data_bytes = env->GetByteArrayElements(data, nullptr);
    jbyte* key_bytes = env->GetByteArrayElements(key, nullptr);

    // Utwórz wynikową tablicę
    jbyteArray result = env->NewByteArray(data_length);
    jbyte* result_bytes = env->GetByteArrayElements(result, nullptr);

    // Skopiuj dane do wyniku
    memcpy(result_bytes, data_bytes, data_length);

    // Wykonaj XOR encryption (in-place na result)
    xor_encrypt_decrypt(
        reinterpret_cast<uint8_t*>(result_bytes),
        data_length,
        reinterpret_cast<const uint8_t*>(key_bytes),
        key_length
    );

    // Zwolnij zasoby
    env->ReleaseByteArrayElements(data, data_bytes, 0);
    env->ReleaseByteArrayElements(key, key_bytes, 0);
    env->ReleaseByteArrayElements(result, result_bytes, 0);

    LOGI("xorEncrypt: processed %d bytes with %d-byte key", data_length, key_length);
    return result;
}

/**
 * JNI: XOR Decryption
 * XOR jest symetryczny - ta sama operacja dla decrypt.
 */
extern "C" JNIEXPORT jbyteArray JNICALL
Java_pl_edu_pk_securenotepad_data_crypto_NativeCrypto_xorDecrypt(
    JNIEnv* env,
    jobject thiz,
    jbyteArray data,
    jbyteArray key) {

    // XOR decrypt = XOR encrypt (symetryczny)
    return Java_pl_edu_pk_securenotepad_data_crypto_NativeCrypto_xorEncrypt(env, thiz, data, key);
}

/**
 * JNI: Generowanie klucza XOR z device-specific data
 * Klucz bazuje na device ID i timestamp - unikalny dla urządzenia i czasu.
 *
 * @param deviceId Android device ID (Settings.Secure.ANDROID_ID)
 * @param timestamp Aktualny timestamp (System.currentTimeMillis())
 * @return 32-bajtowy klucz XOR
 */
extern "C" JNIEXPORT jbyteArray JNICALL
Java_pl_edu_pk_securenotepad_data_crypto_NativeCrypto_generateXorKey(
    JNIEnv* env,
    jobject /* this */,
    jstring deviceId,
    jlong timestamp) {

    if (deviceId == nullptr) {
        LOGI("generateXorKey: null deviceId");
        return nullptr;
    }

    // Konwertuj String → UTF-8
    const char* device_id_chars = env->GetStringUTFChars(deviceId, nullptr);
    size_t device_id_len = strlen(device_id_chars);

    // Generuj 32-bajtowy klucz
    const size_t KEY_SIZE = 32;
    uint8_t key[KEY_SIZE];

    // Algorytm: Kombinacja device_id, timestamp i pozycji
    // Używamy XOR i rotacji bitowych dla lepszej dystrybucji
    for (size_t i = 0; i < KEY_SIZE; i++) {
        uint8_t device_byte = device_id_chars[i % device_id_len];
        uint8_t time_byte = (uint8_t)((timestamp >> (i * 8)) & 0xFF);
        uint8_t position_byte = (uint8_t)(i * 7 + 13); // Magic numbers dla dodatkowej entropii

        // Kombinuj wszystkie składniki z rotacją
        key[i] = (device_byte ^ time_byte ^ position_byte);
        key[i] = (key[i] << 3) | (key[i] >> 5); // Rotacja bitowa
    }

    // Zwolnij string
    env->ReleaseStringUTFChars(deviceId, device_id_chars);

    // Zwróć jako jbyteArray
    jbyteArray result = env->NewByteArray(KEY_SIZE);
    env->SetByteArrayRegion(result, 0, KEY_SIZE, reinterpret_cast<const jbyte*>(key));

    LOGI("generateXorKey: generated %d-byte key", KEY_SIZE);
    return result;
}

/**
 * JNI: Test funkcji - zwraca informację o native library.
 * Używane do weryfikacji czy NDK działa poprawnie.
 */
extern "C" JNIEXPORT jstring JNICALL
Java_pl_edu_pk_securenotepad_data_crypto_NativeCrypto_getLibraryInfo(
    JNIEnv* env,
    jobject /* this */) {

    std::string info = "SecureNotepad Native Crypto Library\n";
    info += "Version: 1.0\n";
    info += "Algorithm: XOR with device-specific key\n";
    info += "Build: " __DATE__ " " __TIME__;

    return env->NewStringUTF(info.c_str());
}

