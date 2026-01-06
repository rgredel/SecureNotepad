# 📱 SecureNotepad - Dokumentacja Biznesowa

## Spis treści
1. [Opis produktu](#1-opis-produktu)
2. [Grupa docelowa](#2-grupa-docelowa)
3. [Lista funkcjonalności](#3-lista-funkcjonalności)
4. [Przypadki użycia](#4-przypadki-użycia)
5. [Porównanie z konkurencją](#5-porównanie-z-konkurencją)
6. [Wymagania niefunkcjonalne](#6-wymagania-niefunkcjonalne)

---

## 1. Opis produktu

### 1.1 Wizja produktu

**SecureNotepad** to zaawansowana aplikacja mobilna na platformę Android, zaprojektowana dla użytkowników wymagających najwyższego poziomu bezpieczeństwa przy przechowywaniu poufnych informacji tekstowych.

### 1.2 Problem biznesowy

W dzisiejszym świecie cyfrowym użytkownicy przechowują na urządzeniach mobilnych coraz więcej wrażliwych danych:
- Hasła i dane logowania
- Notatki finansowe
- Dane medyczne
- Informacje poufne z pracy
- Prywatne przemyślenia

Standardowe aplikacje notatnikowe nie zapewniają odpowiedniego poziomu ochrony tych danych przed:
- Kradzieżą urządzenia
- Nieautoryzowanym dostępem
- Malware i spyware
- Inżynierią wsteczną aplikacji

### 1.3 Propozycja wartości

SecureNotepad oferuje **wielowarstwowe bezpieczeństwo** łączące:
- Szyfrowanie klasy wojskowej (AES-256)
- Autoryzację biometryczną
- Ochronę przed reverse engineering
- Bezpieczne przenoszenie danych między urządzeniami

**Motto:** *"Twoje notatki, Twoje bezpieczeństwo"*

---

## 2. Grupa docelowa

### 2.1 Persony użytkowników

#### Persona 1: Profesjonalista korporacyjny
- **Wiek:** 30-50 lat
- **Potrzeby:** Bezpieczne przechowywanie notatek z poufnych spotkań
- **Obawy:** Wyciek informacji firmowych, audyt bezpieczeństwa
- **Motywacja:** Compliance z politykami bezpieczeństwa firmy

#### Persona 2: Świadomy prywatności
- **Wiek:** 25-45 lat
- **Potrzeby:** Ochrona prywatnych myśli i informacji
- **Obawy:** Podsłuch, kradzież tożsamości
- **Motywacja:** Kontrola nad własnymi danymi

#### Persona 3: Developer / Security Researcher
- **Wiek:** 22-40 lat
- **Potrzeby:** Bezpieczne notatki techniczne, API dla integracji
- **Obawy:** Reverse engineering, podatności w aplikacjach
- **Motywacja:** Zaufana aplikacja z otwartym kodem

### 2.2 Segmenty rynku
- Użytkownicy indywidualni dbający o prywatność
- Małe i średnie przedsiębiorstwa
- Freelancerzy i konsultanci
- Profesjonaliści medyczni i prawni
- Dziennikarze i aktywiści

---

## 3. Lista funkcjonalności

### 3.1 Funkcje podstawowe (MVP)

| ID | Funkcja | Opis | Priorytet |
|----|---------|------|-----------|
| F-001 | Tworzenie notatek | Tworzenie nowych notatek tekstowych | Krytyczny |
| F-002 | Edycja notatek | Modyfikacja istniejących notatek | Krytyczny |
| F-003 | Usuwanie notatek | Trwałe usunięcie notatki | Krytyczny |
| F-004 | Lista notatek | Przeglądanie wszystkich notatek | Krytyczny |
| F-005 | Auto-zapis | Automatyczne zapisywanie zmian | Wysoki |

### 3.2 Funkcje bezpieczeństwa

| ID | Funkcja | Opis | Priorytet |
|----|---------|------|-----------|
| F-101 | Szyfrowanie AES-256 | Szyfrowanie każdej notatki algorytmem AES-256-GCM | Krytyczny |
| F-102 | Android KeyStore | Przechowywanie kluczy w sprzętowym sejfie | Krytyczny |
| F-103 | Autoryzacja biometryczna | Odblokowanie aplikacji odciskiem palca/twarzą | Krytyczny |
| F-104 | Blokada screenshotów | Uniemożliwienie zrzutów ekranu | Wysoki |
| F-105 | Root Detection | Wykrywanie zroot'owanych urządzeń | Średni |
| F-106 | Frida Detection | Wykrywanie narzędzi do hackowania | Średni |
| F-107 | Szyfrowanie natywne | Dodatkowa warstwa szyfrowania w C++ | Średni |

### 3.3 Funkcje eksportu/importu

| ID | Funkcja | Opis | Priorytet |
|----|---------|------|-----------|
| F-201 | Eksport zaszyfrowany | Eksport notatki do pliku .enc z hasłem | Wysoki |
| F-202 | Import z pliku | Import notatki z zaszyfrowanego pliku | Wysoki |
| F-203 | Czyszczenie danych | Permanentne usunięcie wszystkich danych i kluczy | Wysoki |

### 3.4 Funkcje integracji

| ID | Funkcja | Opis | Priorytet |
|----|---------|------|-----------|
| F-301 | Content Provider | API dla zewnętrznych aplikacji | Średni |
| F-302 | Autoryzacja zewnętrzna | Biometria przy dostępie z innych aplikacji | Średni |
| F-303 | Udostępnianie treści | Share do innych aplikacji | Niski |

---

## 4. Przypadki użycia

### UC-001: Tworzenie bezpiecznej notatki

**Aktorzy:** Użytkownik

**Warunki wstępne:**
- Aplikacja zainstalowana
- Biometria skonfigurowana na urządzeniu

**Główny scenariusz:**
1. Użytkownik uruchamia aplikację
2. System wyświetla prośbę o autoryzację biometryczną
3. Użytkownik autoryzuje się odciskiem palca
4. System wyświetla listę notatek
5. Użytkownik klika przycisk "+"
6. System otwiera ekran nowej notatki
7. Użytkownik wpisuje tytuł i treść
8. Użytkownik klika "Zapisz"
9. System szyfruje notatkę i zapisuje
10. System wraca do listy notatek

**Scenariusze alternatywne:**
- 3a. Biometria nieudana → System wyświetla błąd, oferuje ponowną próbę
- 8a. Auto-zapis → System automatycznie zapisuje po 3 sekundach nieaktywności

---

### UC-002: Eksport notatki na inne urządzenie

**Aktorzy:** Użytkownik

**Warunki wstępne:**
- Istnieje przynajmniej jedna notatka
- Użytkownik zalogowany

**Główny scenariusz:**
1. Użytkownik otwiera notatkę
2. Użytkownik klika przycisk "Eksport"
3. System wyświetla dialog z prośbą o hasło
4. Użytkownik wpisuje hasło (min. 4 znaki)
5. System wyświetla file picker
6. Użytkownik wybiera lokalizację zapisu
7. System szyfruje notatkę hasłem (PBKDF2 + AES)
8. System zapisuje plik .enc
9. System wyświetla komunikat sukcesu

**Scenariusze alternatywne:**
- 4a. Hasło za krótkie → System wyświetla błąd walidacji

---

### UC-003: Dostęp przez zewnętrzną aplikację

**Aktorzy:** Użytkownik, Aplikacja zewnętrzna

**Warunki wstępne:**
- Aplikacja zewnętrzna ma uprawnienie READ_NOTES
- Użytkownik ma notatki w SecureNotepad

**Główny scenariusz:**
1. Aplikacja zewnętrzna wywołuje Content Provider
2. SecureNotepad zwraca Intent autoryzacyjny
3. Aplikacja zewnętrzna uruchamia Intent
4. SecureNotepad wyświetla dialog: "Aplikacja X prosi o dostęp"
5. Użytkownik klika "Autoryzuj"
6. SecureNotepad wyświetla BiometricPrompt
7. Użytkownik autoryzuje się biometrycznie
8. SecureNotepad zwraca listę notatek aplikacji zewnętrznej
9. Aplikacja zewnętrzna wyświetla dane

**Scenariusze alternatywne:**
- 5a. Użytkownik odmawia → Aplikacja zewnętrzna otrzymuje błąd
- 7a. Biometria nieudana → Proces przerwany

---

### UC-004: Permanentne usunięcie danych

**Aktorzy:** Użytkownik

**Warunki wstępne:**
- Użytkownik zalogowany

**Główny scenariusz:**
1. Użytkownik otwiera menu główne
2. Użytkownik wybiera "Wyczyść wszystko"
3. System wyświetla ostrzeżenie o nieodwracalności
4. Użytkownik potwierdza operację
5. System usuwa wszystkie pliki notatek
6. System usuwa bazę danych metadanych
7. System usuwa klucz z Android KeyStore
8. System wyświetla komunikat sukcesu
9. Aplikacja pokazuje pusty ekran

---

## 5. Porównanie z konkurencją

| Funkcja | SecureNotepad | Standard Notes | Notesnook | Google Keep |
|---------|---------------|----------------|-----------|-------------|
| Szyfrowanie E2E | ✅ AES-256-GCM | ✅ | ✅ | ❌ |
| Biometria | ✅ | ✅ | ✅ | ❌ |
| Hardware KeyStore | ✅ | ❌ | ❌ | N/A |
| Root Detection | ✅ | ❌ | ❌ | ❌ |
| NDK Encryption | ✅ | ❌ | ❌ | ❌ |
| Screenshot Block | ✅ | ❌ | ✅ | ❌ |
| Export/Import | ✅ | ✅ | ✅ | ✅ |
| Content Provider | ✅ | ❌ | ❌ | ❌ |
| Open Source | ✅ | ✅ | Partial | ❌ |
| Offline | ✅ | ✅ | ✅ | Partial |
| **Cena** | **Darmowa** | Freemium | Freemium | Darmowa |

### Przewagi konkurencyjne SecureNotepad:
1. **Wielowarstwowe bezpieczeństwo** - jedyna aplikacja z NDK + Root Detection
2. **Hardware-backed keys** - klucze w sprzętowym sejfie
3. **Content Provider z biometrią** - unikalna funkcja integracji
4. **Pełny offline** - zero transmisji danych

---

## 6. Wymagania niefunkcjonalne

### 6.1 Wydajność
| Metryka | Wymaganie |
|---------|-----------|
| Czas szyfrowania | < 100ms dla notatki 10KB |
| Czas uruchomienia | < 2s cold start |
| Zużycie pamięci | < 100MB RAM |
| Rozmiar APK | < 20MB |

### 6.2 Bezpieczeństwo
| Wymaganie | Specyfikacja |
|-----------|--------------|
| Algorytm szyfrowania | AES-256-GCM |
| Przechowywanie kluczy | Android KeyStore (hardware-backed) |
| Derywacja hasła | PBKDF2 (100,000 iteracji) |
| Autoryzacja | Biometria BIOMETRIC_STRONG |

### 6.3 Kompatybilność
| Parametr | Wartość |
|----------|---------|
| Min SDK | API 30 (Android 11) |
| Target SDK | API 34 (Android 14) |
| Architektury | arm64-v8a, armeabi-v7a, x86, x86_64 |

### 6.4 Dostępność
- Aplikacja offline-first (brak wymagania internetu)
- Obsługa wielu języków (PL, EN)
- Wsparcie dla Dark Mode

### 6.5 Prywatność
- Zero telemetrii
- Brak analityki
- Brak reklam
- Dane nigdy nie opuszczają urządzenia (poza świadomym eksportem)

---

*Dokument wersja 1.0 | Ostatnia aktualizacja: Styczeń 2026*

