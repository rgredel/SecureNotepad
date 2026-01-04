# Plan Realizacji: Bezpieczny Notatnik (Secure Notepad)

Ten dokument opisuje plan implementacji bezpiecznej aplikacji notatnika na system Android, zgodnie z wymaganiami z pliku `Projekt.pdf`. Celem jest osiągnięcie pełnej funkcjonalności (ocena 5.0).

## Cel Projektu
Stworzenie aplikacji na Androida do bezpiecznego przechowywania notatek, wykorzystującej szyfrowanie, biometrię, ochronę przed podglądem ekranu oraz mechanizmy anty-reverse engineering (NDK).

---

## Wymagane Działania Użytkownika (User Review Required)
> [!IMPORTANT]
> **Inicjalizacja Projektu:** Ponieważ folder jest pusty, proszę o utworzenie nowego projektu w Android Studio w lokalizacji `c:\Users\rados\AndroidStudioProjects\projekt`.
> - **Typ:** Empty Views Activity (lub Empty Activity)
> - **Język:** Java
> - **Min SDK:** API 30 (Android 11)
> - **Build System:** Kotlin DSL

---

## Proponowane Zmiany (Proposed Changes)

Plan podzielony jest na etapy odpowiadające poziomom oceny.

### Etap 1: Wersja Podstawowa (Ocena 3.0)
Implementacja fundamentalnych funkcji zapisu i szyfrowania zgodnie z podejściem **Data First**.

#### 1.1. Warstwa Danych (Backend & Crypto)
- **CryptoManager:** Implementacja logiki kryptograficznej (bez zależności od UI).
    - Generowanie klucza AES (256-bit) w `AndroidKeyStore`.
    - Metody `encrypt(bytes): byte[]` oraz `decrypt(bytes): byte[]`.
    - Obsługa wyjątków kryptograficznych.
    - Implementacja PBE (Password Based Encryption) dla eksportu.
    - Metoda `deleteKey()` do czyszczenia danych.
- **FileHelper:** Klasa narzędziowa do operacji na plikach (odczyt/zapis bajtów w `filesDir`).
- **NoteRepository:** Klasa łącząca `CryptoManager` i `FileHelper`.
    - Metoda `saveNote(String text)`: Szyfruje tekst i zapisuje do pliku.
    - Metoda `loadNote()`: Wczytuje plik i odszyfrowuje tekst.
    - Metoda `clearData()`: Usuwa plik i klucz z Keystore.
    - **Weryfikacja (Unit Test):** Test sprawdzający, czy tekst zaszyfrowany i natychmiast odszyfrowany jest taki sam. Test zapisu do pliku tymczasowego.

#### 1.2. Warstwa Logiki (ViewModel)
- **MainViewModel:**
    - Zarządzanie stanem UI (StateFlow/LiveData), np. `NoteState` (Loading, Success, Error).
    - Obsługa logiki biznesowej wywołując `NoteRepository` na wątkach tła (Executor/Threads).
    - **Weryfikacja (Unit Test):** Test sprawdzający, czy wywołanie `saveNote` zmienia stan na `Loading` -> `Success`.

#### 1.3. Warstwa Prezentacji (UI)
- **Layout (XML):**
    - `activity_main.xml`: `EditText` dla notatki, `Button` Zapisz/Wyczyść.
    - Użycie `ProgressBar` do wizualizacji operacji w tle.
- **MainActivity:**
    - Inicjalizacja `MainViewModel`.
    - Obserwowanie stanu (`NoteState`) i aktualizacja widoku (pokaż tekst, pokaż błąd, zablokuj przyciski).
    - Podpięcie zdarzeń przycisków pod metody ViewModelu.
    - **Weryfikacja (Manualna):** Uruchomienie aplikacji, wpisanie tekstu, kliknięcie Zapisz, restart aplikacji -> tekst powinien się wczytać.

#### Eksport i Import
- **Eksport:** Dociągnięcie biblioteki lub implementacja szyfrowania opartego na haśle (PBKDF2 + AES) do wygenerowania pliku `.enc`, który można przenieść.
- **Import:** Odczyt pliku zewnętrznego, odszyfrowanie hasłem użytkownika i ponowne zaszyfrowanie kluczem z Keystore.

#### Konfiguracja Builda
- Włączenie `minifyEnabled true` w `build.gradle` (ProGuard/R8).

### Etap 2: Biometria (Ocena 3.5)
Zwiększenie bezpieczeństwa dostępu.

#### 2.1. Warstwa Danych
- Aktualizacja `CryptoManager`: Konfiguracja klucza z `setUserAuthenticationRequired(true)`.

#### 2.2. Warstwa Logiki i UI
- **BiometricHelper:** Wrapper na `BiometricPrompt`.
- **Aktualizacja ViewModel:** Obsługa scenariusza "Wymagana Biometria" przed operacją zapisu/odczytu.
- **MainActivity:** Wyświetlenie promptu biometrycznego i przekazanie `CryptoObject` do warstwy danych po sukcesie.

### Etap 3: Prywatność Ekranu (Ocena 4.0)
Ochrona przed wyciekiem wizualnym.

- Dodanie flagi `WindowManager.LayoutParams.FLAG_SECURE` w `MainActivity`.
- Zapobiegnie to robieniu zrzutów ekranu oraz podglądowi zawartości w widoku "Ostatnie aplikacje" (Recents).

### Etap 4: NDK i Root Detection (Ocena 4.5)
Ochrona przed inżynierią wsteczną (Defense in Depth).

- **Root Detection:** Sprawdzanie obecności plików binarnych `su`, ścieżek roota, lub paczek typu Frida.
- **NDK (Native Development Kit):**
    - Dodanie modułu C++ (`native-lib.cpp`).
    - **Obfuskacja:** Ręczne ukrywanie symboli (visibility hidden), użycie `RegisterNatives` zamiast standardowego nazewnictwa JNI (aby utrudnić analizę statyczną).
    - Implementacja prostej funkcji szyfrującej (np. XOR z kluczem zaszytym w kodzie) w warstwie natywnej.
    - Wywołanie funkcji natywnej jako dodatkowej warstwy zabezpieczenia.

### Etap 5: Content Provider (Ocena 5.0)
Udostępnianie danych.

- Implementacja `ContentProvider` (lub `FileProvider` z custom interface) do udostępniania zaszyfrowanej/odszyfrowanej notatki innym aplikacjom.
- Zabezpieczenie dostępu do Providera wymogiem autoryzacji biometrycznej.

---

## Plan Weryfikacji (Verification Plan)

### Testy Manualne
1. **Zapis/Odczyt:** Wpisanie tekstu, zamknięcie apki, otwarcie -> tekst powinien być czytelny (po biometrii).
2. **Keystore:** Sprawdzenie czy klucz istnieje w systemie (można logować).
3. **Eksport/Import:** Wyeksportowanie pliku, usunięcie danych, import pliku -> dane przywrócone.
4. **Backup:** Próba odczytu pliku danych bezpośrednio z dysku (powinien być nieczytelną kaszą bajtów).
5. **Screenshot:** Próba zrobienia zrzutu ekranu -> system powinien zablokować (czarny ekran lub komunikat).
6. **Root:** Uruchomienie na emulatorze z rootem lub z włączonym serwerem Frida -> komunikat o braku bezpieczeństwa.
