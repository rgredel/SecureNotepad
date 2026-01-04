package pl.edu.pk.securenotepad.ui.main;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import pl.edu.pk.securenotepad.data.repository.NoteRepository;
import pl.edu.pk.securenotepad.ui.notelist.NoteListViewModel;

/**
 * Factory do tworzenia ViewModels z zależnościami.
 * Potrzebna bo ViewModele wymagają NoteRepository w konstruktorze.
 *
 * Sprint 6: Rozszerzone o NoteListViewModel.
 */
public class MainViewModelFactory implements ViewModelProvider.Factory {

    private final Context applicationContext;

    /**
     * Konstruktor factory.
     *
     * @param context Context aplikacji (będzie użyty do utworzenia NoteRepository)
     */
    public MainViewModelFactory(@NonNull Context context) {
        this.applicationContext = context.getApplicationContext();
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        try {
            NoteRepository repository = new NoteRepository(applicationContext);

            if (modelClass.isAssignableFrom(MainViewModel.class)) {
                @SuppressWarnings("unchecked")
                T viewModel = (T) new MainViewModel(repository);
                return viewModel;
            } else if (modelClass.isAssignableFrom(NoteListViewModel.class)) {
                @SuppressWarnings("unchecked")
                T viewModel = (T) new NoteListViewModel(repository);
                return viewModel;
            }
        } catch (Exception e) {
            throw new RuntimeException("Cannot create ViewModel", e);
        }

        throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass.getName());
    }
}
