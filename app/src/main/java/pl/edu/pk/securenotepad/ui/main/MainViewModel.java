package pl.edu.pk.securenotepad.ui.main;

import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import pl.edu.pk.securenotepad.data.repository.NoteRepository;

/**
 * ViewModel dla ekranu głównego aplikacji.
 * Zarządza stanem UI i koordynuje operacje na NoteRepository.
 * Wszystkie operacje I/O wykonywane są w tle (ExecutorService).
 */
public class MainViewModel extends ViewModel {

    private final NoteRepository repository;
    private final ExecutorService executorService;
    private final MutableLiveData<NoteState> noteStateLiveData;

    /**
     * Konstruktor ViewModelu.
     * Używany przez MainViewModelFactory.
     *
     * @param repository Repository do operacji na notatkach
     */
    public MainViewModel(@NonNull NoteRepository repository) {
        this.repository = repository;
        this.executorService = Executors.newSingleThreadExecutor();
        this.noteStateLiveData = new MutableLiveData<>(NoteState.initial());
    }

    /**
     * Observable state dla UI.
     * UI powinno obserwować ten LiveData i reagować na zmiany stanu.
     *
     * @return LiveData z aktualnym stanem notatki
     */
    @NonNull
    public LiveData<NoteState> getNoteState() {
        return noteStateLiveData;
    }

    /**
     * Ładuje notatkę z storage w tle.
     * Ustawia stan na loading, następnie success lub error.
     */
    public void loadNote() {
        noteStateLiveData.postValue(NoteState.loading());

        executorService.execute(() -> {
            try {
                if (!repository.noteExists()) {
                    noteStateLiveData.postValue(NoteState.success(""));
                    return;
                }

                String content = repository.loadNote();
                noteStateLiveData.postValue(NoteState.success(content));
            } catch (Exception e) {
                String errorMessage = "Nie udało się załadować notatki: " + e.getMessage();
                noteStateLiveData.postValue(NoteState.error(errorMessage));
            }
        });
    }

    /**
     * Zapisuje notatkę do storage w tle.
     * Ustawia stan na loading podczas zapisu.
     *
     * @param text Treść notatki do zapisania
     */
    public void saveNote(@NonNull String text) {
        if (text == null) {
            noteStateLiveData.postValue(NoteState.error("Tekst nie może być null"));
            return;
        }

        noteStateLiveData.postValue(NoteState.loading());

        executorService.execute(() -> {
            try {
                repository.saveNote(text);
                noteStateLiveData.postValue(NoteState.success(text));
            } catch (Exception e) {
                String errorMessage = "Nie udało się zapisać notatki: " + e.getMessage();
                noteStateLiveData.postValue(NoteState.errorWithContent(errorMessage, text));
            }
        });
    }

    /**
     * Czyści notatkę (usuwa z storage) w tle.
     * Po pomyślnym usunięciu ustawia pusty stan success.
     */
    public void clearNote() {
        noteStateLiveData.postValue(NoteState.loading());

        executorService.execute(() -> {
            try {
                repository.deleteNote();
                noteStateLiveData.postValue(NoteState.success(""));
            } catch (Exception e) {
                String errorMessage = "Nie udało się wyczyścić notatki: " + e.getMessage();
                noteStateLiveData.postValue(NoteState.error(errorMessage));
            }
        });
    }

    /**
     * Sprawdza czy notatka istnieje w storage.
     *
     * @return true jeśli notatka istnieje
     */
    public boolean noteExists() {
        return repository.noteExists();
    }

    /**
     * Eksportuje notatkę do pliku zabezpieczonego hasłem.
     *
     * @param password Hasło do zaszyfrowania (będzie wyczyszczone po użyciu)
     * @param exportFile Plik docelowy eksportu
     */
    public void exportNote(@NonNull char[] password, @NonNull File exportFile) {
        noteStateLiveData.postValue(NoteState.loading());

        executorService.execute(() -> {
            try {
                repository.exportNote(password, exportFile);

                // Wyczyść hasło z pamięci
                java.util.Arrays.fill(password, '0');

                // Odśwież stan (załaduj ponownie notatkę)
                String content = repository.loadNote();
                noteStateLiveData.postValue(NoteState.success(content));
            } catch (Exception e) {
                // Wyczyść hasło nawet w przypadku błędu
                java.util.Arrays.fill(password, '0');

                String errorMessage = "Eksport nie powiódł się: " + e.getMessage();
                noteStateLiveData.postValue(NoteState.error(errorMessage));
            }
        });
    }

    /**
     * Importuje notatkę z pliku zabezpieczonego hasłem.
     *
     * @param password Hasło do odszyfrowania (będzie wyczyszczone po użyciu)
     * @param importFile Plik źródłowy importu
     */
    public void importNote(@NonNull char[] password, @NonNull File importFile) {
        noteStateLiveData.postValue(NoteState.loading());

        executorService.execute(() -> {
            try {
                repository.importNote(password, importFile);

                // Wyczyść hasło z pamięci
                java.util.Arrays.fill(password, '0');

                // Załaduj zaimportowaną notatkę
                String content = repository.loadNote();
                noteStateLiveData.postValue(NoteState.success(content));
            } catch (Exception e) {
                // Wyczyść hasło nawet w przypadku błędu
                java.util.Arrays.fill(password, '0');

                String errorMessage = "Import nie powiódł się: " + e.getMessage();
                if (e.getMessage() != null && e.getMessage().contains("decrypt")) {
                    errorMessage = "Błędne hasło lub uszkodzony plik";
                }
                noteStateLiveData.postValue(NoteState.error(errorMessage));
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

