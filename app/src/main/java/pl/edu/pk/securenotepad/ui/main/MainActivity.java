package pl.edu.pk.securenotepad.ui.main;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import pl.edu.pk.securenotepad.databinding.ActivityMainBinding;

/**
 * MainActivity - główny ekran aplikacji.
 * Wyświetla zaszyfrowaną notatkę i umożliwia jej edycję.
 */
public class MainActivity extends AppCompatActivity {
    
    private ActivityMainBinding binding;
    private MainViewModel viewModel;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        initViewModel();
        setupObservers();
        setupListeners();
        
        viewModel.loadNote();
    }
    
    private void initViewModel() {
        MainViewModelFactory factory = new MainViewModelFactory(this);
        viewModel = new ViewModelProvider(this, factory).get(MainViewModel.class);
    }
    
    private void setupObservers() {
        viewModel.getNoteState().observe(this, state -> {
            if (state == null) return;
            
            updateUI(state);
        });
    }
    
    private void updateUI(NoteState state) {
        if (state.isLoading()) {
            binding.progressBar.setVisibility(View.VISIBLE);
            binding.etNoteContent.setEnabled(false);
            binding.btnSave.setEnabled(false);
            binding.btnClear.setEnabled(false);
        } else {
            binding.progressBar.setVisibility(View.GONE);
            binding.etNoteContent.setEnabled(true);
            binding.btnSave.setEnabled(true);
            binding.btnClear.setEnabled(true);
        }
        
        if (state.hasContent()) {
            String currentText = binding.etNoteContent.getText().toString();
            if (!currentText.equals(state.getNoteContent())) {
                binding.etNoteContent.setText(state.getNoteContent());
                binding.etNoteContent.setSelection(state.getNoteContent().length());
            }
        }
        
        if (state.hasError()) {
            Toast.makeText(this, state.getError(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void setupListeners() {
        binding.btnSave.setOnClickListener(v -> {
            String text = binding.etNoteContent.getText().toString();
            viewModel.saveNote(text);
        });
        
        binding.btnClear.setOnClickListener(v -> {
            viewModel.clearNote();
        });
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}

