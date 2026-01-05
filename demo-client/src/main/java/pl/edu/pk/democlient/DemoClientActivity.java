package pl.edu.pk.democlient;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Demo aplikacja pokazująca jak korzystać z Content Provider SecureNotepad.
 *
 * Ta aplikacja jest całkowicie niezależna od głównej aplikacji SecureNotepad.
 * Komunikuje się z nią wyłącznie przez Content Provider API.
 *
 * Przepływ:
 * 1. Użytkownik klika "Pobierz notatki"
 * 2. Aplikacja woła call("authenticate") na Content Provider
 * 3. SecureNotepad pokazuje dialog biometryczny użytkownikowi
 * 4. Po autoryzacji, ta aplikacja otrzymuje broadcast
 * 5. Aplikacja woła call("getNotes", requestId) żeby pobrać dane
 */
public class DemoClientActivity extends AppCompatActivity {

    private static final String PROVIDER_URI = "content://pl.edu.pk.securenotepad.provider/notes";
    private static final String ACTION_AUTH_RESULT = "pl.edu.pk.securenotepad.AUTH_RESULT";

    private TextView tvStatus;
    private TextView tvNotes;
    private Button btnFetchNotes;
    private ProgressBar progressBar;

    private String pendingRequestId;
    private BroadcastReceiver authResultReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_demo_client);

        initViews();
        setupListeners();
        registerAuthResultReceiver();
    }

    private void initViews() {
        tvStatus = findViewById(R.id.tv_status);
        tvNotes = findViewById(R.id.tv_notes);
        btnFetchNotes = findViewById(R.id.btn_fetch_notes);
        progressBar = findViewById(R.id.progress_bar);

        tvStatus.setText("Gotowy do pobrania notatek z SecureNotepad");
    }

    private void setupListeners() {
        btnFetchNotes.setOnClickListener(v -> fetchNotes());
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

            // Zapisz requestId i czekaj na broadcast z wynikiem biometrii
            pendingRequestId = authResult.getString("requestId");
            tvStatus.setText("Oczekiwanie na autoryzację biometryczną...\n\n" +
                           "Przejdź do SecureNotepad i autoryzuj dostęp.");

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
        tvStatus.setText("Autoryzacja odrzucona");
        showError("Użytkownik odmówił dostępu: " + reason);
    }

    private void displayNotes(Bundle notesResult) {
        setLoading(false);
        pendingRequestId = null;

        int count = notesResult.getInt("count", 0);

        if (count == 0) {
            tvStatus.setText("Pobrano 0 notatek");
            tvNotes.setText("Brak notatek w SecureNotepad.");
            return;
        }

        String[] ids = notesResult.getStringArray("ids");
        String[] titles = notesResult.getStringArray("titles");
        String[] contents = notesResult.getStringArray("contents");
        long[] createdAts = notesResult.getLongArray("createdAts");

        StringBuilder sb = new StringBuilder();
        sb.append("=== NOTATKI Z SECURENOTEPAD ===\n\n");

        for (int i = 0; i < count; i++) {
            sb.append("📝 ").append(titles[i]).append("\n");
            sb.append("─────────────────────\n");
            sb.append(contents[i]).append("\n");
            sb.append("ID: ").append(ids[i]).append("\n");
            if (createdAts != null) {
                sb.append("Utworzono: ").append(new java.util.Date(createdAts[i])).append("\n");
            }
            sb.append("\n");
        }

        tvStatus.setText("✅ Pobrano " + count + " notatek");
        tvNotes.setText(sb.toString());

        Toast.makeText(this, "Pobrano " + count + " notatek!", Toast.LENGTH_SHORT).show();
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
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (authResultReceiver != null) {
            unregisterReceiver(authResultReceiver);
        }
    }
}

