# Standardy Pracy z Systemem Kontroli Wersji (Git)

Ten dokument opisuje obowiązujący workflow pracy z kodem i wersjonowania zmian. Jest to ścisła instrukcja dla agenta AI oraz zespołu deweloperskiego.

## 1. Strategia Gałęzi (Branching Strategy)

*   **Zasada "Jeden Task = Jeden Branch":**
    *   Każde nowe zadanie, funkcjonalność (feature) lub poprawka błędu (bugfix) musi być realizowana na **osobnej, nowo utworzonej gałęzi**.
    *   Praca bezpośrednio na gałęzi głównej (`master`) jest zabroniona.

## 2. Tworzenie Commitów

*   **Zasada "Jeden Commit na Zadanie":**
    *   Zadanie uznaje się za zakończone dopiero, gdy kod jest gotowy, przetestowany i udokumentowany.
    *   Po zamknięciu zadania, wszystkie zmiany powinny zostać zawarte w **jednym finalnym commicie**.
    *   Jeśli podczas pracy powstało wiele mniejszych commitów (commity robocze), należy je scalić (squash) w jeden przed zmergowaniem.

## 3. Łączenie Zmian (Merging)

*   **Cel:** Po sfinalizowaniu commita na branchu zadaniowym, zmiany muszą trafić do gałęzi głównej (`master`).
*   **Procedura:**
    1.  Upewnij się, że masz jeden, czysty commit na swoim branchu.
    2.  Zmerguj branch zadaniowy do `master`.

## Skrócony Workflow Agenta

1.  **Start:** `git checkout -b <nazwa-brancha-z-zadaniem>`
2.  **Praca:** Implementacja zmian.
3.  **Koniec:**
    *   Przełącz na master: `git checkout master`
    *   Pull (jeśli wymagane): `git pull origin master`
    *   Powrót na branch: `git checkout <nazwa-brancha-z-zadaniem>`
    *   Rebase (jeśli master uciekł): `git rebase master`
    *   **Squash/Commit:** Utworzenie jednego commita.
4.  **Merge:**
    *   `git checkout master`
    *   `git merge <nazwa-brancha-z-zadaniem>`
