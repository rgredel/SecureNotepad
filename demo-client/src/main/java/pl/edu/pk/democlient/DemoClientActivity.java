package pl.edu.pk.democlient;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

/**
 * Demo aplikacja pokazująca jak korzystać z Content Provider SecureNotepad.
 *
 * Ta aplikacja jest całkowicie niezależna od głównej aplikacji SecureNotepad.
 * Komunikuje się z nią wyłącznie przez Content Provider API.
 *
 * Przepływ:
 * 1. Użytkownik klika "Pobierz listę notatek"
 * 2. Aplikacja woła call("authenticate") na Content Provider
 * 3. SecureNotepad pokazuje dialog biometryczny użytkownikowi
 * 4. Po autoryzacji, ta aplikacja otrzymuje broadcast
 * 5. Aplikacja woła call("getNotes", requestId) żeby pobrać listę
 * 6. Użytkownik wybiera notatkę ze Spinner
 * 7. Aplikacja woła call("getNoteById", requestId, {noteId}) żeby pobrać treść
 */
public class DemoClientActivity extends AppCompatActivity {

    private static final String PROVIDER_URI = "content://pl.edu.pk.securenotepad.provider/notes";
    private static final String ACTION_AUTH_RESULT = "pl.edu.pk.securenotepad.AUTH_RESULT";
    private static final String PERMISSION_READ_NOTES = "pl.edu.pk.securenotepad.READ_NOTES";

    private TextView tvStatus;
    private TextView tvNotes;
    private TextView tvSelectNote;
    private Button btnFetchNotes;
    private Button btnFetchContent;
    private Spinner spinnerNotes;
    private ProgressBar progressBar;

    private String pendingRequestId;
    private BroadcastReceiver authResultReceiver;
    private ActivityResultLauncher<String> permissionLauncher;

