# Standardy Dokumentacji Projektowej

Ten dokument określa strukturę i wymagania dla dokumentacji w katalogu `doc/`. Celem jest utrzymanie profesjonalnej wiedzy o produkcie ("Product Knowledge"), oddzielonej od kodu.

## 1. Struktura Katalogu `doc/`

```text
doc/
├── 01_business/        // Kontekst biznesowy (Dlaczego to robimy?)
│   └── requirements.md // Kopia/synteza wymagań (np. z `Projekt.pdf`)
├── 02_architecture/    // Kontekst techniczny (Jak to działa?)
│   ├── system_design.md // Diagramy, decyzje architektoniczne (ADR)
│   └── security.md     // Analiza zagrożeń, opis mechanizmów krypto
├── 03_manuals/         // Dla kogo to jest? (Instrukcje)
│   └── user_guide.md   // Jak używać funkcji (np. eksport/import)
└── standardy_dokumentacji.md (Ten plik)
```

## 2. Dobre Praktyki Dokumentacji IT

### A. Living Documentation (Żywa Dokumentacja)
Dokumentacja nie jest artefaktem pisanym raz("Write Once, Read Never"). Musi ewoluować wraz z kodem.
*   **Zasada:** W każdym Pull Request/Tasku, jeśli zmieniamy logikę biznesową, aktualizujemy odpowiedni plik w `doc/`.
*   **Weryfikacja:** DoD wymaga sprawdzenia, czy `doc/` jest spójne z kodem.

### B. Decision Logs (ADR - Architecture Decision Records)
Dla kluczowych decyzji (np. "Dlaczego używamy AES GCM a nie CBC?", "Dlaczego Java a nie Kotlin?") tworzymy wpis w `doc/02_architecture/decisions.md` (ADR).
*   **Format:**
    *   **Kontekst:** Problem do rozwiązania.
    *   **Decyzja:** Co wybraliśmy.
    *   **Konsekwencje:** Plusy i minusy.

### C. Diagram as Code (Mermaid)
Unikamy wgrywania binarnych obrazków (JPG/PNG) diagramów, które trudną edytować. Używamy **Mermaid** w plikach Markdown.

Przykładowy diagram przepływu zapisu:
```mermaid
sequenceDiagram
    User->>ViewModel: Click Save
    ViewModel->>Repository: saveNote(text)
    Repository->>CryptoManager: encrypt(text)
    CryptoManager-->>Repository: encryptedBytes
    Repository->>FileSystem: write(bytes)
    FileSystem-->>Repository: Success
    Repository-->>ViewModel: Success
    ViewModel-->>User: Show Toast "Saved"
```

## 3. Dokumentacja a Kod (Clean Code)
Kod źródłowy **NIE** dubluje informacji z dokumentacji.
*   **Kod:** Mówi dokładnie **CO** się dzieje (implementacja).
*   **Dokumentacja:** Mówi **DLACZEGO** tak system został zaprojektowany, jakie są ograniczenia (Constraints) i jak elementy systemu współgrają ze sobą (Big Picture).
