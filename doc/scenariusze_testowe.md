# Scenariusze Testowe (Manualne)

Dokument zawiera listę przypadków testowych do manualnej weryfikacji aplikacji "Bezpieczny Notatnik" na fizycznym urządzeniu lub emulatorze. Scenariusze podzielono według wymagań na poszczególne oceny.

> **Wstęp:** Przed rozpoczęciem testów upewnij się, że aplikacja jest zainstalowana na urządzeniu. Dla testów 3.5+ wymagane jest skonfigurowanie blokady ekranu i biometrii (PIN/Odcisk palca) w ustawieniach systemu Android.

---

## 🟢 Ocena 3.0 (Wymagania Podstawowe)
*Cel: Weryfikacja szyfrowania, trwałości danych i podstawowego UI.*

### TC-3.0-1: Zapis i Odczyt Notatki (Happy Path)
1. Uruchom aplikację.
2. Wpisz tekst: `Testowa notatka 123`.
3. Kliknij przycisk **"Zapisz"**.
4. Zamknij aplikację (zabij proces w "Ostatnich aplikacjach").
5. Uruchom aplikację ponownie.
6. **Oczekiwany rezultat:** W polu tekstowym widnieje napis `Testowa notatka 123`.

### TC-3.0-2: Czyszczenie Danych
1. Upewnij się, że w aplikacji jest zapisana notatka.
2. Kliknij przycisk **"Wyczyść"**.
3. Zamknij i uruchom aplikację ponownie.
4. **Oczekiwany rezultat:** Pole tekstowe jest puste.

### TC-3.0-3: Polskie Znaki i Emoji
1. Wpisz tekst: `Gęślą jaźń 🔒😊`.
2. Kliknij **"Zapisz"** i zrestartuj aplikację.
3. **Oczekiwany rezultat:** Tekst wyświetla się poprawnie, bez "krzaczków".

### TC-3.0-4: Eksport Danych (Szyfrowany)
1. Wpisz tekst: `Tajne dane do eksportu`.
2. Wybierz opcję **"Eksportuj"** z menu.
3. W monicie o hasło wpisz: `1234`.
4. Zatwierdź.
5. **Oczekiwany rezultat:** Pojawia się systemowe okno wyboru lokalizacji zapisu (lub automatyczny zapis) i komunikat "Wyeksportowano pomyślnie". Utworzony plik (np. `backup.enc`) znajduje się w pamięci telefonu.

### TC-3.0-5: Import Danych (Poprawne Hasło)
1. Wyczyść dane aplikacji (lub użyj TC-3.0-2).
2. Wybierz opcję **"Importuj"**.
3. Wskaż plik utworzony w kroku TC-3.0-4.
4. Wpisz poprawne hasło: `1234`.
5. **Oczekiwany rezultat:** Aplikacja wczytuje i wyświetla tekst: `Tajne dane do eksportu`.

### TC-3.0-6: Import Danych (Błędne Hasło)
1. Wybierz opcję **"Importuj"** i wskaż plik.
2. Wpisz błędne hasło: `5555`.
3. **Oczekiwany rezultat:** Komunikat o błędzie (np. "Niepoprawne hasło") i brak wczytania danych.

### TC-3.0-7: Weryfikacja ProGuard (Release Build)
1. Zainstaluj wersję `release` aplikacji (podpisaną).
2. Uruchom aplikację i wykonaj podstawowe operacje.
3. Sprawdź rozmiar pliku APK (powinien być mniejszy niż `debug`).
4. (Opcjonalnie) Sprawdź logi (`logcat`) pod kątem zaciemnionych nazw klas (np. `a.b.c`).
5. **Oczekiwany rezultat:** Aplikacja działa stabilnie, nie crashuje się przy starcie (co zdarza się przy błędnej konfiguracji ProGuard).

---

## 🔵 Ocena 3.5 (Biometria)
*Cel: Weryfikacja zabezpieczenia dostępu do danych.*

### TC-3.5-1: Wymagane Uwierzytelnienie przy Starcie
1. Zamknij aplikację całkowicie.
2. Uruchom aplikację.
3. **Oczekiwany rezultat:**
    - Pojawia się systemowe okno "Potwierdź tożsamość" (BiometricPrompt).
    - Zawartość notatki jest **niewidoczna** pod oknem (lub pole puste).

### TC-3.5-2: Anulowanie Biometrii
1. Uruchom aplikację.
2. Gdy pojawi się prośba o odcisk palca, kliknij **"Anuluj"** lub naciśnij przycisk Wstecz na telefonie.
3. **Oczekiwany rezultat:** Aplikacja zamyka się (finish) LUB wyświetla komunikat o błędzie i nie pokazuje treści notatki.

### TC-3.5-3: Poprawne Odblokowanie
1. Uruchom aplikację.
2. Przyłóż poprawny palec do czytnika.
3. **Oczekiwany rezultat:** Okno biometrii znika, zaszyfrowana notatka zostaje wczytana i wyświetlona.

