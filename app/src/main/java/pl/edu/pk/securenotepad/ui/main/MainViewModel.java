package pl.edu.pk.securenotepad.ui.main;

import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import pl.edu.pk.securenotepad.data.model.NoteData;
import pl.edu.pk.securenotepad.data.repository.NoteRepository;

/**
 * ViewModel dla ekranu głównego aplikacji.
 * Zarządza stanem UI i koordynuje operacje na NoteRepository.
 * Wszystkie operacje I/O wykonywane są w tle (ExecutorService).
 *
 * Sprint 6: Rozszerzone o obsługę wielu notatek (noteId).
 */
public class MainViewModel extends ViewModel {

    private final NoteRepository repository;
    private final ExecutorService executorService;
    private final MutableLiveData<NoteState> noteStateLiveData;
    private final MutableLiveData<ExportImportResult> exportResultLiveData;
    private final MutableLiveData<ExportImportResult> importResultLiveData;

    private String currentNoteId = null;

    public MainViewModel(@NonNull NoteRepository repository) {
        this.repository = repository;
        this.executorService = Executors.newSingleThreadExecutor();
        this.noteStateLiveData = new MutableLiveData<>(NoteState.initial());
        this.exportResultLiveData = new MutableLiveData<>();
        this.importResultLiveData = new MutableLiveData<>();
    }

    /**
     * Ustawia ID notatki do edycji.
     *
     * @param noteId ID notatki (null = nowa notatka)
     */
    public void setNoteId(String noteId) {
        this.currentNoteId = noteId;
    }

    /**
     * Zwraca ID aktualnej notatki.
     *
     * @return ID notatki lub null jeśli nowa notatka
     */
    public String getCurrentNoteId() {
        return currentNoteId;
    }

    @NonNull
    public LiveData<NoteState> getNoteState() {
        return noteStateLiveData;
    }

    @NonNull
    public LiveData<ExportImportResult> getExportResult() {
        return exportResultLiveData;
    }

    @NonNull
    public LiveData<ExportImportResult> getImportResult() {
        return importResultLiveData;
    }

    private static final String DEFAULT_NOTE_CONTENT =
        "Moja tajna notatka\n---\n" +
        "Ta notatka jest bezpiecznie zaszyfrowana algorytmem AES-256-GCM.\n\n" +
        "🔐 Twoje dane są chronione przez:\n" +
        "• Szyfrowanie AES-256 w Android KeyStore\n" +
        "• Uwierzytelnianie biometryczne\n" +
        "• Ochronę przed zrzutami ekranu\n\n" +
        "Możesz teraz edytować tę notatkę...";

    /**
     * Ładuje notatkę z storage w tle.
     * Sprint 6: Jeśli currentNoteId == null, tworzy nową notatkę.
     * Ustawia stan na loading, następnie success lub error.
     */
    public void loadNote() {
        noteStateLiveData.postValue(NoteState.loading());

        executorService.execute(() -> {
            try {
                if (currentNoteId == null) {
                    // Nowa notatka - utwórz z domyślnym tekstem
                    NoteData newNote = repository.createNote();
                    currentNoteId = newNote.getId();
                    noteStateLiveData.postValue(NoteState.success(DEFAULT_NOTE_CONTENT));
                    return;
                }

                // Załaduj istniejącą notatkę
                NoteData note = repository.getNote(currentNoteId);
                if (note == null) {
                    noteStateLiveData.postValue(NoteState.error("Notatka nie istnieje"));
                    return;
                }
                noteStateLiveData.postValue(NoteState.success(note.getContent()));
            } catch (Exception e) {
                String errorMessage = "Nie udało się załadować notatki: " + e.getMessage();
                noteStateLiveData.postValue(NoteState.error(errorMessage));
            }
        });
    }

    /**
     * Zapisuje notatkę do storage w tle.
     * Sprint 6: Używa NoteData z currentNoteId.
     * Ustawia stan na loading podczas zapisu.
     *
     * @param text Treść notatki do zapisania
     */
    public void saveNote(@NonNull String text) {
        if (text == null) {
            noteStateLiveData.postValue(NoteState.error("Tekst nie może być null"));
            return;
        }

        if (currentNoteId == null) {
            noteStateLiveData.postValue(NoteState.error("Brak ID notatki - najpierw załaduj notatkę"));
            return;
        }

        noteStateLiveData.postValue(NoteState.loading());

        executorService.execute(() -> {
            try {
                // Załaduj istniejącą notatkę lub utwórz nową
                NoteData note = repository.getNote(currentNoteId);
                if (note == null) {
                    note = new NoteData();
                    note.setId(currentNoteId);
                }

                // Wyciągnij tytuł z pierwszej linii (max 50 znaków)
                String title = extractTitle(text);

                note.setTitle(title);
                note.setContent(text);

                repository.saveNote(note);
                noteStateLiveData.postValue(NoteState.success(text));
            } catch (Exception e) {
                String errorMessage = "Nie udało się zapisać notatki: " + e.getMessage();
                noteStateLiveData.postValue(NoteState.errorWithContent(errorMessage, text));
            }
        });
    }

