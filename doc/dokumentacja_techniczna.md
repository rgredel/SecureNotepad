# 🔧 SecureNotepad - Dokumentacja Techniczna

## Spis treści
1. [Architektura systemu](#1-architektura-systemu)
2. [Warstwa danych](#2-warstwa-danych)
3. [Warstwa kryptograficzna](#3-warstwa-kryptograficzna)
4. [Warstwa prezentacji](#4-warstwa-prezentacji)
5. [Content Provider](#5-content-provider)
6. [Bezpieczeństwo](#6-bezpieczeństwo)
7. [Native Code (NDK)](#7-native-code-ndk)
8. [Baza danych](#8-baza-danych)
9. [Konfiguracja projektu](#9-konfiguracja-projektu)
10. [API Reference](#10-api-reference)

---

## 1. Architektura systemu

### 1.1 Wzorzec architektoniczny

Aplikacja wykorzystuje wzorzec **MVVM (Model-View-ViewModel)** zgodny z Android Architecture Components.

```
┌─────────────────────────────────────────────────────────────┐
│                        UI LAYER                             │
│  ┌───────────────┐  ┌───────────────┐  ┌───────────────┐   │
│  │ NoteListActivity │  │  MainActivity │  │ExternalAuth  │   │
│  │    (View)     │  │    (View)     │  │   Activity   │   │
│  └───────┬───────┘  └───────┬───────┘  └───────┬───────┘   │
│          │                  │                  │            │
│  ┌───────▼───────┐  ┌───────▼───────┐         │            │
│  │NoteListViewModel│ │ MainViewModel │         │            │
│  │   (ViewModel)  │ │  (ViewModel) │         │            │
│  └───────┬───────┘  └───────┬───────┘         │            │
└──────────┼──────────────────┼─────────────────┼────────────┘
           │                  │                  │
┌──────────▼──────────────────▼──────────────────▼────────────┐
│                       DATA LAYER                            │
│  ┌─────────────────────────────────────────────────────┐   │
│  │                  NoteRepository                      │   │
│  │                (Single Source of Truth)              │   │
│  └──────────┬─────────────────────────┬────────────────┘   │
│             │                         │                     │
│  ┌──────────▼──────────┐   ┌──────────▼──────────┐        │
│  │    NoteDatabase     │   │    CryptoManager    │        │
│  │      (SQLite)       │   │  (AES + KeyStore)   │        │
│  └─────────────────────┘   └─────────────────────┘        │
│                                                             │
│  ┌─────────────────────┐   ┌─────────────────────┐        │
│  │   PasswordCrypto    │   │    NativeCrypto     │        │
│  │     (PBKDF2)        │   │    (C++ JNI)        │        │
│  └─────────────────────┘   └─────────────────────┘        │
└─────────────────────────────────────────────────────────────┘
```

### 1.2 Struktura pakietów

```
pl.edu.pk.securenotepad/
├── data/
│   ├── crypto/
│   │   ├── CryptoManager.java      # Główne szyfrowanie AES-256-GCM
│   │   ├── PasswordCrypto.java     # Szyfrowanie oparte na haśle (PBKDF2)
│   │   └── NativeCrypto.java       # JNI wrapper dla kodu C++
│   ├── model/
│   │   └── NoteData.java           # Model notatki
│   └── repository/
│       ├── NoteRepository.java     # Główne repozytorium
│       ├── NoteDatabase.java       # SQLite helper
│       └── FileHelper.java         # Operacje na plikach
├── provider/
│   └── NotesContentProvider.java   # Content Provider dla zewnętrznych aplikacji
├── security/
│   ├── RootDetection.java          # Wykrywanie root
│   ├── SecurityChecker.java        # Główny checker bezpieczeństwa
│   └── SecurityCheckResult.java    # Model wyniku sprawdzenia
└── ui/
    ├── auth/
    │   └── ExternalAuthActivity.java   # Autoryzacja dla zewnętrznych aplikacji
    ├── main/
    │   ├── MainActivity.java       # Edycja notatki
    │   ├── MainViewModel.java      # ViewModel dla edycji
    │   └── MainViewModelFactory.java
    ├── notelist/
    │   ├── NoteListActivity.java   # Lista notatek
    │   ├── NoteListViewModel.java  # ViewModel dla listy
    │   └── NotesAdapter.java       # RecyclerView adapter
    └── util/
        └── BiometricHelper.java    # Helper dla biometrii
```

### 1.3 Przepływ danych

```
User Input → ViewModel → Repository → CryptoManager → FileHelper → Storage
                                          ↓
                                    NativeCrypto (XOR)
                                          ↓
                                    AES-256-GCM (KeyStore)
```

---

## 2. Warstwa danych

### 2.1 NoteData (Model)

```java
public class NoteData {
    private String id;          // UUID
    private String title;       // Tytuł (auto z pierwszej linii)
    private String content;     // Treść notatki
    private long createdAt;     // Unix timestamp utworzenia
    private long updatedAt;     // Unix timestamp modyfikacji
}
```

**Walidacja:**
- `id`: generowany automatycznie (UUID.randomUUID())
- `title`: max 50 znaków, auto-trim z pierwszej linii content
- `content`: bez limitu, może być pusty
- `createdAt/updatedAt`: generowane automatycznie

### 2.2 NoteRepository

**Odpowiedzialności:**
- CRUD operacje na notatkach
- Koordynacja między SQLite (metadane) a plikami (treść zaszyfrowana)
- Eksport/Import z szyfrowaniem hasłem

**Główne metody:**
| Metoda | Opis |
|--------|------|
| `getAllNotes()` | Zwraca listę wszystkich notatek (bez treści) |
| `getNote(String id)` | Zwraca notatkę z odszyfrowaną treścią |
| `saveNote(NoteData note)` | Zapisuje/aktualizuje notatkę |
| `deleteNote(String id)` | Usuwa notatkę |
| `createNote()` | Tworzy nową pustą notatkę |
| `exportNote(char[] password, File file)` | Eksportuje z szyfrowaniem PBKDF2 |
| `importNoteAsNew(char[] password, File file)` | Importuje jako nową notatkę |
| `clearAllData()` | Usuwa wszystkie dane i klucze |

### 2.3 FileHelper

**Statyczne metody pomocnicze:**
```java
public static void saveToFile(Context ctx, String filename, byte[] data)
public static byte[] readFromFile(Context ctx, String filename)
public static boolean fileExists(Context ctx, String filename)
public static boolean deleteFile(Context ctx, String filename)
```

**Lokalizacja plików:**
- Internal storage: `/data/data/pl.edu.pk.securenotepad/files/`
- Notatki: `notes/{uuid}.enc`
- Cache: `cache/temp_*.enc`

---

## 3. Warstwa kryptograficzna

### 3.1 CryptoManager (AES-256-GCM)

**Konfiguracja klucza:**
```java
KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
    KEY_ALIAS,
    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
    .setKeySize(256)
    .setRandomizedEncryptionRequired(true)
    .setUserAuthenticationRequired(false)  // Auth na poziomie UI
    .build();
```

**Format zaszyfrowanych danych:**
```
┌──────────────┬────────────────────────┬──────────────┐
│   IV (12B)   │    Encrypted Data      │  GCM Tag    │
│              │                        │   (16B)      │
└──────────────┴────────────────────────┴──────────────┘
```

**Metody:**
| Metoda | Opis |
|--------|------|
| `getKey()` | Pobiera lub generuje klucz w KeyStore |
| `encrypt(InputStream, OutputStream)` | Szyfruje strumieniowo |
| `decrypt(InputStream, OutputStream)` | Odszyfrowuje strumieniowo |
| `deleteKey()` | Usuwa klucz z KeyStore |

### 3.2 PasswordCrypto (PBKDF2)

**Do eksportu/importu** - niezależne od urządzenia.

**Konfiguracja:**
- Algorytm derywacji: PBKDF2WithHmacSHA256
- Iteracje: 100,000 (OWASP recommendation)
- Salt: 32 bajty (random dla każdego szyfrowania)
- Klucz wynikowy: AES-256

**Format pliku eksportu:**
```
┌──────────────┬──────────────┬────────────────────────┬──────────────┐
│  Salt (32B)  │   IV (12B)   │    Encrypted Data      │  GCM Tag    │
│              │              │                        │   (16B)      │
└──────────────┴──────────────┴────────────────────────┴──────────────┘
```

**Statyczne metody:**
```java
public static void encrypt(char[] password, InputStream in, OutputStream out)
public static void decrypt(char[] password, InputStream in, OutputStream out)
```

### 3.3 NativeCrypto (NDK)

**Dodatkowa warstwa XOR w C++** - utrudnia reverse engineering.

**Lokalizacja:** `app/src/main/cpp/native-crypto.cpp`

**Funkcje JNI:**
```java
public native byte[] xorEncrypt(byte[] data, byte[] key);
public native byte[] xorDecrypt(byte[] data, byte[] key);
public native byte[] generateXorKey(String deviceId, long timestamp);
```

**Przepływ szyfrowania:**
```
Plaintext → XOR (native) → AES-256-GCM (Java) → Ciphertext
```

---

## 4. Warstwa prezentacji

### 4.1 NoteListActivity

**Ekran główny** - lista notatek.

**Komponenty:**
- RecyclerView z NotesAdapter
- FloatingActionButton (tworzenie)
- Menu (import, wyczyść)
- SwipeRefreshLayout (opcjonalnie)

**Cykl życia:**
```
onCreate() → checkSecurity() → checkBiometric() → loadNotes()
```

### 4.2 MainActivity

**Edycja notatki**.

**Komponenty:**
- TextInputLayout dla tytułu
- EditText dla treści (multiline)
- Przyciski: Zapisz, Eksport, Usuń
- Toggle: Auto-zapis

**Auto-zapis:**
- Handler z opóźnieniem 3 sekundy
- Resetowany przy każdej zmianie tekstu
- Zapisuje tylko jeśli treść się zmieniła

### 4.3 BiometricHelper

**Statyczna klasa pomocnicza:**
```java
public static boolean isBiometricAvailable(Context context)
public static int getBiometricStatus(Context context)
public static void showBiometricPrompt(
    FragmentActivity activity,
    String title,
    String subtitle,
    BiometricCallback callback)
```

**BiometricCallback interface:**
```java
public interface BiometricCallback {
    void onAuthenticationSucceeded();
    void onAuthenticationCancelled();
    void onAuthenticationError(int errorCode, String errorMessage);
}
```

---

## 5. Content Provider

### 5.1 Konfiguracja

**AndroidManifest.xml:**
```xml
<permission
    android:name="pl.edu.pk.securenotepad.READ_NOTES"
    android:label="Read encrypted notes"
    android:protectionLevel="dangerous" />

<provider
    android:name=".provider.NotesContentProvider"
    android:authorities="pl.edu.pk.securenotepad.provider"
    android:exported="true"
    android:permission="pl.edu.pk.securenotepad.READ_NOTES" />
```

### 5.2 API metody call()

| Metoda | Arg | Extras | Zwraca |
|--------|-----|--------|--------|
| `authenticate` | - | - | `{requestId, authIntent, success}` |
| `getNotes` | requestId | - | `{ids[], titles[], createdAts[], count, success}` |
| `getNoteById` | requestId | `{noteId}` | `{id, title, content, createdAt, updatedAt, success}` |
| `checkAuthStatus` | requestId | - | `{exists, authenticated}` |

### 5.3 Flow autoryzacji

```
┌─────────────┐      ┌─────────────────┐      ┌─────────────────┐
│ Client App  │      │ ContentProvider │      │ExternalAuthActivity│
└──────┬──────┘      └────────┬────────┘      └────────┬────────┘
       │                      │                        │
       │  call("authenticate")│                        │
       │─────────────────────>│                        │
       │                      │                        │
       │   {requestId,        │                        │
       │    authIntent}       │                        │
       │<─────────────────────│                        │
       │                      │                        │
       │  startActivity(authIntent)                    │
       │──────────────────────────────────────────────>│
       │                      │                        │
       │                      │    BiometricPrompt     │
       │                      │<───────────────────────│
       │                      │                        │
       │                      │    onSuccess(reqId)    │
       │                      │<───────────────────────│
       │                      │                        │
       │  broadcast AUTH_RESULT                        │
       │<──────────────────────────────────────────────│
       │                      │                        │
       │  call("getNotes", requestId)                  │
       │─────────────────────>│                        │
       │                      │                        │
       │   {ids[], titles[]}  │                        │
       │<─────────────────────│                        │
```

### 5.4 Bezpieczeństwo

- **Permission check** na każdym call()
- **requestId timeout**: 5 minut
- **Package verification**: callingPackage musi zgadzać się
- **One-time auth**: po timeout wymagana ponowna autoryzacja

---

## 6. Bezpieczeństwo

### 6.1 RootDetection

**Metody detekcji:**
1. `checkRootMethod1_SuBinary()` - szuka plików su w systemie
2. `checkRootMethod2_RootApps()` - szuka aplikacji do zarządzania root
3. `checkRootMethod3_SuCommand()` - próbuje wykonać "su"
4. `checkRootMethod4_BuildTags()` - sprawdza test-keys

**Wykrywane ścieżki su:**
```
/system/app/Superuser.apk
/sbin/su
/system/bin/su
/system/xbin/su
/data/local/xbin/su
/data/local/bin/su
/su/bin/su
```

**Wykrywane aplikacje:**
```
com.noshufou.android.su
eu.chainfire.supersu
com.topjohnwu.magisk
com.koushikdutta.superuser
```

### 6.2 Frida Detection

**checkFridaRunning():**
- Skanuje `/proc/` w poszukiwaniu procesów frida
- Sprawdza załadowane biblioteki w `/proc/self/maps`
- Szuka: `frida-server`, `frida-agent`, `frida-gadget.so`

### 6.3 SecurityChecker

**Centralna klasa sprawdzająca:**
```java
public static SecurityCheckResult performSecurityCheck(Context context) {
    List<String> threats = new ArrayList<>();
    
    if (RootDetection.isRooted(context)) {
        threats.add("Urządzenie jest zroot'owane");
    }
    if (RootDetection.checkFridaRunning()) {
        threats.add("Wykryto frida-server");
    }
    
    return new SecurityCheckResult(!threats.isEmpty(), threats);
}
```

### 6.4 FLAG_SECURE

**MainActivity.onCreate():**
```java
getWindow().setFlags(
    WindowManager.LayoutParams.FLAG_SECURE,
    WindowManager.LayoutParams.FLAG_SECURE
);
```

**Efekty:**
- Blokuje screenshoty
- Blokuje nagrywanie ekranu
- Ukrywa zawartość w Recent Apps

---

## 7. Native Code (NDK)

### 7.1 Konfiguracja CMake

**app/src/main/cpp/CMakeLists.txt:**
```cmake
cmake_minimum_required(VERSION 3.22.1)
project("securenotepad")

add_library(native-crypto SHARED native-crypto.cpp)
find_library(log-lib log)
target_link_libraries(native-crypto ${log-lib})
```

### 7.2 Funkcje C++

**XOR Encryption:**
```cpp
void xor_encrypt_decrypt(uint8_t* data, size_t length, 
                         const uint8_t* key, size_t key_length) {
    for (size_t i = 0; i < length; i++) {
        data[i] ^= key[i % key_length];
    }
}
```

**Key Generation:**
```cpp
// Generuje klucz XOR z device ID i timestamp
// Utrudnia statyczną analizę - klucz jest dynamiczny
```

### 7.3 Wspierane architektury

- `arm64-v8a` (64-bit ARM)
- `armeabi-v7a` (32-bit ARM)
- `x86` (Intel 32-bit)
- `x86_64` (Intel 64-bit)

---

## 8. Baza danych

### 8.1 SQLite Schema

```sql
CREATE TABLE notes (
    id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    updated_at INTEGER NOT NULL,
    encrypted_file_path TEXT
);

CREATE INDEX idx_notes_updated_at ON notes(updated_at DESC);
```

### 8.2 NoteDatabase

**Wersja:** 1

**Metody:**
```java
public long insertNote(NoteData note)
public int updateNote(NoteData note)
public int deleteNote(String id)
public NoteData getNoteById(String id)
public List<NoteData> getAllNotes()  // Sortowane po updated_at DESC
```

---

## 9. Konfiguracja projektu

### 9.1 build.gradle (app)

**Kluczowe ustawienia:**
```groovy
android {
    compileSdk 34
    
    defaultConfig {
        applicationId "pl.edu.pk.securenotepad"
        minSdk 30
        targetSdk 34
        
        externalNativeBuild {
            cmake {
                cppFlags "-std=c++17"
            }
        }
        ndk {
            abiFilters 'arm64-v8a', 'armeabi-v7a', 'x86', 'x86_64'
        }
    }
    
    buildTypes {
        release {
            minifyEnabled true
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'),
                          'proguard-rules.pro'
        }
    }
    
    buildFeatures {
        viewBinding true
    }
    
    externalNativeBuild {
        cmake {
            path "src/main/cpp/CMakeLists.txt"
        }
    }
}
```

### 9.2 ProGuard Rules

**proguard-rules.pro:**
```proguard
# Keep model classes
-keep class pl.edu.pk.securenotepad.data.model.** { *; }

# Keep ViewModels
-keep class * extends androidx.lifecycle.ViewModel { *; }

# Keep crypto classes
-keep class pl.edu.pk.securenotepad.data.crypto.** { *; }

# Keep JNI methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep source file names for debugging
-keepattributes SourceFile,LineNumberTable
```

### 9.3 Zależności

```groovy
dependencies {
    // AndroidX Core
    implementation 'androidx.core:core-ktx:1.12.0'
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'com.google.android.material:material:1.11.0'
    implementation 'androidx.constraintlayout:constraintlayout:2.1.4'
    
    // Lifecycle
    implementation 'androidx.lifecycle:lifecycle-viewmodel:2.7.0'
    implementation 'androidx.lifecycle:lifecycle-livedata:2.7.0'
    
    // Biometric
    implementation 'androidx.biometric:biometric:1.2.0-alpha05'
    
    // Testing
    testImplementation 'junit:junit:4.13.2'
    androidTestImplementation 'androidx.test.ext:junit:1.1.5'
    androidTestImplementation 'androidx.test:runner:1.5.2'
}
```

---

## 10. API Reference

### 10.1 NoteRepository

```java
// Pobieranie notatek
List<NoteData> getAllNotes()
NoteData getNote(String id)

// Operacje CRUD
NoteData createNote()
void saveNote(NoteData note)
void deleteNote(String id)
boolean noteExists(String id)

// Eksport/Import
void exportNote(String noteId, char[] password, File outputFile)
NoteData importNoteAsNew(char[] password, File inputFile)

// Administracja
void clearAllData()
```

### 10.2 CryptoManager

```java
// Klucze
SecretKey getKey()
void deleteKey()
boolean keyExists()

// Szyfrowanie
void encrypt(InputStream plaintext, OutputStream ciphertext)
void decrypt(InputStream ciphertext, OutputStream plaintext)
```

### 10.3 BiometricHelper

```java
// Status
static boolean isBiometricAvailable(Context context)
static int getBiometricStatus(Context context)
static String getBiometricStatusMessage(int status)

// Prompt
static void showBiometricPrompt(
    FragmentActivity activity,
    String title,
    String subtitle,
    BiometricCallback callback)
```

### 10.4 SecurityChecker

```java
// Sprawdzanie
static SecurityCheckResult performSecurityCheck(Context context)

// Wynik
class SecurityCheckResult {
    boolean isUnsafe()
    List<String> getThreats()
}
```

---

*Dokumentacja techniczna v1.0 | Styczeń 2026*

