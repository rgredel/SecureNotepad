# 🔐 SecureNotepad

**Bezpieczny Notatnik** - aplikacja Android do przechowywania zaszyfrowanych notatek z zaawansowanymi funkcjami bezpieczeństwa.

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com)
[![API](https://img.shields.io/badge/API-30%2B-brightgreen.svg)](https://android-arsenal.com/api?level=30)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

## 📋 Spis treści

- [Opis](#-opis)
- [Funkcjonalności](#-funkcjonalności)
- [Bezpieczeństwo](#-bezpieczeństwo)
- [Wymagania](#-wymagania)
- [Instalacja](#-instalacja)
- [Użytkowanie](#-użytkowanie)
- [Architektura](#-architektura)
- [Content Provider API](#-content-provider-api)
- [Budowanie projektu](#-budowanie-projektu)
- [Testowanie](#-testowanie)
- [Dokumentacja](#-dokumentacja)
- [Licencja](#-licencja)

## 📝 Opis

SecureNotepad to aplikacja Android zaprojektowana z myślą o maksymalnym bezpieczeństwie przechowywanych danych. Każda notatka jest szyfrowana algorytmem AES-256-GCM z kluczem przechowywanym w Android KeyStore, co zapewnia ochronę nawet w przypadku kompromitacji urządzenia.

### Główne cechy:
- 🔒 **Szyfrowanie end-to-end** - AES-256-GCM + Android KeyStore
- 👆 **Autoryzacja biometryczna** - odcisk palca / rozpoznawanie twarzy
- 📤 **Bezpieczny eksport/import** - szyfrowanie hasłem (PBKDF2)
- 🛡️ **Ochrona przed reverse engineering** - NDK, root detection
- 📱 **Content Provider** - bezpieczne udostępnianie danych innym aplikacjom

## ✨ Funkcjonalności

### Podstawowe
- ✅ Tworzenie, edycja i usuwanie notatek
- ✅ Automatyczne szyfrowanie AES-256-GCM
- ✅ Autoryzacja biometryczna przy każdym dostępie
- ✅ Blokada zrzutów ekranu (FLAG_SECURE)
- ✅ Auto-zapis notatek

### Zaawansowane
- ✅ Eksport notatek do zaszyfrowanego pliku (.enc)
- ✅ Import notatek z pliku (wymagane hasło)
- ✅ Permanentne usuwanie danych i kluczy
- ✅ Wykrywanie zroot'owanych urządzeń
- ✅ Wykrywanie Frida (narzędzie do reverse engineering)
- ✅ Dodatkowa warstwa szyfrowania w C++ (NDK)

### Inter-App Communication
- ✅ Content Provider z biometryczną autoryzacją
- ✅ Bezpieczne udostępnianie notatek zewnętrznym aplikacjom
- ✅ Demo aplikacja pokazująca integrację

## 🔒 Bezpieczeństwo

### Szyfrowanie
| Warstwa | Algorytm | Opis |
|---------|----------|------|
| Główna | AES-256-GCM | Szyfrowanie notatek w storage |
| Eksport | PBKDF2 + AES-256-GCM | Szyfrowanie hasłem dla przenoszenia |
| Native | XOR (C++) | Dodatkowa warstwa utrudniająca RE |

### Przechowywanie kluczy
- Klucze przechowywane w **Android KeyStore**
- Dostęp do kluczy wymaga **autoryzacji biometrycznej**
- Klucze są **hardware-backed** na wspieranych urządzeniach

### Ochrona przed atakami
| Zagrożenie | Ochrona |
|------------|---------|
| Screenshot/Screen recording | FLAG_SECURE |
| Root access | Root Detection + ostrzeżenie |
| Frida/Dynamic instrumentation | Frida Detection |
| Reverse engineering | ProGuard + NDK obfuscation |
| Shoulder surfing | Ukrywanie w Recent Apps |

## 📱 Wymagania

- **Android**: 11.0 (API 30) lub nowszy
- **Biometria**: Czytnik linii papilarnych lub rozpoznawanie twarzy
- **Pamięć**: ~20 MB wolnej przestrzeni

## 📥 Instalacja

### Z pliku APK
1. Pobierz `app-release.apk` z [Releases](releases/)
2. Zezwól na instalację z nieznanych źródeł
3. Zainstaluj aplikację

### Z kodu źródłowego
```bash
git clone https://github.com/user/securenotepad.git
cd securenotepad
./gradlew assembleRelease
adb install app/build/outputs/apk/release/app-release.apk
```

## 📖 Użytkowanie

### Pierwsza konfiguracja
1. Uruchom aplikację
2. Skonfiguruj biometrię w ustawieniach systemu (jeśli nie masz)
3. Autoryzuj się biometrycznie

### Tworzenie notatki
1. Kliknij przycisk **"+"** na liście notatek
2. Wpisz tytuł i treść
3. Kliknij **"Zapisz"** lub użyj auto-zapisu

### Eksport notatki
1. Otwórz notatkę do edycji
2. Kliknij przycisk **"Eksport"**
3. Podaj hasło do zabezpieczenia pliku
4. Wybierz lokalizację zapisu

### Import notatki
1. Na liście notatek otwórz menu (⋮)
2. Wybierz **"Import"**
3. Wybierz plik `.enc`
4. Podaj hasło użyte przy eksporcie

### Usuwanie wszystkich danych
1. Na liście notatek otwórz menu (⋮)
2. Wybierz **"Wyczyść wszystko"**
3. Potwierdź operację
4. Wszystkie notatki i klucze zostaną usunięte

## 🏗️ Architektura

```
┌─────────────────────────────────────────────────────┐
│                    UI Layer                         │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐  │
│  │NoteListActivity│  │MainActivity│  │ExternalAuth │  │
│  └──────┬──────┘  └──────┬──────┘  └──────┬──────┘  │
│         │                │                │         │
│  ┌──────▼──────┐  ┌──────▼──────┐         │         │
│  │NoteListVM   │  │MainViewModel│         │         │
│  └──────┬──────┘  └──────┬──────┘         │         │
└─────────┼────────────────┼────────────────┼─────────┘
          │                │                │
┌─────────▼────────────────▼────────────────▼─────────┐
│                   Data Layer                        │
│  ┌─────────────────────────────────────────────┐    │
│  │              NoteRepository                  │    │
│  │  ┌─────────────┐  ┌─────────────────────┐   │    │
│  │  │NoteDatabase │  │    CryptoManager    │   │    │
│  │  │  (SQLite)   │  │ (AES + KeyStore)    │   │    │
│  │  └─────────────┘  └─────────────────────┘   │    │
│  └─────────────────────────────────────────────┘    │
│                                                      │
│  ┌──────────────┐  ┌──────────────┐                 │
│  │PasswordCrypto│  │ NativeCrypto │                 │
│  │   (PBKDF2)   │  │   (C++ JNI)  │                 │
│  └──────────────┘  └──────────────┘                 │
└─────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────┐
│                  Provider Layer                     │
│  ┌─────────────────────────────────────────────┐    │
│  │          NotesContentProvider               │    │
│  │  - authenticate() → requestId + authIntent  │    │
│  │  - getNotes(requestId) → list of notes      │    │
│  │  - getNoteById(requestId, noteId) → content │    │
│  └─────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────┘
```

### Struktura pakietów
```
pl.edu.pk.securenotepad
├── data
│   ├── crypto/         # CryptoManager, PasswordCrypto, NativeCrypto
│   ├── model/          # NoteData
│   └── repository/     # NoteRepository, NoteDatabase, FileHelper
├── provider/           # NotesContentProvider
├── security/           # RootDetection, SecurityChecker
└── ui
    ├── auth/           # ExternalAuthActivity
    ├── main/           # MainActivity, MainViewModel
    ├── notelist/       # NoteListActivity, NotesAdapter
    └── util/           # BiometricHelper
```

## 🔌 Content Provider API

SecureNotepad udostępnia Content Provider dla zewnętrznych aplikacji.

### URI
```
content://pl.edu.pk.securenotepad.provider/notes
```

### Permission
```xml
<uses-permission android:name="pl.edu.pk.securenotepad.READ_NOTES" />
```

### Metody

| Metoda | Opis |
|--------|------|
| `authenticate` | Inicjuje autoryzację biometryczną |
| `getNotes` | Zwraca listę notatek (po autoryzacji) |
| `getNoteById` | Zwraca pełną treść notatki |

### Przykład użycia
```java
// 1. Autoryzacja
Bundle auth = resolver.call(uri, "authenticate", null, null);
String requestId = auth.getString("requestId");
Intent authIntent = auth.getParcelable("authIntent");
startActivity(authIntent);

// 2. Po autoryzacji - pobierz listę
Bundle notes = resolver.call(uri, "getNotes", requestId, null);
String[] titles = notes.getStringArray("titles");

// 3. Pobierz treść konkretnej notatki
Bundle extras = new Bundle();
extras.putString("noteId", selectedId);
Bundle note = resolver.call(uri, "getNoteById", requestId, extras);
String content = note.getString("content");
```

Szczegółowa dokumentacja: [demo-client/README.md](demo-client/README.md)

## 🔨 Budowanie projektu

### Wymagania
- Java 21
- Android SDK 34
- Android NDK (dla native code)

### Kompilacja
```bash
# Debug build
./gradlew assembleDebug

# Release build (wymaga keystore)
./gradlew assembleRelease

# Instalacja na urządzeniu
./gradlew installDebug
```

### Konfiguracja podpisu
Utwórz plik `keystore.properties`:
```properties
storeFile=release-key.jks
storePassword=your_password
keyAlias=your_alias
keyPassword=your_key_password
```

## 🧪 Testowanie

### Uruchomienie testów
```bash
# Testy jednostkowe
./gradlew test

# Testy instrumentowane (wymaga urządzenia/emulatora)
./gradlew connectedAndroidTest
```

### Pokrycie testami
| Moduł | Testy |
|-------|-------|
| CryptoManager | 7 |
| PasswordCrypto | 8 |
| FileHelper | 14 |
| NoteRepository | 29 |
| BiometricHelper | 6 |
| NotesContentProvider | 11 |
| SecurityAudit | 12 |
| **RAZEM** | **~96** |

## 📚 Dokumentacja

Szczegółowa dokumentacja projektu znajduje się w katalogu `doc/`:

| Dokument | Opis |
|----------|------|
| [📊 Dokumentacja Biznesowa](doc/dokumentacja_biznesowa.md) | Opis produktu, persony użytkowników, lista funkcjonalności, przypadki użycia, porównanie z konkurencją |
| [🔧 Dokumentacja Techniczna](doc/dokumentacja_techniczna.md) | Architektura systemu, warstwa danych, kryptografia, Content Provider API, bezpieczeństwo, NDK |
| [📋 Backlog](doc/backlog.md) | Lista zadań i statusy sprintów |
| [🧪 Scenariusze Testowe](doc/scenariusze_testowe.md) | Przypadki testowe dla manualnej weryfikacji |
| [📝 Kontekst Techniczny](doc/kontekst_techniczny.md) | Standardy kodowania i architektura |

## 📄 Licencja

Ten projekt jest dostępny na licencji MIT. Zobacz plik [LICENSE](LICENSE) dla szczegółów.

## 👥 Autorzy

- **Radosław** - *Główny developer* - Politechnika Krakowska

## 🙏 Podziękowania

- Android Security Team za dokumentację best practices
- Biblioteka AndroidX Biometric
- OWASP Mobile Security Guidelines

---

<p align="center">
  <b>SecureNotepad</b> - Twoje notatki, Twoje bezpieczeństwo 🔐
</p>

