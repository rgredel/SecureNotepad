# SecureNotepad - Release v1.1

**Data wydania:** 4 stycznia 2026  
**Wersja:** 1.1 (versionCode: 2)  
**Rozmiar APK:** ~2.85 MB  
**Build:** Release (signed, minified, obfuscated)

---

## 🎉 Nowe funkcjonalności

### 📤 Eksport i Import Danych
- **Eksport notatek** do pliku zabezpieczonego hasłem
- **Import notatek** z pliku (przenoszenie między urządzeniami)
- Szyfrowanie PBKDF2 z 100,000 iteracji (OWASP standard)
- Niezależne od AndroidKeyStore - działa cross-device
- Randomizowana sól dla każdego eksportu

### 🧹 Czyszczenie Danych
- **Funkcja "Wyczyść wszystko"** - permanentne usuwanie
- Usuwa zaszyfrowane pliki z notatkami
- Usuwa klucze kryptograficzne z AndroidKeyStore
- Niemożliwe odzyskanie danych po wyczyszczeniu

### 🔒 Zwiększone Bezpieczeństwo
- **ProGuard włączony** - minifikacja i obfuskacja kodu
- Utrudniona inżynieria wsteczna
- Zachowanie numerów linii dla debugowania
- Dedykowane reguły dla klas crypto/repository/ViewModel

---

## 🛠️ Szczegóły techniczne

### Kryptografia
- **AndroidKeyStore**: AES-256-GCM dla lokalnych notatek
- **PBKDF2**: Derywacja klucza z hasła (eksport/import)
- **GCM Mode**: Authenticated encryption (ochrona przed modyfikacją)
- **Randomizacja**: IV i salt dla każdej operacji

### Architektura
- **MVVM Pattern** (zgodnie z Android Architecture Guidelines)
- **Repository Pattern** jako single source of truth
- **Singleton CryptoManager** dla zarządzania kluczami
- **Clean Code** - kod samodokumentujący się

### Testy
- **58 testów instrumentowanych** (100% success rate)
  - CryptoManager: 7 testów
  - PasswordCrypto: 8 testów
  - NoteRepository: 29 testów (z eksport/import/czyszczenie)
  - FileHelper: 14 testów

---

## 📦 Instalacja

### Wymagania
- Android 11 (API 30) lub nowszy
- ~3 MB wolnej przestrzeni

### Krok po kroku
1. **Odinstaluj** starą wersję (jeśli istnieje)
2. **Włącz** instalację z nieznanych źródeł w ustawieniach Androida
3. **Zainstaluj** `SecureNotepad-v1.1-release.apk`
4. **Uruchom** aplikację

### ADB Install
```bash
adb install -r SecureNotepad-v1.1-release.apk
```

---

## 🔑 Signing Info
- **KeyStore:** release-key.jks
- **Alias:** bam_key
- **Algorithm:** RSA + SHA256

---

## 📝 Co zostało zaimplementowane

### Z backlog.md:
- ✅ **T-1.2**: CryptoManager (AES-256-GCM, AndroidKeystore)
- ✅ **2a**: Eksport i Import Danych (PBKDF2)
- ✅ **2b**: Czyszczenie Danych (deleteKey, clearAllData)
- ✅ **2c**: Minifikacja Kodu (ProGuard)

### Struktura kodu:
```
pl.edu.pk.securenotepad/
├── data/
│   ├── crypto/
│   │   ├── CryptoManager.java      (AndroidKeyStore encryption)
│   │   └── PasswordCrypto.java     (PBKDF2 password-based encryption)
│   ├── model/
│   │   └── NoteData.java
│   └── repository/
│       ├── FileHelper.java
│       └── NoteRepository.java     (export/import/clear methods)
└── ui/
    └── main/
        ├── MainActivity.java
        └── MainViewModel.java
```

---

## 🐛 Znane ograniczenia
- Brak interfejsu UI dla eksport/import (tylko API w repository)
- Brak biometrycznej autoryzacji (planowane w v1.2)
- Jedna notatka na raz (brak list)

---

## 🚀 Roadmap (v1.2)
- Biometric Prompt (odcisk palca/Face ID)
- Secure Flag (blokada screenshotów)
- UI dla eksport/import
- Lista notatek

---

## 📧 Support
W razie problemów sprawdź:
- Logi w `adb logcat`
- Build reports w `app/build/reports/`
- Test reports w `app/build/reports/androidTests/`

---

**Built with:** Java 21, Gradle 8.13, Android SDK 34  
**Tested on:** Android Emulator (API 30)  
**Git Tag:** `v1.1`

