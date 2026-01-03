package pl.edu.pk.securenotepad.ui.main;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import pl.edu.pk.securenotepad.data.repository.NoteRepository;

/**
 * Factory do tworzenia MainViewModel z zależnościami.
 * Potrzebna bo ViewModel wymaga NoteRepository w konstruktorze.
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
        if (modelClass.isAssignableFrom(MainViewModel.class)) {
            try {
                NoteRepository repository = new NoteRepository(applicationContext);
                @SuppressWarnings("unchecked")
                T viewModel = (T) new MainViewModel(repository);
                return viewModel;
            } catch (Exception e) {
                throw new RuntimeException("Cannot create MainViewModel", e);
            }
        }
        throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass.getName());
    }
}

