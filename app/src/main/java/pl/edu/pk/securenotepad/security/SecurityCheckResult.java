package pl.edu.pk.securenotepad.security;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Wynik sprawdzenia bezpieczeństwa urządzenia.
 */
public class SecurityCheckResult {

    private final boolean unsafe;
    private final List<String> threats;

    public SecurityCheckResult(boolean unsafe, List<String> threats) {
        this.unsafe = unsafe;
        this.threats = new ArrayList<>(threats);
    }

    /**
     * @return true jeśli wykryto zagrożenia bezpieczeństwa
     */
    public boolean isUnsafe() {
        return unsafe;
    }

    /**
     * @return lista wykrytych zagrożeń (opisy dla użytkownika)
     */
    public List<String> getThreats() {
        return Collections.unmodifiableList(threats);
    }

    /**
     * @return sformatowany tekst z listą zagrożeń
     */
    public String getThreatsAsString() {
        if (threats.isEmpty()) {
            return "Brak wykrytych zagrożeń";
        }

        StringBuilder sb = new StringBuilder();
        for (String threat : threats) {
            sb.append("• ").append(threat).append("\n");
        }
        return sb.toString().trim();
    }
}

