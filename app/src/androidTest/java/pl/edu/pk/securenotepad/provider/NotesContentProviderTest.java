package pl.edu.pk.securenotepad.provider;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

import pl.edu.pk.securenotepad.data.repository.NoteRepository;

/**
 * Testy jednostkowe dla NotesContentProvider.
 *
 * Testowane aspekty:
 * 1. Permission check - czy wymaga uprawnień
 * 2. Authentication flow - czy wymaga biometrii
 * 3. API methods - czy zwracają poprawne dane
 * 4. Security - czy nie da się obejść autoryzacji
 */
@RunWith(AndroidJUnit4.class)
public class NotesContentProviderTest {

    private static final String PROVIDER_URI = "content://pl.edu.pk.securenotepad.provider/notes";

    private Context context;
    private ContentResolver resolver;
    private NoteRepository repository;

    @Before
    public void setUp() throws Exception {
        context = ApplicationProvider.getApplicationContext();
        resolver = context.getContentResolver();
        repository = new NoteRepository(context);
    }

    @After
    public void tearDown() throws Exception {
        // Cleanup - usuń testowe notatki
        try {
            repository.clearAllData();
        } catch (Exception ignored) {}
    }

    // ==================== Authentication Tests ====================

    @Test
    public void authenticate_returnsRequestIdAndAuthIntent() {
        Uri uri = Uri.parse(PROVIDER_URI);

        Bundle result = resolver.call(uri, "authenticate", null, null);

        assertNotNull("Result should not be null", result);
        assertTrue("Should return success", result.getBoolean("success"));
        assertNotNull("Should return requestId", result.getString("requestId"));
        assertNotNull("Should return authIntent", result.getParcelable("authIntent"));
    }

    @Test
    public void authenticate_eachCallReturnsUniqueRequestId() {
        Uri uri = Uri.parse(PROVIDER_URI);

        Bundle result1 = resolver.call(uri, "authenticate", null, null);
        Bundle result2 = resolver.call(uri, "authenticate", null, null);

        String requestId1 = result1.getString("requestId");
        String requestId2 = result2.getString("requestId");

        assertNotEquals("Each call should return unique requestId", requestId1, requestId2);
    }

    // ==================== getNotes Security Tests ====================

    @Test
    public void getNotes_withoutRequestId_fails() {
        Uri uri = Uri.parse(PROVIDER_URI);

        Bundle result = resolver.call(uri, "getNotes", null, null);

        assertNotNull("Result should not be null", result);
        assertFalse("Should fail without requestId", result.getBoolean("success"));
        assertEquals("Missing requestId", result.getString("error"));
    }

    @Test
    public void getNotes_withInvalidRequestId_fails() {
        Uri uri = Uri.parse(PROVIDER_URI);

        Bundle result = resolver.call(uri, "getNotes", "fake-request-id-12345", null);

        assertNotNull("Result should not be null", result);
        assertFalse("Should fail with invalid requestId", result.getBoolean("success"));
        assertEquals("Invalid or expired requestId", result.getString("error"));
    }

    @Test
    public void getNotes_withUnauthenticatedRequestId_fails() {
        Uri uri = Uri.parse(PROVIDER_URI);

        // Pobierz requestId ale nie autoryzuj biometrycznie
        Bundle authResult = resolver.call(uri, "authenticate", null, null);
        String requestId = authResult.getString("requestId");

        // Spróbuj pobrać notatki bez biometrii
        Bundle result = resolver.call(uri, "getNotes", requestId, null);

        assertNotNull("Result should not be null", result);
        assertFalse("Should fail without biometric auth", result.getBoolean("success"));
        assertEquals("Authentication not completed", result.getString("error"));
    }

    // ==================== getNoteById Security Tests ====================

    @Test
    public void getNoteById_withoutRequestId_fails() {
        Uri uri = Uri.parse(PROVIDER_URI);

        Bundle extras = new Bundle();
        extras.putString("noteId", "some-note-id");

        Bundle result = resolver.call(uri, "getNoteById", null, extras);

        assertNotNull("Result should not be null", result);
        assertFalse("Should fail without requestId", result.getBoolean("success"));
        assertEquals("Missing requestId", result.getString("error"));
    }

    @Test
    public void getNoteById_withoutNoteId_fails() {
        Uri uri = Uri.parse(PROVIDER_URI);

        // Pobierz requestId
        Bundle authResult = resolver.call(uri, "authenticate", null, null);
        String requestId = authResult.getString("requestId");

        // Spróbuj pobrać notatkę bez noteId
        Bundle result = resolver.call(uri, "getNoteById", requestId, null);

        assertNotNull("Result should not be null", result);
        assertFalse("Should fail without noteId", result.getBoolean("success"));
        assertEquals("Missing noteId", result.getString("error"));
    }

    @Test
    public void getNoteById_withInvalidRequestId_fails() {
        Uri uri = Uri.parse(PROVIDER_URI);

        Bundle extras = new Bundle();
        extras.putString("noteId", "some-note-id");

        Bundle result = resolver.call(uri, "getNoteById", "fake-request-id", extras);

        assertNotNull("Result should not be null", result);
        assertFalse("Should fail with invalid requestId", result.getBoolean("success"));
    }

    // ==================== checkAuthStatus Tests ====================

    @Test
    public void checkAuthStatus_withValidRequestId_returnsStatus() {
        Uri uri = Uri.parse(PROVIDER_URI);

        // Pobierz requestId
        Bundle authResult = resolver.call(uri, "authenticate", null, null);
        String requestId = authResult.getString("requestId");

        // Sprawdź status (przed biometrią)
        Bundle result = resolver.call(uri, "checkAuthStatus", requestId, null);

        assertNotNull("Result should not be null", result);
        assertTrue("Request should exist", result.getBoolean("exists"));
        assertFalse("Should not be authenticated yet", result.getBoolean("authenticated"));
    }

    @Test
    public void checkAuthStatus_withInvalidRequestId_returnsNotExists() {
        Uri uri = Uri.parse(PROVIDER_URI);

        Bundle result = resolver.call(uri, "checkAuthStatus", "invalid-id", null);

        assertNotNull("Result should not be null", result);
        assertFalse("Request should not exist", result.getBoolean("exists"));
    }

    // ==================== Unknown Method Tests ====================

    @Test
    public void unknownMethod_returnsError() {
        Uri uri = Uri.parse(PROVIDER_URI);

        Bundle result = resolver.call(uri, "unknownMethod", null, null);

        assertNotNull("Result should not be null", result);
        assertFalse("Should fail", result.getBoolean("success"));
        assertTrue("Error should mention unknown method",
                   result.getString("error").contains("Unknown method"));
    }

    // ==================== Integration Tests (with authenticated request) ====================

    /**
     * Test integracyjny - wymaga ręcznego uruchomienia z biometrią.
     * Zakomentowany bo wymaga interakcji użytkownika.
     */
    // @Test
    // public void getNotes_withAuthenticatedRequest_returnsNotes() {
    //     // Ten test wymaga:
    //     // 1. Utworzenia notatki w SecureNotepad
    //     // 2. Ręcznej autoryzacji biometrycznej
    //     // 3. Weryfikacji czy notatki zostały zwrócone
    // }
}

