package pl.edu.pk.securenotepad.ui.util;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Arrays;

import pl.edu.pk.securenotepad.R;

/**
 * Dialog do wprowadzania hasła dla eksportu/importu notatek.
 *
 * Funkcjonalności:
 * - Walidacja hasła (minimum 4 znaki)
 * - Toggle "Pokaż hasło"
 * - Callback z char[] (bezpieczeństwo - można wyczyścić z pamięci)
 */
public class PasswordDialog extends DialogFragment {

    private static final String ARG_TITLE = "title";
    private static final String ARG_SUBTITLE = "subtitle";
    private static final int MIN_PASSWORD_LENGTH = 4;

    private EditText etPassword;
    private CheckBox cbShowPassword;
    private PasswordCallback callback;

    /**
     * Callback interface dla wyniku wprowadzenia hasła.
     */
    public interface PasswordCallback {
        /**
         * Wywołane gdy użytkownik potwierdził hasło.
         *
         * @param password Hasło jako char[] (pamiętaj o wyczyszczeniu: Arrays.fill(password, '0'))
         */
        void onPasswordEntered(@NonNull char[] password);

        /**
         * Wywołane gdy użytkownik anulował dialog.
         */
        void onPasswordCancelled();
    }

    /**
     * Tworzy nową instancję PasswordDialog.
     *
     * @param title Tytuł dialogu
     * @param subtitle Podtytuł/opis (może być null)
     * @param callback Callback z wynikiem
     * @return Nowa instancja dialogu
     */
    public static PasswordDialog newInstance(String title, String subtitle, PasswordCallback callback) {
        PasswordDialog dialog = new PasswordDialog();
        dialog.callback = callback;

        Bundle args = new Bundle();
        args.putString(ARG_TITLE, title);
        args.putString(ARG_SUBTITLE, subtitle);
        dialog.setArguments(args);

        return dialog;
    }

    /**
     * Tworzy dialog z domyślnymi tekstami.
     */
    public static PasswordDialog newInstance(PasswordCallback callback) {
        return newInstance(null, null, callback);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        Context context = requireContext();

        // Inflacja custom layout
        LayoutInflater inflater = LayoutInflater.from(context);
        View view = inflater.inflate(R.layout.dialog_password, null);

        etPassword = view.findViewById(R.id.et_password);
        cbShowPassword = view.findViewById(R.id.cb_show_password);

        // Toggle show/hide password
        cbShowPassword.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            } else {
                etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            }
            // Przenieś kursor na koniec
            etPassword.setSelection(etPassword.getText().length());
        });

        // Pobierz argumenty
        String title = getArguments() != null ? getArguments().getString(ARG_TITLE) : null;
        String subtitle = getArguments() != null ? getArguments().getString(ARG_SUBTITLE) : null;

        if (title == null) {
            title = getString(R.string.dialog_password_title);
        }
        if (subtitle == null) {
            subtitle = getString(R.string.dialog_password_subtitle);
        }

        // Budowanie dialogu
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
        builder.setTitle(title)
               .setMessage(subtitle)
               .setView(view)
               .setPositiveButton(R.string.btn_confirm, null) // Ustawimy listener później
               .setNegativeButton(R.string.btn_cancel, (dialog, which) -> {
                   if (callback != null) {
                       callback.onPasswordCancelled();
                   }
               });

        AlertDialog dialog = builder.create();

        // Override positive button aby walidować przed zamknięciem
        dialog.setOnShowListener(dialogInterface -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String password = etPassword.getText().toString();

                // Walidacja
                if (password.length() < MIN_PASSWORD_LENGTH) {
                    etPassword.setError(getString(R.string.error_password_too_short));
                    return;
                }

                // Konwersja String → char[] (bezpieczniejsze)
                char[] passwordChars = password.toCharArray();

                if (callback != null) {
                    callback.onPasswordEntered(passwordChars);
                }

                // Wyczyść EditText
                etPassword.setText("");
                dialog.dismiss();
            });
        });

        return dialog;
    }

    @Override
    public void onCancel(@NonNull android.content.DialogInterface dialog) {
        super.onCancel(dialog);
        if (callback != null) {
            callback.onPasswordCancelled();
        }
    }

    /**
     * Helper method: czyści hasło z pamięci.
     * Wywołaj po użyciu hasła.
     *
     * @param password Hasło do wyczyszczenia
     */
    public static void clearPassword(char[] password) {
        if (password != null) {
            Arrays.fill(password, '0');
        }
    }
}

