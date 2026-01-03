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

## 2. Struktura Katalogów (Package Structure)
Zastosujemy podział funkcjonalny (by feature) lub warstwowy. Dla tej skali projektu zalecany jest jasny podział na pakiety:

```text
com.example.securenotepad
├── data
│   ├── crypto          // Logika kryptograficzna
│   │   └── CryptoManager.java
│   ├── model           // Modele danych nie-UI
│   │   └── NoteData.java
│   └── repository      // Fasada dostępu do danych
│       └── NoteRepository.java
├── ui
│   ├── main            // Główny ekran
│   │   ├── MainActivity.java
│   │   ├── MainViewModel.java
│   │   ├── MainViewModelFactory.java
│   └── util            // Klasy pomocnicze UI
│       └── UiExtensions.java
├── util                // Ogólne narzędzia
│   └── Constants.java
└── App.java            // Klasa Application (jeśli potrzebna)
```

## 3. Nomenklatura (Naming Conventions)

### Klasy i Obiekty (PascalCase)
*   Noun lub NounPhrase.
*   Przykład: `CryptoManager`, `NoteRepository`, `MainActivity`.
*   Interfejsy mogą (ale nie muszą) zaczynać się od `I`, preferowane nazwy opisowe: `NoteStorage` zamiast `INoteStorage` (chyba że mamy wiele implementacji).

### Funkcje i Zmienne (camelCase)
*   Funkcje: Verb lub VerbPhrase. Przykład: `saveNote()`, `encryptData()`, `onDeleteClicked()`.
*   Zmienne: Noun. Przykład: `encryptedData`, `userPassword`.

### Stałe (SCREAMING_SNAKE_CASE)
*   Tylko dla `const val` w `companion object` lub na poziomie pliku.
*   Przykład: `SHARED_PREFS_NAME`, `KEY_ALIAS`.

### Pliki Layoutu (snake_case)
*   `activity_main.xml`, `dialog_password_prompt.xml`.
*   ID w XML: `snake_case` (np. `btn_save`, `et_note_content`) LUB `camelCase` (np. `btnSave`, `etNoteContent`) - **Decyzja:** Stosujemy **snake_case** dla ID w XML.

## 4. Zasady "Samo-opisującego się Kodu" (Clean Code)

Zamiast JavaDoc, stosujemy kod, który czyta się jak prozę:
1.  **Nazwy znaczą:**
    *   `saveNoteToEncryptedFile(note)` zamiast `save(n)` (bez komentarza "Saves note").
    *   `daysSinceLastLogin` zamiast `d`.
2.  **Małe funkcje:** Funkcja powinna robić jedną rzecz. Jeśli funkcja ma 50 linii i klamry zagnieżdżone 3 razy, należy ją rozbić (Extract Method).
3.  **Brak "Magic Numbers":** Używaj nazwanych stałych (`MAX_LOGIN_ATTEMPTS`) zamiast liczb (`3`) w kodzie.
4.  **Unikaj komentarzy "Co":** Komentarz jest porażką kodu. Piszemy komentarz tylko "Dlaczego" (wyjaśnienie nietypowej decyzji biznesowej lub obejścia błędu frameworka).

## 5. Stack Technologiczny i Biblioteki

*   **Język:** Java 8+ (dla Streams API i Lambda).
*   **Asynchroniczność:** `java.util.concurrent` (ExecutorService, ThreadPools) lub `Guava ListenableFuture`.
*   **UI:** XML Layouts, `ViewBinding`.
*   **Serialization:** `org.json` (wbudowane w Androida) lub `Gson` (Google).
*   **Crypto:** `javax.crypto` (Cipher, SecretKey), `java.security` (KeyStore).
*   **Biometria:** `androidx.biometric:biometric`.

## 5. Dobre Praktyki (Best Practices)

1.  **Bezpieczeństwo przede wszystkim (Security First):**
    *   Żadne wrażliwe dane (tekst notatki) nie mogą być przechowywane w zmiennych statycznych.
    *   Hasła/PINy użytkownika czyszczone z pamięci (`Array.fill(0)`) natychmiast po użyciu (jeśli dotyczy).
    *   `Context` w CryptoManagerze powinien być `ApplicationContext` by uniknąć wycieków pamięci.

2.  **Obsługa Błędów:**
    *   Operacje kryptograficzne (np. błędne hasło, uszkodzony plik) muszą być łapane w `try-catch` i raportowane użytkownikowi w czytelny sposób, a nie crashować aplikacji.

3.  **Encapsulation:**
    *   UI nigdy nie dotyka bezpośrednio `Cipher` ani `SecretKey`. UI prosi `ViewModel` o tekst, `ViewModel` prosi `Repository`.
    *   `Repository` zwraca wyniki jako np. `Result<String>` (Success/Error).

4.  **NDK (Native Code):**
    *   Kod C++ w `cpp/native-lib.cpp`.
    *   Funkcje JNI wywoływane przez wrapper w Javie (np. w `CryptoManager` lub osobnej klasie `NativeLib`).