    // Lista notatek (ID -> tytuł)
    private List<NoteItem> notesList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_demo_client);

        initPermissionLauncher();
        initViews();
        setupListeners();
        registerAuthResultReceiver();
    }

    // Klasa pomocnicza do przechowywania ID i tytułu notatki
    private static class NoteItem {
        String id;
        String title;

        NoteItem(String id, String title) {
            this.id = id;
            this.title = title;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    private void initPermissionLauncher() {
        permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            isGranted -> {
                if (isGranted) {
                    tvStatus.setText("Uprawnienie przyznane! Kliknij przycisk.");
                    performFetchNotes();
                } else {
                    showError("Uprawnienie READ_NOTES zostało odrzucone.\n\n" +
                             "Aplikacja potrzebuje tego uprawnienia aby pobrać notatki z SecureNotepad.");
                }
            }
        );
    }

    private void initViews() {
        tvStatus = findViewById(R.id.tv_status);
        tvNotes = findViewById(R.id.tv_notes);
        tvSelectNote = findViewById(R.id.tv_select_note);
        btnFetchNotes = findViewById(R.id.btn_fetch_notes);
        btnFetchContent = findViewById(R.id.btn_fetch_content);
        spinnerNotes = findViewById(R.id.spinner_notes);
        progressBar = findViewById(R.id.progress_bar);

        tvStatus.setText("Gotowy do pobrania notatek z SecureNotepad");
    }

    private void setupListeners() {
        btnFetchNotes.setOnClickListener(v -> fetchNotes());
        btnFetchContent.setOnClickListener(v -> fetchNoteContent());
    }

    private void showNoteSelector(boolean show) {
        int visibility = show ? View.VISIBLE : View.GONE;
        tvSelectNote.setVisibility(visibility);
        spinnerNotes.setVisibility(visibility);
        btnFetchContent.setVisibility(visibility);
    }

    private void registerAuthResultReceiver() {
        authResultReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String requestId = intent.getStringExtra("request_id");
                boolean success = intent.getBooleanExtra("auth_success", false);

                if (requestId != null && requestId.equals(pendingRequestId)) {
                    if (success) {
                        onAuthenticationSuccess(requestId);
                    } else {
                        String error = intent.getStringExtra("error");
                        onAuthenticationFailure(error);
                    }
                }
            }
        };

        IntentFilter filter = new IntentFilter(ACTION_AUTH_RESULT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(authResultReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(authResultReceiver, filter);
        }
    }

    private void fetchNotes() {
        // Sprawdź uprawnienie
        if (ContextCompat.checkSelfPermission(this, PERMISSION_READ_NOTES)
                != PackageManager.PERMISSION_GRANTED) {
            tvStatus.setText("Żądanie uprawnienia READ_NOTES...");
            permissionLauncher.launch(PERMISSION_READ_NOTES);
            return;
        }

        performFetchNotes();
    }

    private void performFetchNotes() {
        setLoading(true);
        tvStatus.setText("Żądanie autoryzacji...");
        tvNotes.setText("");

        try {
            ContentResolver resolver = getContentResolver();
            Uri uri = Uri.parse(PROVIDER_URI);

            // Krok 1: Zainicjuj autoryzację
            Bundle authResult = resolver.call(uri, "authenticate", null, null);

            if (authResult == null) {
                showError("Brak odpowiedzi od SecureNotepad. Czy aplikacja jest zainstalowana?");
                return;
            }

            boolean success = authResult.getBoolean("success", false);

            if (!success) {
                String error = authResult.getString("error", "Nieznany błąd");
                showError("Błąd autoryzacji: " + error);
                return;
            }

            // Zapisz requestId
            pendingRequestId = authResult.getString("requestId");

            // Uruchom Activity autoryzacji (Intent zwrócony przez ContentProvider)
            Intent authIntent = authResult.getParcelable("authIntent");
            if (authIntent != null) {
                tvStatus.setText("Otwieranie ekranu autoryzacji...");
                startActivity(authIntent);
            } else {
                tvStatus.setText("Oczekiwanie na autoryzację biometryczną...\n\n" +
                               "Przejdź do SecureNotepad i autoryzuj dostęp.");
            }

        } catch (SecurityException e) {
            showError("Brak uprawnień: " + e.getMessage() +
                     "\n\nUpewnij się, że udzieliłeś uprawnienia READ_NOTES");
        } catch (Exception e) {
            showError("Błąd: " + e.getMessage());
        }
    }

    private void onAuthenticationSuccess(String requestId) {
        tvStatus.setText("Autoryzacja pomyślna! Pobieranie notatek...");

        try {
            ContentResolver resolver = getContentResolver();
            Uri uri = Uri.parse(PROVIDER_URI);

            // Krok 2: Pobierz notatki (po pomyślnej autoryzacji)
            Bundle notesResult = resolver.call(uri, "getNotes", requestId, null);

            if (notesResult == null) {
                showError("Brak odpowiedzi przy pobieraniu notatek");
                return;
            }

            boolean success = notesResult.getBoolean("success", false);

            if (!success) {
                String error = notesResult.getString("error", "Nieznany błąd");
                showError("Błąd pobierania: " + error);
                return;
            }

            // Wyświetl notatki
            displayNotes(notesResult);

        } catch (Exception e) {
            showError("Błąd pobierania notatek: " + e.getMessage());
        }
    }

    private void onAuthenticationFailure(String reason) {
        setLoading(false);
        pendingRequestId = null;
        showNoteSelector(false);
        tvStatus.setText("Autoryzacja odrzucona");
        showError("Użytkownik odmówił dostępu: " + reason);
    }

    private void displayNotes(Bundle notesResult) {
        setLoading(false);
        // NIE czyścimy pendingRequestId - potrzebujemy go do getNoteById

        int count = notesResult.getInt("count", 0);

        if (count == 0) {
            tvStatus.setText("Pobrano 0 notatek");
            tvNotes.setText("Brak notatek w SecureNotepad.");
            showNoteSelector(false);
            return;
        }

        String[] ids = notesResult.getStringArray("ids");
        String[] titles = notesResult.getStringArray("titles");
        long[] createdAts = notesResult.getLongArray("createdAts");

        // Zapisz listę notatek
        notesList.clear();
        for (int i = 0; i < count; i++) {
            notesList.add(new NoteItem(ids[i], titles[i]));
        }

        // Wypełnij spinner
        ArrayAdapter<NoteItem> adapter = new ArrayAdapter<>(
            this, android.R.layout.simple_spinner_item, notesList);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerNotes.setAdapter(adapter);

        // Pokaż selector
        showNoteSelector(true);

        // Wyświetl podsumowanie
        StringBuilder sb = new StringBuilder();
        sb.append("=== LISTA NOTATEK (").append(count).append(") ===\n\n");

        for (int i = 0; i < count; i++) {
            sb.append("📝 ").append(titles[i]).append("\n");
            sb.append("   ID: ").append(ids[i]).append("\n");
            if (createdAts != null) {
                sb.append("   Utworzono: ").append(new java.util.Date(createdAts[i])).append("\n");
            }
            sb.append("\n");
        }

        sb.append("─────────────────────\n");
        sb.append("Wybierz notatkę powyżej i kliknij\n\"Pobierz treść\" aby zobaczyć zawartość.");

        tvStatus.setText("✅ Pobrano " + count + " notatek - wybierz jedną");
        tvNotes.setText(sb.toString());

        Toast.makeText(this, "Pobrano " + count + " notatek!", Toast.LENGTH_SHORT).show();
    }

    private void fetchNoteContent() {
        if (pendingRequestId == null) {
            showError("Najpierw pobierz listę notatek");
            return;
        }

        NoteItem selectedNote = (NoteItem) spinnerNotes.getSelectedItem();
        if (selectedNote == null) {
            showError("Wybierz notatkę");
            return;
        }

        setLoading(true);
        tvStatus.setText("Pobieranie treści notatki...");

        try {
            ContentResolver resolver = getContentResolver();
            Uri uri = Uri.parse(PROVIDER_URI);

            // Przygotuj extras z noteId
            Bundle extras = new Bundle();
            extras.putString("noteId", selectedNote.id);

            // Pobierz pełną notatkę
            Bundle noteResult = resolver.call(uri, "getNoteById", pendingRequestId, extras);

            if (noteResult == null) {
                showError("Brak odpowiedzi przy pobieraniu notatki");
                return;
            }

            boolean success = noteResult.getBoolean("success", false);

            if (!success) {
                String error = noteResult.getString("error", "Nieznany błąd");
                showError("Błąd pobierania: " + error);
                return;
            }

            // Wyświetl notatkę
            displaySingleNote(noteResult);

        } catch (Exception e) {
            showError("Błąd pobierania notatki: " + e.getMessage());
        }
    }

    private void displaySingleNote(Bundle noteResult) {
        setLoading(false);

        String id = noteResult.getString("id");
        String title = noteResult.getString("title");
        String content = noteResult.getString("content");
        long createdAt = noteResult.getLong("createdAt");
        long updatedAt = noteResult.getLong("updatedAt");

        StringBuilder sb = new StringBuilder();
        sb.append("=== NOTATKA ===\n\n");
        sb.append("📝 ").append(title).append("\n");
        sb.append("═══════════════════════════════\n\n");
        sb.append(content).append("\n\n");
        sb.append("───────────────────────────────\n");
        sb.append("ID: ").append(id).append("\n");
        sb.append("Utworzono: ").append(new java.util.Date(createdAt)).append("\n");
        sb.append("Zmodyfikowano: ").append(new java.util.Date(updatedAt)).append("\n");

        tvStatus.setText("✅ Pobrano notatkę: " + title);
        tvNotes.setText(sb.toString());

        Toast.makeText(this, "Pobrano treść notatki!", Toast.LENGTH_SHORT).show();
    }

    private void showError(String message) {
        setLoading(false);
        tvStatus.setText("❌ Błąd");
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        tvNotes.setText("Błąd:\n" + message);
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnFetchNotes.setEnabled(!loading);
        btnFetchContent.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (authResultReceiver != null) {
            unregisterReceiver(authResultReceiver);
        }
    }
}

