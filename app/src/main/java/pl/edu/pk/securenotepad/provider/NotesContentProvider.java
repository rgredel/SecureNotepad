package pl.edu.pk.securenotepad.provider;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.UriMatcher;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

import pl.edu.pk.securenotepad.data.model.NoteData;
import pl.edu.pk.securenotepad.data.repository.NoteRepository;

/**
 * Content Provider udostępniający notatki innym aplikacjom.
 *
 * Każdy dostęp wymaga:
 * 1. Uprawnienia pl.edu.pk.securenotepad.READ_NOTES
 * 2. Autoryzacji biometrycznej przez użytkownika
 *
 * URI: content://pl.edu.pk.securenotepad.provider/notes
 *
 * Kolumny:
 * - _id (String) - UUID notatki
 * - title (String) - tytuł
 * - content (String) - odszyfrowana treść
 * - created_at (long) - timestamp utworzenia
 * - updated_at (long) - timestamp modyfikacji
 */
public class NotesContentProvider extends ContentProvider {

    private static final String TAG = "NotesContentProvider";

    public static final String AUTHORITY = "pl.edu.pk.securenotepad.provider";
    public static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/notes");

    public static final String PERMISSION_READ_NOTES = "pl.edu.pk.securenotepad.READ_NOTES";

    // Broadcast actions
    public static final String ACTION_REQUEST_AUTH = "pl.edu.pk.securenotepad.REQUEST_AUTH";
    public static final String ACTION_AUTH_RESULT = "pl.edu.pk.securenotepad.AUTH_RESULT";
    public static final String EXTRA_REQUEST_ID = "request_id";
    public static final String EXTRA_CALLER_PACKAGE = "caller_package";
    public static final String EXTRA_AUTH_SUCCESS = "auth_success";

    // Column names
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_TITLE = "title";
    public static final String COLUMN_CONTENT = "content";
    public static final String COLUMN_CREATED_AT = "created_at";
    public static final String COLUMN_UPDATED_AT = "updated_at";

    private static final int NOTES = 1;
    private static final int NOTE_ID = 2;

