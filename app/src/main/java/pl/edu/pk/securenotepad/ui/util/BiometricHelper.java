package pl.edu.pk.securenotepad.ui.util;

import android.content.Context;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

/**
 * Helper class dla obsługi uwierzytelniania biometrycznego (BiometricPrompt).
 *
 * Wspiera:
 * - Odcisk palca (fingerprint)
 * - Rozpoznawanie twarzy (face recognition)
 * - Iris scan
 * - PIN/Pattern/Password jako fallback
 *
 * Wymaga: androidx.biometric:biometric (już w dependencies)
 */
public class BiometricHelper {

    /**
     * Callback interface dla wyników uwierzytelniania biometrycznego.
     */
    public interface BiometricCallback {
        /**
         * Wywołane gdy uwierzytelnianie zakończyło się sukcesem.
         */
        void onAuthenticationSucceeded();

        /**
         * Wywołane gdy uwierzytelnianie zostało anulowane przez użytkownika.
         */
        void onAuthenticationCancelled();

        /**
         * Wywołane gdy wystąpił błąd podczas uwierzytelniania.
         *
         * @param errorCode Kod błędu (BiometricPrompt.ERROR_*)
         * @param errorMessage Komunikat błędu
         */
        void onAuthenticationError(int errorCode, @NonNull String errorMessage);
    }

    /**
     * Sprawdza czy urządzenie obsługuje uwierzytelnianie biometryczne.
     *
     * @param context Context aplikacji
     * @return true jeśli biometria jest dostępna i skonfigurowana
     */
    public static boolean isBiometricAvailable(@NonNull Context context) {
        BiometricManager biometricManager = BiometricManager.from(context);
        int canAuthenticate = biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        );

        return canAuthenticate == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /**
     * Sprawdza szczegółowy status dostępności biometrii.
     *
     * @param context Context aplikacji
     * @return Kod statusu (BiometricManager.BIOMETRIC_*)
     */
    public static int getBiometricStatus(@NonNull Context context) {
        BiometricManager biometricManager = BiometricManager.from(context);
        return biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        );
    }

    /**
     * Zwraca komunikat użytkownika na podstawie statusu biometrii.
     *
     * @param context Context (dla dostępu do resources)
     * @param status Status z getBiometricStatus()
     * @return Czytelny komunikat dla użytkownika
     */
    public static String getBiometricStatusMessage(@NonNull Context context, int status) {
        switch (status) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                return "Biometria jest dostępna";
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                return "Urządzenie nie ma czujnika biometrycznego";
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                return "Czujnik biometryczny jest niedostępny";
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                return "Brak zarejestrowanych danych biometrycznych. Skonfiguruj w ustawieniach urządzenia.";
            case BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED:
                return "Wymagana aktualizacja bezpieczeństwa";
            case BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED:
                return "Biometria nie jest obsługiwana";
            case BiometricManager.BIOMETRIC_STATUS_UNKNOWN:
                return "Nieznany status biometrii";
            default:
                return "Nieznany błąd biometrii";
        }
    }

    /**
     * Wyświetla dialog uwierzytelniania biometrycznego.
     *
     * @param activity FragmentActivity (wymagane przez BiometricPrompt)
     * @param title Tytuł dialogu
     * @param subtitle Podtytuł dialogu (może być null)
     * @param description Opis/instrukcja (może być null)
     * @param negativeButtonText Tekst przycisku anulowania (np. "Anuluj")
     * @param callback Callback z wynikami uwierzytelniania
     */
    public static void showBiometricPrompt(
            @NonNull FragmentActivity activity,
            @NonNull String title,
            String subtitle,
            String description,
            @NonNull String negativeButtonText,
            @NonNull BiometricCallback callback) {

        // Sprawdź dostępność przed wyświetleniem
        if (!isBiometricAvailable(activity)) {
            int status = getBiometricStatus(activity);
            callback.onAuthenticationError(
                BiometricPrompt.ERROR_HW_NOT_PRESENT,
                getBiometricStatusMessage(activity, status)
            );
            return;
        }

        // Executor dla callback'ów
        java.util.concurrent.Executor executor = ContextCompat.getMainExecutor(activity);

        // Callback dla BiometricPrompt
        BiometricPrompt.AuthenticationCallback authenticationCallback =
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        callback.onAuthenticationSucceeded();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);

                        // ERROR_NEGATIVE_BUTTON oznacza anulowanie przez użytkownika
                        if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                            errorCode == BiometricPrompt.ERROR_USER_CANCELED) {
                            callback.onAuthenticationCancelled();
                        } else {
                            callback.onAuthenticationError(errorCode, errString.toString());
                        }
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        // Failed != Error - użytkownik może próbować ponownie
                        // Nie zgłaszamy callback - BiometricPrompt sam obsługuje UI
                    }
                };

        // Utworzenie BiometricPrompt
        BiometricPrompt biometricPrompt = new BiometricPrompt(
            activity,
            executor,
            authenticationCallback
        );

        // Konfiguracja prompt info
        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setDescription(description)
                .setNegativeButtonText(negativeButtonText)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setConfirmationRequired(true)  // Wymaga potwierdzenia po rozpoznaniu
                .build();

        // Wyświetlenie promptu
        biometricPrompt.authenticate(promptInfo);
    }

    /**
     * Wyświetla dialog uwierzytelniania z domyślnymi tekstami.
     *
     * @param activity FragmentActivity
     * @param callback Callback z wynikami
     */
    public static void showBiometricPrompt(
            @NonNull FragmentActivity activity,
            @NonNull BiometricCallback callback) {

        showBiometricPrompt(
            activity,
            "Uwierzytelnienie wymagane",
            "Potwierdź swoją tożsamość",
            "Użyj odcisku palca, twarzy lub innej metody biometrycznej",
            "Anuluj",
            callback
        );
    }
}

