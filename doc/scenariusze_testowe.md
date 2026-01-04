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
