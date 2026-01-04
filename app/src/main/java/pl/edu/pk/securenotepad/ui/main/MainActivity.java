package pl.edu.pk.securenotepad.ui.main;

import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import pl.edu.pk.securenotepad.R;

/**
 * MainActivity - główny ekran aplikacji.
 * Wyświetla zaszyfrowaną notatkę i umożliwia jej edycję.
 */
public class MainActivity extends AppCompatActivity {
    
    private EditText etNoteContent;
    private Button btnSave;
    private Button btnClear;
    private ProgressBar progressBar;
    private MainViewModel viewModel;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Włączenie FLAG_SECURE - zapobiega screenshotom, nagrywaniu ekranu
        // i ukrywa zawartość w Android Recents (lista ostatnio używanych aplikacji)
        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        );

        setContentView(R.layout.activity_main);

        initViews();
        initViewModel();
        setupObservers();
        setupListeners();
        
        viewModel.loadNote();
    }
    
    private void initViews() {
        etNoteContent = findViewById(R.id.et_note_content);
        btnSave = findViewById(R.id.btn_save);
        btnClear = findViewById(R.id.btn_clear);
        progressBar = findViewById(R.id.progress_bar);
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
            progressBar.setVisibility(View.VISIBLE);
            etNoteContent.setEnabled(false);
            btnSave.setEnabled(false);
            btnClear.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            etNoteContent.setEnabled(true);
            btnSave.setEnabled(true);
            btnClear.setEnabled(true);
        }
        
        if (state.hasContent()) {
            String currentText = etNoteContent.getText().toString();
            if (!currentText.equals(state.getNoteContent())) {
                etNoteContent.setText(state.getNoteContent());
                etNoteContent.setSelection(state.getNoteContent().length());
            }
        }
        
        if (state.hasError()) {
            Toast.makeText(this, state.getError(), Toast.LENGTH_LONG).show();
        }
    }
    
    private void setupListeners() {
        btnSave.setOnClickListener(v -> {
            String text = etNoteContent.getText().toString();
            viewModel.saveNote(text);
        });
        
        btnClear.setOnClickListener(v -> viewModel.clearNote());
    }
}

