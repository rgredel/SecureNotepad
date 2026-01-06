# Agile Backlog (AI Agent / Copilot)

Ten dokument zawiera listę zadań (Ticketów) do wykonania przez agenta AI.

> **Statusy:** [TODO], [IN_PROGRESS], [DONE], [CLOSED]
>
> ⚠️ **ZASADA:** Agent może oznaczyć zadanie jako [DONE]. Dopiero gdy UŻYTKOWNIK zmieni status na **[CLOSED]**, Agent może pobrać kolejne zadanie.

**Definition of Done (DoD):**
1. Kod skompilowany i zgodny z `kontekst_techniczny.md`
2. Testy jednostkowe utworzone i przechodzące
3. Dokumentacja zaktualizowana

---

## 🏁 Sprint 1: Fundamenty Danych (Backend)
*Cel: Warstwa szyfrowania i zapisu plików.*

### [CLOSED] T-1.1: Struktura Projektu
Utworzenie struktury pakietów zgodnie z `kontekst_techniczny.md`.

### [CLOSED] T-1.2: Implementacja CryptoManager + Eksport/Import + ProGuard
- CryptoManager: AES-256-GCM z Android KeyStore
- PasswordCrypto: PBKDF2 dla eksportu/importu
- Metoda deleteKey() dla czyszczenia danych
- ProGuard dla minifikacji kodu

### [CLOSED] T-1.3: Model i FileHelper
- NoteData: POJO z polami id, title, content, timestamps
- FileHelper: operacje na plikach (save, read, delete)

### [CLOSED] T-1.4: Implementacja NoteRepository
Fasada łącząca CryptoManager i FileHelper dla operacji CRUD na notatkach.

---

## 🏗️ Sprint 2: Logika Biznesowa
*Cel: ViewModel zarządza stanem.*

### [CLOSED] T-2.1: Definicja Stanów (NoteState)
Immutable state object z polami: isLoading, noteContent, error.

### [CLOSED] T-2.2: Implementacja MainViewModel
ViewModel z LiveData, ExecutorService dla operacji w tle.

---

## 🎨 Sprint 3: Interfejs Użytkownika (UI)
*Cel: Aplikacja działa i pozwala zapisać notatkę.*

### [CLOSED] T-3.1: Layout activity_main.xml
EditText, przyciski Zapisz/Wyczyść, ProgressBar.

### [CLOSED] T-3.2: Implementacja MainActivity
ViewBinding, obserwacja LiveData, obsługa kliknięć.

---

## 🛡️ Sprint 4: Security Boost (Biometria & Flags)

### [CLOSED] T-4.1: Secure Flag
FLAG_SECURE w MainActivity blokuje screenshoty.

### [CLOSED] T-4.2: Biometric Helper
BiometricHelper z BiometricPrompt dla uwierzytelniania.

### [CLOSED] T-4.3: UI dla Eksportu/Importu/Czyszczenia Danych
Menu z opcjami, PasswordDialog, file picker, confirmation dialogs.

---

## 🕵️ Sprint 5: Hardening (Ochrona przed Inżynierią Wsteczną)

### [CLOSED] T-5.1: Root & Frida Detection
- RootDetection: wykrywanie su binary, root apps, build tags
- Wykrywanie frida-server
- AlertDialog z ostrzeżeniem

### [CLOSED] T-5.2: NDK Module - Native Encryption Layer
- native-crypto.cpp: XOR encryption w C++
- NativeCrypto.java: JNI wrapper
- Kompilacja do .so dla różnych architektur

### [CLOSED] T-5.3: Integracja i Testy Hardening
Testy root detection, frida detection, native encryption.

---

## 📝 Sprint 6: Multi-Note Support (Lista Notatek)

### [CLOSED] T-6.1: Analiza Architektury i UX Design
Decyzje: SQLite dla metadanych, multi-activity, migracja danych.

### [CLOSED] T-6.2: Rozszerzenie Modelu NoteData
Pola: id (UUID), title, createdAt, updatedAt, content.

### [CLOSED] T-6.3: Implementacja NoteDatabase (SQLite)
SQLite helper dla metadanych notatek.

### [CLOSED] T-6.4: Refaktoryzacja NoteRepository
Obsługa wielu notatek: getAllNotes(), getNote(id), saveNote(), deleteNote().

### [CLOSED] T-6.5: NoteListActivity + Adapter
RecyclerView z listą notatek, FAB do tworzenia.

### [CLOSED] T-6.6: Aktualizacja MainActivity
Obsługa noteId z Intent, edycja konkretnej notatki.

---

## 🔐 Sprint 7: Inter-App Data Sharing (Content Provider)

### [CLOSED] T-7.1: Secure Content Provider
- NotesContentProvider z metodami call()
- URI: content://pl.edu.pk.securenotepad.provider/notes
- Custom permission: READ_NOTES (dangerous)

### [CLOSED] T-7.2: Biometric Auth Manager dla Content Provider
- ExternalAuthActivity dla autoryzacji z zewnętrznych aplikacji
- Workaround dla BAL (Background Activity Launch)
- Broadcast AUTH_RESULT

### [CLOSED] T-7.3: Auto-save w MainActivity
Auto-zapis po 3 sekundach od ostatniej zmiany.

### [CLOSED] T-7.4: Client Example App (Demo)
- Moduł demo-client z osobnym pakietem
- DemoClientActivity demonstrująca użycie Content Provider
- Spinner do wyboru notatki, pobieranie treści

### [CLOSED] T-7.5: Dokumentacja & Testy
- README.md dla demo-client z dokumentacją API
- Aktualizacja kontekst_techniczny.md
- NotesContentProviderTest (11 testów)
- SecurityAuditTest (12 testów)
- Aktualizacja scenariusze_testowe.md

---

## 📊 Podsumowanie Projektu

### Spełnione wymagania:

**Ocena 3.0:**
- ✅ Szyfrowanie AES-256-GCM z Android KeyStore
- ✅ Eksport/Import z hasłem (PBKDF2)
- ✅ Czyszczenie danych (deleteKey, clearAllData)
- ✅ ProGuard minifikacja

**Ocena 3.5:**
- ✅ Biometria przy odczycie/zapisie (BiometricPrompt)

**Ocena 4.0:**
- ✅ FLAG_SECURE (blokada screenshotów)

**Ocena 4.5:**
- ✅ Root Detection (su binary, root apps, build tags)
- ✅ Frida Detection (procesy, biblioteki)
- ✅ NDK native encryption (C++ XOR layer)

**Ocena 5.0:**
- ✅ Content Provider z biometryczną autoryzacją
- ✅ Demo client app
- ✅ Multi-note support

### Statystyki testów:
- CryptoManager: 7 testów
- PasswordCrypto: 8 testów
- FileHelper: 14 testów
- NoteRepository: 29 testów
- BiometricHelper: 6 testów
- MainActivitySecurity: 2 testy
- MainActivityExportImport: 5 testów
- NotesContentProvider: 11 testów
- SecurityAudit: 12 testów
- **RAZEM: ~96 testów**

