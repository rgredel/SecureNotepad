package pl.edu.pk.securenotepad.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import pl.edu.pk.securenotepad.R;
import pl.edu.pk.securenotepad.provider.NotesContentProvider;
import pl.edu.pk.securenotepad.ui.util.BiometricHelper;

/**
 * Activity do obsługi żądań autoryzacji od zewnętrznych aplikacji.
 *
 * Uruchamiana przez Content Provider gdy zewnętrzna aplikacja
 * żąda dostępu do notatek. Pokazuje dialog z prośbą o biometrię.
 */
public class ExternalAuthActivity extends AppCompatActivity {

    public static final String EXTRA_REQUEST_ID = "request_id";
    public static final String EXTRA_CALLER_PACKAGE = "caller_package";

    private String requestId;
    private String callerPackage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_external_auth);

        // Pobierz dane z Intent
        requestId = getIntent().getStringExtra(EXTRA_REQUEST_ID);
        callerPackage = getIntent().getStringExtra(EXTRA_CALLER_PACKAGE);

        if (requestId == null || callerPackage == null) {
            finish();
            return;
        }

        // Od razu pokaż dialog autoryzacji
        showAuthorizationDialog();
    }

    private void showAuthorizationDialog() {
        new MaterialAlertDialogBuilder(this)
            .setTitle(R.string.external_access_title)
            .setMessage(getString(R.string.external_access_message, callerPackage))
            .setPositiveButton(R.string.external_access_authorize, (dialog, which) -> {
                performBiometricAuth();
            })
            .setNegativeButton(R.string.external_access_deny, (dialog, which) -> {
                sendAuthResult(false, "User denied access");
            })
            .setCancelable(false)
            .show();
    }

    private void performBiometricAuth() {
        if (!BiometricHelper.isBiometricAvailable(this)) {
            // Biometria niedostępna - od razu autoryzuj
            sendAuthResult(true, null);
            return;
        }

        BiometricHelper.showBiometricPrompt(this,
            getString(R.string.biometric_title),
            getString(R.string.external_access_title),
            getString(R.string.biometric_description),
            getString(R.string.btn_cancel),
            new BiometricHelper.BiometricCallback() {
                @Override
                public void onAuthenticationSucceeded() {
                    sendAuthResult(true, null);
                }

                @Override
                public void onAuthenticationCancelled() {
                    sendAuthResult(false, "User cancelled");
                }

                @Override
                public void onAuthenticationError(int errorCode, String errorMessage) {
                    sendAuthResult(false, errorMessage);
                }
            }
        );
    }

    private void sendAuthResult(boolean success, String error) {
        // Powiadom provider o wyniku
        NotesContentProvider provider = NotesContentProvider.getInstance();
        if (provider != null) {
            if (success) {
                provider.onAuthenticationSuccess(requestId);
                Toast.makeText(this, "Dostęp autoryzowany", Toast.LENGTH_SHORT).show();
            } else {
                provider.onAuthenticationFailure(requestId, error != null ? error : "Unknown error");
            }
        }

        // Wyślij broadcast do demo aplikacji
        Intent resultIntent = new Intent(NotesContentProvider.ACTION_AUTH_RESULT);
        resultIntent.putExtra(NotesContentProvider.EXTRA_REQUEST_ID, requestId);
        resultIntent.putExtra(NotesContentProvider.EXTRA_AUTH_SUCCESS, success);
        if (error != null) {
            resultIntent.putExtra("error", error);
        }
        sendBroadcast(resultIntent);

        // Zamknij activity
        finish();
    }

    @Override
    public void onBackPressed() {
        // Nie pozwól na wyjście bez decyzji
        sendAuthResult(false, "User cancelled");
    }
}

