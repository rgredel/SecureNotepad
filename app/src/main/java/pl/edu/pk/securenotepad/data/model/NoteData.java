package pl.edu.pk.securenotepad.data.model;

import androidx.annotation.NonNull;

/**
 * Model danych reprezentujący notatkę.
 * POJO (Plain Old Java Object) przechowujący zawartość notatki.
 */
public class NoteData {

    private String content;

    public NoteData() {
        this.content = "";
    }

    public NoteData(String content) {
        this.content = content != null ? content : "";
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content != null ? content : "";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NoteData noteData = (NoteData) o;
        return content.equals(noteData.content);
    }

    @Override
    public int hashCode() {
        return content.hashCode();
    }

    @Override
    @NonNull
    public String toString() {
        return "NoteData{" +
                "content='" + content + '\'' +
                '}';
    }
}