---

## 🟠 Ocena 4.0 (Prywatność Ekranu)
*Cel: Ochrona przed podglądem wizualnym (Shoulder Surfing / Malware).*

### TC-4.0-1: Blokada Zrzutów Ekranu (Screenshot)
1. Otwórz aplikację i wyświetl notatkę.
2. Spróbuj wykonać zrzut ekranu (kombinacja klawiszy Power + VolDown lub gest).
3. **Oczekiwany rezultat:** System wyświetla komunikat: *"Nie można wykonać zrzutu ekranu z powodu polityki bezpieczeństwa"* lub zapisuje czarny obraz.

### TC-4.0-2: Ukrywanie w "Ostatnich Aplikacjach" (Recents)
1. Otwórz aplikację.
2. Przełącz się do widoku wielozadaniowości (przycisk "Kwadrat" lub gest od dołu).
3. Spójrz na miniaturkę aplikacji "Bezpieczny Notatnik".
4. **Oczekiwany rezultat:** Miniaturka jest **biała/czarna** lub zamazana. Nie widać treści notatki na podglądzie.

---

## 🔴 Ocena 4.5 (Security Hardening & NDK)
*Cel: Weryfikacja mechanizmów anty-reverse engineering.*

### TC-4.5-1: Detekcja Roota (Root Detection)
*(Wymaga urządzenia z Rootem lub emulatora z `su`)*
1. Uruchom aplikację na zrootowanym urządzeniu.
2. **Oczekiwany rezultat:**
    - Aplikacja wyświetla ostrzeżenie: *"Wykryto ROOT! Aplikacja może być niebezpieczna"*.
    - LUB aplikacja odmawia uruchomienia się (crash/exit).

### TC-4.5-2: Działanie Biblioteki Natywnej (NDK)
1. Uruchom aplikację na standardowym urządzeniu.
2. Wykonaj pełny cykl Zapis/Odczyt.
3. **Oczekiwany rezultat:** Aplikacja działa płynnie. (Ten test potwierdza, że biblioteki `.so` załadowały się poprawnie i nie powodują `UnsatisfiedLinkError` na danej architekturze CPU).

---

## ⚫ Ocena 5.0 (Content Provider / Sharing)
*Cel: Bezpieczne udostępnianie danych na zewnątrz.*

### TC-5.0-1: Udostępnianie Notatki (Jeśli zaimplementowano UI)
1. Kliknij przycisk/ikonę "Udostępnij" (Share) w aplikacji (jeśli istnieje).
2. Wybierz inną aplikację (np. Gmail, SMS).
3. **Oczekiwany rezultat:** Tekst notatki pojawia się w nowej aplikacji.

### TC-5.0-2: Dostęp przez ADB (Weryfikacja Providera)
*(Test techniczny)*
1. Podłącz telefon do komputera (USB Debugging).
2. W terminalu wpisz:
   `adb shell content query --uri content://pl.edu.pk.securenotepad.provider/notes`
3. **Oczekiwany rezultat:**
    - Jeśli nie jesteś zalogowany/odblokowany: Błąd uprawnień (SecurityException).
    - Jeśli mechanizm na to pozwala: Zwrot danych w formacie JSON/Text.

### TC-5.0-3: Content Provider - Autoryzacja Biometryczna (Demo Client)
1. Zainstaluj obie aplikacje: SecureNotepad i Demo Client.
2. W SecureNotepad utwórz notatkę z treścią: `Tajna notatka testowa`.
3. Otwórz Demo Client i kliknij **"Pobierz listę notatek"**.
4. **Oczekiwany rezultat:**
    - SecureNotepad otwiera się z dialogiem: "Aplikacja pl.edu.pk.democlient prosi o dostęp do notatek".
    - Pojawia się BiometricPrompt.

### TC-5.0-4: Content Provider - Zatwierdzenie Dostępu
1. Kontynuuj od TC-5.0-3.
2. W dialogu kliknij **"Autoryzuj"**.
3. Przyłóż palec do czytnika biometrycznego.
4. **Oczekiwany rezultat:**
    - Demo Client wyświetla listę notatek (tytuły i ID).
    - Status: "Pobrano X notatek".

### TC-5.0-5: Content Provider - Pobranie Treści Notatki
1. Kontynuuj od TC-5.0-4.
2. W Demo Client wybierz notatkę ze Spinner.
3. Kliknij **"Pobierz treść notatki"**.
4. **Oczekiwany rezultat:**
    - Wyświetla się pełna odszyfrowana treść: `Tajna notatka testowa`.

### TC-5.0-6: Content Provider - Odmowa Dostępu
1. W Demo Client kliknij **"Pobierz listę notatek"**.
2. W SecureNotepad kliknij **"Odmów"** w dialogu autoryzacji.
3. **Oczekiwany rezultat:**
    - Demo Client wyświetla błąd: "Użytkownik odmówił dostępu".

