# Kontekst Techniczny i Architektura

Ten dokument definiuje standardy techniczne, architekturę i strukturę kodu dla projektu "Bezpieczny Notatnik". Służy jako wytyczne dla programistów oraz kontekst dla AI (Copilot).

## 1. Architektura
Projekt będzie realizowany w oparciu o wzorzec **MVVM (Model-View-ViewModel)** zgodnie z zaleceniami Google (Guide to App Architecture).

### Warstwy:
1.  **UI Layer (Prezentacja):**
    *   Odpowiada za wyświetlanie danych i obsługę interakcji użytkownika.
    *   `Activity` / `Fragment`: Zajmują się tylko renderowaniem widoku.
    *   `ViewModel`: Przechowuje stan UI, obsługuje logikę prezentacji i komunikuje się z warstwą danych. Przeżywa zmiany konfiguracji (obrót ekranu).
2.  **Data Layer (Dane):**
    *   Odpowiada za logikę biznesową aplikacji, szyfrowanie i trwałość danych.
    *   `Repository`: Jedno źródło prawdy. Pośredniczy między ViewModel a źródłami danych (plikami, Keystore).
3.  **Provider Layer (Inter-App Communication):**
    *   `NotesContentProvider`: Udostępnia notatki zewnętrznym aplikacjom przez standardowe Android API.
    *   Wymaga autoryzacji biometrycznej przy każdym dostępie.

## 2. Struktura Katalogów (Package Structure)
Zastosujemy podział funkcjonalny (by feature) lub warstwowy. Dla tej skali projektu zalecany jest jasny podział na pakiety:

```text
pl.edu.pk.securenotepad
├── data
│   ├── crypto          // Logika kryptograficzna
│   │   ├── CryptoManager.java      // AES-256-GCM z Android KeyStore
│   │   ├── NativeCrypto.java       // JNI wrapper dla NDK (XOR)
│   │   └── PasswordCrypto.java     // PBKDF2 dla eksportu/importu
│   ├── model           // Modele danych nie-UI
│   │   └── NoteData.java           // UUID, title, content, timestamps
│   └── repository      // Fasada dostępu do danych
│       ├── NoteRepository.java     // CRUD notatek + szyfrowanie
│       ├── NoteDatabase.java       // SQLite dla metadanych
│       └── FileHelper.java         // Operacje na plikach
├── provider            // Content Provider
│   └── NotesContentProvider.java   // Inter-app data sharing
├── security            // Bezpieczeństwo
│   ├── RootDetection.java          // Wykrywanie root/frida
│   ├── SecurityChecker.java        // Security audit
│   └── SecurityCheckResult.java    // Model wyniku
├── ui
│   ├── auth            // Autoryzacja zewnętrzna
│   │   └── ExternalAuthActivity.java
│   ├── main            // Edycja notatki
│   │   ├── MainActivity.java
│   │   ├── MainViewModel.java
│   │   └── MainViewModelFactory.java
│   ├── notelist        // Lista notatek
│   │   ├── NoteListActivity.java
│   │   ├── NoteListViewModel.java
│   │   └── NotesAdapter.java
│   └── util            // Klasy pomocnicze UI
│       └── BiometricHelper.java
└── App.java            // Klasa Application (jeśli potrzebna)
```

## 3. Multi-Note Architecture

### Storage Model
```
/data/data/pl.edu.pk.securenotepad/
├── databases/
│   └── notes.db                    // SQLite (metadane)
├── files/
│   └── notes/
│       ├── {uuid-1}.enc           // Zaszyfrowana notatka 1
│       ├── {uuid-2}.enc           // Zaszyfrowana notatka 2
│       └── ...
└── cache/
    └── temp_*.enc                  // Tymczasowe pliki eksportu/importu
```

### SQLite Schema (notes.db)
```sql
CREATE TABLE notes (
    id TEXT PRIMARY KEY,            -- UUID
    title TEXT NOT NULL,            -- Tytuł (auto z pierwszej linii)
    created_at INTEGER NOT NULL,    -- Unix timestamp
    updated_at INTEGER NOT NULL,    -- Unix timestamp
    encrypted_file_path TEXT        -- Relatywna ścieżka do .enc
);
```

### Encryption Flow
```
Plaintext → XOR (NDK/C++) → AES-256-GCM (KeyStore) → .enc file
```

## 4. Content Provider API

### Authority & URI
```
content://pl.edu.pk.securenotepad.provider/notes
```

### Permission
```xml
<permission
    android:name="pl.edu.pk.securenotepad.READ_NOTES"
    android:protectionLevel="dangerous" />
```

### Metody call()

| Metoda | Arg | Extras | Zwraca |
|--------|-----|--------|--------|
| `authenticate` | - | - | `{requestId, authIntent}` |
| `getNotes` | requestId | - | `{ids[], titles[], createdAts[]}` |
| `getNoteById` | requestId | `{noteId}` | `{id, title, content, createdAt, updatedAt}` |
| `checkAuthStatus` | requestId | - | `{exists, authenticated}` |

### Flow autoryzacji
1. Klient → `call("authenticate")` → Provider zwraca `authIntent`
2. Klient → `startActivity(authIntent)` → ExternalAuthActivity
3. ExternalAuthActivity → BiometricPrompt → broadcast AUTH_RESULT
4. Klient → `call("getNotes", requestId)` → lista notatek
5. Klient → `call("getNoteById", requestId, {noteId})` → pełna treść

### Bezpieczeństwo
- **Permission check** na każdym call()
- **Biometria** wymagana przy każdym dostępie
- **Timeout 5 minut** dla requestId
- **Weryfikacja pakietu** - callingPackage musi zgadzać się z requestem