    /**
     * Wyciąga tytuł z treści notatki (pierwsza linia, max 50 znaków).
     */
    private String extractTitle(String content) {
        if (content == null || content.trim().isEmpty()) {
            return "Nowa notatka";
        }

        String firstLine = content.split("\n")[0].trim();
        if (firstLine.isEmpty()) {
            return "Nowa notatka";
        }

        if (firstLine.length() > 50) {
            return firstLine.substring(0, 47) + "...";
        }

        return firstLine;
    }

    /**
     * Czyści notatkę (usuwa z storage) w tle.
     * Sprint 6: Usuwa notatkę po noteId.
     * Po pomyślnym usunięciu ustawia pusty stan success.
     */
    public void clearNote() {
        if (currentNoteId == null) {
            noteStateLiveData.postValue(NoteState.error("Brak ID notatki"));
            return;
        }

        noteStateLiveData.postValue(NoteState.loading());

        executorService.execute(() -> {
            try {
                repository.deleteNote(currentNoteId);
                noteStateLiveData.postValue(NoteState.success(""));
            } catch (Exception e) {
                String errorMessage = "Nie udało się wyczyścić notatki: " + e.getMessage();
                noteStateLiveData.postValue(NoteState.error(errorMessage));
            }
        });
    }

    /**
     * Sprawdza czy aktualna notatka istnieje.
     * Sprint 7: Sprawdza czy notatka o currentNoteId istnieje.
     *
     * @return true jeśli notatka istnieje
     */
    public boolean noteExists() {
        if (currentNoteId == null) {
            return false;
        }

        try {
            NoteData note = repository.getNote(currentNoteId);
            return note != null;
        } catch (Exception e) {
            return false;
        }
    }

    public void exportNote(@NonNull char[] password, @NonNull File exportFile) {
        if (currentNoteId == null) {
            exportResultLiveData.postValue(ExportImportResult.error("Brak ID notatki do eksportu"));
            return;
        }

        noteStateLiveData.postValue(NoteState.loading());

        executorService.execute(() -> {
            try {
                repository.exportNote(currentNoteId, password, exportFile);
                java.util.Arrays.fill(password, '0');

                exportResultLiveData.postValue(ExportImportResult.success(exportFile));

                NoteData note = repository.getNote(currentNoteId);
                if (note != null) {
                    noteStateLiveData.postValue(NoteState.success(note.getContent()));
                }
            } catch (Exception e) {
                java.util.Arrays.fill(password, '0');
                exportResultLiveData.postValue(ExportImportResult.error("Eksport nie powiódł się: " + e.getMessage()));
                noteStateLiveData.postValue(NoteState.initial());
            }
        });
    }

    public void importNote(@NonNull char[] password, @NonNull File importFile) {
        noteStateLiveData.postValue(NoteState.loading());

        executorService.execute(() -> {
            try {
                String newNoteId = repository.importNoteAsNew(password, importFile);
                java.util.Arrays.fill(password, '0');

                importFile.delete();

                NoteData note = repository.getNote(newNoteId);
                if (note != null) {
                    currentNoteId = newNoteId;
                    noteStateLiveData.postValue(NoteState.success(note.getContent()));
                }
                importResultLiveData.postValue(ExportImportResult.success());
            } catch (Exception e) {
                java.util.Arrays.fill(password, '0');

                String errorMessage = "Import nie powiódł się: " + e.getMessage();
                if (e.getMessage() != null && e.getMessage().contains("decrypt")) {
                    errorMessage = "Błędne hasło lub uszkodzony plik";
                }
                importResultLiveData.postValue(ExportImportResult.error(errorMessage));
                noteStateLiveData.postValue(NoteState.initial());
            }
        });
    }

    /**
     * Permanentnie czyści wszystkie dane aplikacji (notatka + klucz z Keystore).
     * Ta operacja jest NIEODWRACALNA.
     */
    public void clearAllData() {
        noteStateLiveData.postValue(NoteState.loading());

        executorService.execute(() -> {
            try {
                repository.clearAllData();
                noteStateLiveData.postValue(NoteState.success(""));
            } catch (Exception e) {
                String errorMessage = "Nie udało się wyczyścić danych: " + e.getMessage();
                noteStateLiveData.postValue(NoteState.error(errorMessage));
            }
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executorService.shutdown();
    }
}