### TC-5.0-7: Content Provider - Timeout Sesji (5 minut)
1. Wykonaj TC-5.0-4 (uzyskaj autoryzację).
2. Poczekaj **6 minut** bez wykonywania żadnych akcji.
3. Spróbuj pobrać treść notatki.
4. **Oczekiwany rezultat:**
    - Błąd: "Invalid or expired requestId" lub "Request expired".
    - Wymagana ponowna autoryzacja.

### TC-5.0-8: Content Provider - Brak Uprawnień
1. Odinstaluj Demo Client.
2. Utwórz prostą aplikację **BEZ** `<uses-permission android:name="pl.edu.pk.securenotepad.READ_NOTES" />`.
3. Spróbuj wywołać `call("authenticate")`.
4. **Oczekiwany rezultat:**
    - Błąd: "Missing permission: pl.edu.pk.securenotepad.READ_NOTES".

---

## 🟣 Multi-Note (Lista Notatek)
*Cel: Weryfikacja obsługi wielu notatek.*

### TC-MN-1: Lista Notatek - Pusty Stan
1. Wyczyść wszystkie dane aplikacji (lub świeża instalacja).
2. Uruchom aplikację i przejdź przez biometrię.
3. **Oczekiwany rezultat:**
    - Wyświetla się komunikat: "Brak notatek" lub pusta lista.
    - FAB "+" jest widoczny.

### TC-MN-2: Tworzenie Nowej Notatki
1. Na ekranie listy notatek kliknij FAB **"+"**.
2. Wpisz tytuł: `Moja pierwsza notatka` i treść: `Zawartość notatki`.
3. Kliknij **"Zapisz"** lub użyj przycisku Wstecz.
4. **Oczekiwany rezultat:**
    - Powrót do listy notatek.
    - Notatka "Moja pierwsza notatka" widoczna na liście.

### TC-MN-3: Edycja Notatki
1. Na liście kliknij notatkę utworzoną w TC-MN-2.
2. Zmień treść na: `Zaktualizowana treść`.
3. Zapisz i wróć do listy.
4. **Oczekiwany rezultat:**
    - Timestamp "Zmodyfikowano" jest zaktualizowany.
    - Po ponownym otwarciu - widać zmienioną treść.

### TC-MN-4: Usuwanie Notatki
1. Na liście wykonaj **długie naciśnięcie** na notatce.
2. Potwierdź usunięcie w dialogu.
3. **Oczekiwany rezultat:**
    - Notatka znika z listy.
    - Plik `.enc` usunięty (sprawdź `adb shell ls /data/data/pl.edu.pk.securenotepad/files/notes/`).

### TC-MN-5: Auto-generowanie Tytułu
1. Utwórz nową notatkę z treścią (bez ręcznego tytułu):
   ```
   To jest pierwsza linia
   To jest druga linia
   ```
2. Zapisz i sprawdź listę.
3. **Oczekiwany rezultat:**
    - Tytuł notatki: "To jest pierwsza linia" (auto z pierwszej linii).

### TC-MN-6: Eksport Pojedynczej Notatki
1. Otwórz notatkę do edycji.
2. Kliknij przycisk **"Eksport"**.
3. Podaj hasło i wybierz lokalizację.
4. **Oczekiwany rezultat:**
    - Plik `.enc` zapisany w wybranej lokalizacji.
    - Toast: "Notatka wyeksportowana pomyślnie".

### TC-MN-7: Import Notatki
1. Na ekranie listy wybierz z menu **"Import"**.
2. Wybierz plik wyeksportowany w TC-MN-6.
3. Podaj poprawne hasło.
4. **Oczekiwany rezultat:**
    - Nowa notatka pojawia się na liście.
    - Treść zgodna z oryginałem.

---

## 📊 Podsumowanie Testów Automatycznych

| Kategoria | Liczba testów | Lokalizacja |
|-----------|---------------|-------------|
| CryptoManager | 7 | `androidTest/.../CryptoManagerTest.java` |
| PasswordCrypto | 8 | `androidTest/.../PasswordCryptoTest.java` |
| FileHelper | 14 | `androidTest/.../FileHelperTest.java` |
| NoteRepository | 29 | `androidTest/.../NoteRepositoryTest.java` |
| BiometricHelper | 6 | `androidTest/.../BiometricHelperTest.java` |
| MainActivitySecurity | 2 | `androidTest/.../MainActivitySecurityTest.java` |
| MainActivityExportImport | 5 | `androidTest/.../MainActivityExportImportTest.java` |
| NotesContentProvider | 11 | `androidTest/.../NotesContentProviderTest.java` |
| SecurityAudit | 14 | `androidTest/.../SecurityAuditTest.java` |
| **RAZEM** | **~96** | |

### Uruchomienie testów
```bash
# Wszystkie testy instrumentowane
./gradlew connectedAndroidTest

# Pojedyncza klasa testowa
./gradlew connectedAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=pl.edu.pk.securenotepad.provider.NotesContentProviderTest
```