    private static final UriMatcher URI_MATCHER = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        URI_MATCHER.addURI(AUTHORITY, "notes", NOTES);
        URI_MATCHER.addURI(AUTHORITY, "notes/*", NOTE_ID);
    }

    private NoteRepository repository;
    private static NotesContentProvider instance;

    // Pending auth requests storage (in-memory)
    private static final java.util.Map<String, PendingAuthRequest> pendingRequests =
        new java.util.concurrent.ConcurrentHashMap<>();

    public static NotesContentProvider getInstance() {
        return instance;
    }

    @Override
    public boolean onCreate() {
        instance = this;
        try {
            repository = new NoteRepository(getContext());
            Log.d(TAG, "NotesContentProvider created successfully");
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Failed to create NoteRepository", e);
            return false;
        }
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection,
                        @Nullable String selection, @Nullable String[] selectionArgs,
                        @Nullable String sortOrder) {

        Log.d(TAG, "query() called from: " + getCallingPackage());

        // Sprawdź uprawnienie
        if (!checkPermission()) {
            Log.w(TAG, "Permission denied for: " + getCallingPackage());
            throw new SecurityException("Missing permission: " + PERMISSION_READ_NOTES);
        }

        // Dla zewnętrznych aplikacji - wymagaj biometrii
        // (Nasze własne pakiety mogą mieć bezpośredni dostęp)
        String callingPackage = getCallingPackage();
        if (callingPackage != null && !callingPackage.equals(getContext().getPackageName())) {
            // Zewnętrzna aplikacja - wymagaj biometrii
            Log.d(TAG, "External access - requiring biometric auth");

            // Zwróć pusty cursor z flagą wymagającą biometrii
            // Klient musi najpierw wywołać call("authenticate", ...)
            Bundle extras = new Bundle();
            extras.putBoolean("requires_auth", true);
            extras.putString("auth_uri", "content://" + AUTHORITY + "/authenticate");

            MatrixCursor cursor = new MatrixCursor(new String[]{COLUMN_ID, COLUMN_TITLE});
            cursor.setExtras(extras);
            return cursor;
        }

        // Wewnętrzny dostęp - wykonaj query
        return performQuery(uri);
    }

    /**
     * Metoda call() do autoryzacji i pobierania danych.
     *
     * Użycie z zewnętrznej aplikacji:
     * 1. call("authenticate", null, null) - uruchamia biometrię, zwraca requestId
     * 2. Po autoryzacji: call("getNotes", requestId, null) - zwraca dane
     */
    @Nullable
    @Override
    public Bundle call(@NonNull String method, @Nullable String arg, @Nullable Bundle extras) {
        Log.d(TAG, "call() method=" + method + " from: " + getCallingPackage());

        Bundle result = new Bundle();

        switch (method) {
            case "authenticate":
                return handleAuthenticate();

            case "getNotes":
                return handleGetNotes(arg);

            case "checkAuthStatus":
                return handleCheckAuthStatus(arg);

            default:
                result.putBoolean("success", false);
                result.putString("error", "Unknown method: " + method);
                return result;
        }
    }

    private Bundle handleAuthenticate() {
        Bundle result = new Bundle();

        if (!checkPermission()) {
            result.putBoolean("success", false);
            result.putString("error", "Missing permission: " + PERMISSION_READ_NOTES);
            return result;
        }

        String callingPackage = getCallingPackage();
        String requestId = java.util.UUID.randomUUID().toString();

        // Zapisz pending request
        PendingAuthRequest request = new PendingAuthRequest(callingPackage, System.currentTimeMillis());
        pendingRequests.put(requestId, request);

        // Wyślij broadcast do MainActivity żeby pokazała BiometricPrompt
        Intent intent = new Intent(ACTION_REQUEST_AUTH);
        intent.setPackage(getContext().getPackageName());
        intent.putExtra(EXTRA_REQUEST_ID, requestId);
        intent.putExtra(EXTRA_CALLER_PACKAGE, callingPackage);
        getContext().sendBroadcast(intent);

        Log.d(TAG, "Authentication requested, requestId=" + requestId);

        result.putBoolean("success", true);
        result.putString("requestId", requestId);
        result.putString("message", "Biometric authentication required. Listen for " + ACTION_AUTH_RESULT);
        return result;
    }

    private Bundle handleGetNotes(String requestId) {
        Bundle result = new Bundle();

        if (requestId == null) {
            result.putBoolean("success", false);
            result.putString("error", "Missing requestId");
            return result;
        }

        PendingAuthRequest request = pendingRequests.get(requestId);

        if (request == null) {
            result.putBoolean("success", false);
            result.putString("error", "Invalid or expired requestId");
            return result;
        }

        if (!request.authenticated) {
            result.putBoolean("success", false);
            result.putString("error", "Authentication not completed");
            return result;
        }

        // Sprawdź czy to ten sam pakiet co prosił o auth
        String callingPackage = getCallingPackage();
        if (!request.callerPackage.equals(callingPackage)) {
            result.putBoolean("success", false);
            result.putString("error", "Package mismatch");
            return result;
        }

        // Usuń z pending (jednorazowy dostęp)
        pendingRequests.remove(requestId);

        try {
            // Pobierz notatki
            List<NoteData> notes = repository.getAllNotes();

            // Konwertuj do formatu Bundle
            String[] ids = new String[notes.size()];
            String[] titles = new String[notes.size()];
            String[] contents = new String[notes.size()];
            long[] createdAts = new long[notes.size()];
            long[] updatedAts = new long[notes.size()];

            for (int i = 0; i < notes.size(); i++) {
                NoteData note = notes.get(i);
                ids[i] = note.getId();
                titles[i] = note.getTitle();
                contents[i] = note.getContent();
                createdAts[i] = note.getCreatedAt();
                updatedAts[i] = note.getUpdatedAt();
            }

            result.putBoolean("success", true);
            result.putInt("count", notes.size());
            result.putStringArray("ids", ids);
            result.putStringArray("titles", titles);
            result.putStringArray("contents", contents);
            result.putLongArray("createdAts", createdAts);
            result.putLongArray("updatedAts", updatedAts);

            Log.d(TAG, "Returned " + notes.size() + " notes to " + callingPackage);

        } catch (Exception e) {
            Log.e(TAG, "Failed to get notes", e);
            result.putBoolean("success", false);
            result.putString("error", "Failed to retrieve notes: " + e.getMessage());
        }

        return result;
    }

    private Bundle handleCheckAuthStatus(String requestId) {
        Bundle result = new Bundle();

        if (requestId == null) {
            result.putBoolean("success", false);
            result.putString("error", "Missing requestId");
            return result;
        }

        PendingAuthRequest request = pendingRequests.get(requestId);

        if (request == null) {
            result.putBoolean("exists", false);
            result.putBoolean("authenticated", false);
        } else {
            result.putBoolean("exists", true);
            result.putBoolean("authenticated", request.authenticated);
        }

        result.putBoolean("success", true);
        return result;
    }

    /**
     * Wywoływane przez MainActivity po pomyślnej autoryzacji biometrycznej.
     */
    public void onAuthenticationSuccess(String requestId) {
        PendingAuthRequest request = pendingRequests.get(requestId);
        if (request != null) {
            request.authenticated = true;
            Log.d(TAG, "Authentication successful for requestId=" + requestId);

            // Wyślij broadcast do klienta
            Intent resultIntent = new Intent(ACTION_AUTH_RESULT);
            resultIntent.putExtra(EXTRA_REQUEST_ID, requestId);
            resultIntent.putExtra(EXTRA_AUTH_SUCCESS, true);
            getContext().sendBroadcast(resultIntent);
        }
    }

    /**
     * Wywoływane przez MainActivity gdy autoryzacja nie powiodła się.
     */
    public void onAuthenticationFailure(String requestId, String reason) {
        pendingRequests.remove(requestId);
        Log.d(TAG, "Authentication failed for requestId=" + requestId + ", reason=" + reason);

        // Wyślij broadcast do klienta
        Intent resultIntent = new Intent(ACTION_AUTH_RESULT);
        resultIntent.putExtra(EXTRA_REQUEST_ID, requestId);
        resultIntent.putExtra(EXTRA_AUTH_SUCCESS, false);
        resultIntent.putExtra("error", reason);
        getContext().sendBroadcast(resultIntent);
    }

    private Cursor performQuery(Uri uri) {
        try {
            List<NoteData> notes;

            switch (URI_MATCHER.match(uri)) {
                case NOTES:
                    notes = repository.getAllNotes();
                    break;

                case NOTE_ID:
                    String noteId = uri.getLastPathSegment();
                    NoteData note = repository.getNote(noteId);
                    notes = note != null ? List.of(note) : List.of();
                    break;

                default:
                    throw new IllegalArgumentException("Unknown URI: " + uri);
            }

            return notesToCursor(notes);

        } catch (Exception e) {
            Log.e(TAG, "Query failed", e);
            throw new RuntimeException("Query failed: " + e.getMessage());
        }
    }

    private Cursor notesToCursor(List<NoteData> notes) {
        String[] columns = {COLUMN_ID, COLUMN_TITLE, COLUMN_CONTENT, COLUMN_CREATED_AT, COLUMN_UPDATED_AT};
        MatrixCursor cursor = new MatrixCursor(columns);

        for (NoteData note : notes) {
            cursor.addRow(new Object[]{
                note.getId(),
                note.getTitle(),
                note.getContent(),
                note.getCreatedAt(),
                note.getUpdatedAt()
            });
        }

        return cursor;
    }

    private boolean checkPermission() {
        Context context = getContext();
        if (context == null) return false;

        int result = context.checkCallingOrSelfPermission(PERMISSION_READ_NOTES);
        return result == PackageManager.PERMISSION_GRANTED;
    }

    // Pozostałe metody Content Provider (insert, update, delete - nie wspierane)

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        switch (URI_MATCHER.match(uri)) {
            case NOTES:
                return "vnd.android.cursor.dir/vnd." + AUTHORITY + ".notes";
            case NOTE_ID:
                return "vnd.android.cursor.item/vnd." + AUTHORITY + ".notes";
            default:
                return null;
        }
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        throw new UnsupportedOperationException("Insert not supported - use SecureNotepad app");
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) {
        throw new UnsupportedOperationException("Delete not supported - use SecureNotepad app");
    }

    @Override
    public int update(@NonNull Uri uri, @Nullable ContentValues values,
                      @Nullable String selection, @Nullable String[] selectionArgs) {
        throw new UnsupportedOperationException("Update not supported - use SecureNotepad app");
    }

    /**
     * Klasa przechowująca informacje o oczekującym żądaniu autoryzacji.
     */
    private static class PendingAuthRequest {
        final String callerPackage;
        final long timestamp;
        volatile boolean authenticated;

        PendingAuthRequest(String callerPackage, long timestamp) {
            this.callerPackage = callerPackage;
            this.timestamp = timestamp;
            this.authenticated = false;
        }
    }
}

