package pl.edu.pk.securenotepad.data.model;

import androidx.annotation.NonNull;

import java.util.UUID;

/**
 * Model danych reprezentujący notatkę.
 *
 * Sprint 6: Rozszerzony o pola dla multi-note support:
 * - id (UUID) - unikalny identyfikator
 * - title - tytuł notatki (max 50 znaków, auto z pierwszej linii)
 * - createdAt - timestamp utworzenia
 * - updatedAt - timestamp ostatniej modyfikacji
 */
public class NoteData {

    private String id;
    private String title;
    private String content;
    private long createdAt;
    private long updatedAt;

    /**
     * Konstruktor domyślny - tworzy nową notatkę z UUID i timestampami.
     */
    public NoteData() {
        this.id = UUID.randomUUID().toString();
        this.content = "";
        this.title = "Nowa notatka";
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = this.createdAt;
    }

    /**
     * Konstruktor z treścią - dla wstecznej kompatybilności.
     */
    public NoteData(String content) {
        this();
        setContent(content);
    }

    /**
     * Konstruktor pełny - dla deserializacji z bazy danych.
     */
    public NoteData(String id, String title, String content, long createdAt, long updatedAt) {
        this.id = id;
        this.title = title;
        this.content = content != null ? content : "";
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Getters and Setters

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content != null ? content : "";
        // Auto-generuj tytuł z pierwszej linii jeśli content się zmienił
        if (!this.content.isEmpty() && (this.title == null || this.title.equals("Nowa notatka"))) {
            this.title = generateTitleFromContent();
        }
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Aktualizuje timestamp ostatniej modyfikacji.
     * Wywołaj przed zapisem notatki.
     */
    public void updateTimestamp() {
        this.updatedAt = System.currentTimeMillis();
    }

    /**
     * Generuje tytuł z pierwszej linii content (max 50 znaków).
     *
     * @return Tytuł notatki
     */
    public String generateTitleFromContent() {
        if (content == null || content.trim().isEmpty()) {
            return "Pusta notatka";
        }

        // Weź pierwszą linię
        String firstLine = content.split("\n")[0].trim();

        // Ogranicz do 50 znaków
        if (firstLine.length() > 50) {
            return firstLine.substring(0, 47) + "...";
        }

        return firstLine.isEmpty() ? "Notatka bez tytułu" : firstLine;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NoteData noteData = (NoteData) o;
        return id.equals(noteData.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    @NonNull
    public String toString() {
        return "NoteData{" +
                "id='" + id + '\'' +
                ", title='" + title + '\'' +
                ", content.length=" + content.length() +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                '}';
    }
}

