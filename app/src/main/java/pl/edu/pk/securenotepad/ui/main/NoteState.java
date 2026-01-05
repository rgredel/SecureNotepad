package pl.edu.pk.securenotepad.ui.main;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
public class NoteState {
    private final boolean isLoading;
    @Nullable
    private final String noteContent;
    @Nullable
    private final String error;
    private final boolean justSaved; // Fix #3: Flaga dla feedback po zapisie

    public NoteState(boolean isLoading, @Nullable String noteContent, @Nullable String error, boolean justSaved) {
        this.isLoading = isLoading;
        this.noteContent = noteContent;
        this.error = error;
        this.justSaved = justSaved;
    }

    @NonNull
    public static NoteState initial() {
        return new NoteState(false, null, null, false);
    }

    @NonNull
    public static NoteState loading() {
        return new NoteState(true, null, null, false);
    }

    @NonNull
    public static NoteState success(@NonNull String content) {
        if (content == null) {
            throw new IllegalArgumentException("Content cannot be null in success state");
        }
        return new NoteState(false, content, null, false);
    }

    @NonNull
    public static NoteState successSaved(@NonNull String content) {
        if (content == null) {
            throw new IllegalArgumentException("Content cannot be null in success state");
        }
        return new NoteState(false, content, null, true);
    }

    @NonNull
    public static NoteState error(@NonNull String errorMessage) {
        if (errorMessage == null || errorMessage.trim().isEmpty()) {
            throw new IllegalArgumentException("Error message cannot be null or empty");
        }
        return new NoteState(false, null, errorMessage, false);
    }

    @NonNull
    public static NoteState errorWithContent(@NonNull String errorMessage, @NonNull String preservedContent) {
        if (errorMessage == null || errorMessage.trim().isEmpty()) {
            throw new IllegalArgumentException("Error message cannot be null or empty");
        }
        if (preservedContent == null) {
            throw new IllegalArgumentException("Preserved content cannot be null");
        }
        return new NoteState(false, preservedContent, errorMessage, false);
    }
    public boolean isLoading() {
        return isLoading;
    }
    @Nullable
    public String getNoteContent() {
        return noteContent;
    }
    @Nullable
    public String getError() {
        return error;
    }
    public boolean hasError() {
        return error != null;
    }
    public boolean hasContent() {
        return noteContent != null;
    }

    public boolean isJustSaved() {
        return justSaved;
    }
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NoteState noteState = (NoteState) o;
        if (isLoading != noteState.isLoading) return false;
        if (noteContent != null ? !noteContent.equals(noteState.noteContent) : noteState.noteContent != null)
            return false;
        return error != null ? error.equals(noteState.error) : noteState.error == null;
    }
    @Override
    public int hashCode() {
        int result = (isLoading ? 1 : 0);
        result = 31 * result + (noteContent != null ? noteContent.hashCode() : 0);
        result = 31 * result + (error != null ? error.hashCode() : 0);
        return result;
    }
    @Override
    @NonNull
    public String toString() {
        return "NoteState{" +
                "isLoading=" + isLoading +
                ", noteContent='" + (noteContent != null ? noteContent.substring(0, Math.min(20, noteContent.length())) + "..." : "null") + '\'' +
                ", error='" + error + '\'' +
                '}';
    }
}
