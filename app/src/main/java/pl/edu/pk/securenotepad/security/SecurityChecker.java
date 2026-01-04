package pl.edu.pk.securenotepad.security;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/**
 * SecurityChecker - centralna klasa do sprawdzania bezpieczeństwa urządzenia.
 *
 * Wykonuje wszystkie sprawdzenia:
 * - Root detection
 * - Frida detection
 * - Emulator detection (opcjonalnie)
 *
 * Zwraca wynik ze szczegółami wykrytych zagrożeń.
 */
public class SecurityChecker {

    /**
     * Wykonuje pełne sprawdzenie bezpieczeństwa urządzenia.
     *
     * @param context Context aplikacji
     * @return SecurityCheckResult z informacją o zagrożeniach
     */
    public static SecurityCheckResult performSecurityCheck(Context context) {
        List<String> threats = new ArrayList<>();

        // Sprawdź root
        if (RootDetection.isRooted(context)) {
            threats.add("Urządzenie jest zroot'owane (wykryto su binary lub root manager)");
        }

        // Sprawdź Frida
        if (RootDetection.checkFridaRunning()) {
            threats.add("Wykryto frida-server - narzędzie do dynamic instrumentation");
        }

        // Sprawdź emulator (opcjonalnie - tylko ostrzeżenie)
        if (RootDetection.isEmulator()) {
            threats.add("Aplikacja działa w emulatorze (może być używany do analizy)");
        }

        boolean isUnsafe = !threats.isEmpty();
        return new SecurityCheckResult(isUnsafe, threats);
    }

    /**
     * Szybkie sprawdzenie czy urządzenie jest bezpieczne (bez szczegółów).
     *
     * @param context Context aplikacji
     * @return true jeśli urządzenie jest bezpieczne
     */
    public static boolean isSafe(Context context) {
        return !performSecurityCheck(context).isUnsafe();
    }
}

