package pl.edu.pk.securenotepad.ui.notelist;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import pl.edu.pk.securenotepad.data.model.NoteData;
import pl.edu.pk.securenotepad.data.repository.NoteRepository;

/**
 * ViewModel dla listy notatek.
 * Sprint 6: Multi-Note Support
 */
public class NoteListViewModel extends ViewModel {

    private final NoteRepository repository;
    private final ExecutorService executorService;
    private final MutableLiveData<List<NoteData>> notesLiveData;
    private final MutableLiveData<Boolean> loadingLiveData;
    private final MutableLiveData<String> errorLiveData;

    public NoteListViewModel(@NonNull NoteRepository repository) {
        this.repository = repository;
        this.executorService = Executors.newSingleThreadExecutor();
        this.notesLiveData = new MutableLiveData<>();
        this.loadingLiveData = new MutableLiveData<>(false);
        this.errorLiveData = new MutableLiveData<>();
    }

    public LiveData<List<NoteData>> getNotes() {
        return notesLiveData;
    }

    public LiveData<Boolean> getLoading() {
        return loadingLiveData;
    }

    public LiveData<String> getError() {
        return errorLiveData;
    }

    /**
     * Ładuje listę wszystkich notatek (tylko metadane, bez content).
     */
    public void loadNotes() {
        loadingLiveData.postValue(true);

        executorService.execute(() -> {
            try {
                List<NoteData> notes = repository.getAllNotes();
                notesLiveData.postValue(notes);
                loadingLiveData.postValue(false);
            } catch (Exception e) {
                errorLiveData.postValue("Nie udało się załadować notatek: " + e.getMessage());
                loadingLiveData.postValue(false);
            }
        });
    }

    /**
     * Usuwa notatkę.
     */
    public void deleteNote(String noteId) {
        executorService.execute(() -> {
            try {
                repository.deleteNote(noteId);
                // Przeładuj listę
                loadNotes();
            } catch (Exception e) {
                errorLiveData.postValue("Nie udało się usunąć notatki: " + e.getMessage());
            }
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executorService.shutdown();
    }
}

