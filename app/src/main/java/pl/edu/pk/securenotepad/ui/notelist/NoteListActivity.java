package pl.edu.pk.securenotepad.ui.notelist;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import pl.edu.pk.securenotepad.R;
import pl.edu.pk.securenotepad.data.model.NoteData;
import pl.edu.pk.securenotepad.security.SecurityCheckResult;
import pl.edu.pk.securenotepad.security.SecurityChecker;
import pl.edu.pk.securenotepad.ui.main.MainActivity;
import pl.edu.pk.securenotepad.ui.main.MainViewModelFactory;

/**
 * NoteListActivity - ekran główny z listą notatek.
 * Sprint 6: Multi-Note Support
 *
 * To jest nowy LAUNCHER activity - punkt wejścia do aplikacji.
 */
public class NoteListActivity extends AppCompatActivity implements NotesAdapter.OnNoteClickListener {

    private RecyclerView rvNotes;
    private TextView tvEmptyState;
    private ProgressBar progressBar;
    private FloatingActionButton fabAddNote;

    private NoteListViewModel viewModel;
    private NotesAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Security check
        performSecurityCheck();

        // FLAG_SECURE - blokada screenshotów
        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        );

        setContentView(R.layout.activity_note_list);

        initViews();
        initViewModel();
        setupRecyclerView();
        setupListeners();
        setupObservers();

        // Załaduj notatki
        viewModel.loadNotes();
    }

    private void initViews() {
        rvNotes = findViewById(R.id.rv_notes);
        tvEmptyState = findViewById(R.id.tv_empty_state);
        progressBar = findViewById(R.id.progress_bar);
        fabAddNote = findViewById(R.id.fab_add_note);
    }

    private void initViewModel() {
        MainViewModelFactory factory = new MainViewModelFactory(this);
        // Używamy factory dla dostępu do repository
        viewModel = new ViewModelProvider(this, factory).get(NoteListViewModel.class);
    }

    private void setupRecyclerView() {
        adapter = new NotesAdapter(this);
        rvNotes.setLayoutManager(new LinearLayoutManager(this));
        rvNotes.setAdapter(adapter);
    }

    private void setupListeners() {
        fabAddNote.setOnClickListener(v -> createNewNote());
    }

    private void setupObservers() {
        viewModel.getNotes().observe(this, notes -> {
            if (notes != null && !notes.isEmpty()) {
                adapter.setNotes(notes);
                rvNotes.setVisibility(View.VISIBLE);
                tvEmptyState.setVisibility(View.GONE);
            } else {
                rvNotes.setVisibility(View.GONE);
                tvEmptyState.setVisibility(View.VISIBLE);
            }
        });

        viewModel.getLoading().observe(this, isLoading -> {
            progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        });

        viewModel.getError().observe(this, error -> {
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void createNewNote() {
        // Otwórz MainActivity w trybie "nowa notatka" (bez ID)
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("MODE", "NEW");
        startActivity(intent);
    }

    @Override
    public void onNoteClick(NoteData note) {
        // Otwórz MainActivity z ID notatki do edycji
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("NOTE_ID", note.getId());
        startActivity(intent);
    }

    @Override
    public void onNoteLongClick(NoteData note) {
        // Pokaż dialog z opcjami (Usuń)
        new AlertDialog.Builder(this)
            .setTitle(note.getTitle())
            .setItems(new String[]{"Usuń"}, (dialog, which) -> {
                if (which == 0) {
                    confirmDelete(note);
                }
            })
            .show();
    }

    private void confirmDelete(NoteData note) {
        new AlertDialog.Builder(this)
            .setTitle(R.string.delete_note)
            .setMessage("Czy na pewno usunąć \"" + note.getTitle() + "\"?")
            .setPositiveButton("Usuń", (dialog, which) -> {
                viewModel.deleteNote(note.getId());
                Toast.makeText(this, R.string.note_deleted, Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Anuluj", null)
            .show();
    }

    private void performSecurityCheck() {
        SecurityCheckResult result = SecurityChecker.performSecurityCheck(this);
        if (result.isUnsafe()) {
            showSecurityWarningDialog(result);
        }
    }

    private void showSecurityWarningDialog(SecurityCheckResult result) {
        String message = "Twoje urządzenie nie jest bezpieczne bo:\n\n";
        message += result.getThreatsAsString();
        message += "\n\nAplikacja może działać niestabilnie lub być podatna na ataki.";
        message += "\n\nKontynuujesz na własne ryzyko.";

        new AlertDialog.Builder(this)
            .setTitle("⚠️ Ostrzeżenie bezpieczeństwa")
            .setMessage(message)
            .setPositiveButton("Rozumiem ryzyko", null)
            .setCancelable(false)
            .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Odśwież listę po powrocie z edycji notatki
        viewModel.loadNotes();
    }
}

