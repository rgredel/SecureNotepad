package pl.edu.pk.securenotepad.ui.main;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Testy jednostkowe dla klasy NoteState.
 */
public class NoteStateTest {

    @Test
    public void testInitial_createsEmptyState() {
        NoteState state = NoteState.initial();

        assertNotNull("State should not be null", state);
        assertFalse("Should not be loading", state.isLoading());
        assertNull("Content should be null", state.getNoteContent());
        assertNull("Error should be null", state.getError());
        assertFalse("Should not have error", state.hasError());
        assertFalse("Should not have content", state.hasContent());
    }

    @Test
    public void testLoading_createsLoadingState() {
        NoteState state = NoteState.loading();

        assertTrue("Should be loading", state.isLoading());
        assertNull("Content should be null during loading", state.getNoteContent());
        assertNull("Error should be null during loading", state.getError());
        assertFalse("Should not have error", state.hasError());
        assertFalse("Should not have content", state.hasContent());
    }

    @Test
    public void testSuccess_createsSuccessState() {
        String content = "Test note content";
        NoteState state = NoteState.success(content);

        assertFalse("Should not be loading", state.isLoading());
        assertEquals("Content should match", content, state.getNoteContent());
        assertNull("Error should be null", state.getError());
        assertFalse("Should not have error", state.hasError());
        assertTrue("Should have content", state.hasContent());
    }

    @Test
    public void testSuccess_withEmptyString() {
        String emptyContent = "";
        NoteState state = NoteState.success(emptyContent);

        assertEquals("Empty content should be preserved", emptyContent, state.getNoteContent());
        assertTrue("Should have content (even if empty)", state.hasContent());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSuccess_withNull_throwsException() {
        NoteState.success(null);
    }

    @Test
    public void testError_createsErrorState() {
        String errorMessage = "Failed to load note";
        NoteState state = NoteState.error(errorMessage);

        assertFalse("Should not be loading", state.isLoading());
        assertNull("Content should be null", state.getNoteContent());
        assertEquals("Error message should match", errorMessage, state.getError());
        assertTrue("Should have error", state.hasError());
        assertFalse("Should not have content", state.hasContent());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testError_withNull_throwsException() {
        NoteState.error(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testError_withEmptyString_throwsException() {
        NoteState.error("");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testError_withWhitespace_throwsException() {
        NoteState.error("   ");
    }

    @Test
    public void testErrorWithContent_preservesContent() {
        String errorMessage = "Save failed";
        String preservedContent = "Unsaved changes";

        NoteState state = NoteState.errorWithContent(errorMessage, preservedContent);

        assertFalse("Should not be loading", state.isLoading());
        assertEquals("Content should be preserved", preservedContent, state.getNoteContent());
        assertEquals("Error message should match", errorMessage, state.getError());
        assertTrue("Should have error", state.hasError());
        assertTrue("Should have content", state.hasContent());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testErrorWithContent_withNullError_throwsException() {
        NoteState.errorWithContent(null, "content");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testErrorWithContent_withNullContent_throwsException() {
        NoteState.errorWithContent("error", null);
    }

    @Test
    public void testConstructor_directUse() {
        NoteState state = new NoteState(true, "content", "error");

        assertTrue("Should be loading", state.isLoading());
        assertEquals("Content should match", "content", state.getNoteContent());
        assertEquals("Error should match", "error", state.getError());
    }

    @Test
    public void testEquals_sameState_returnsTrue() {
        NoteState state1 = NoteState.success("Same content");
        NoteState state2 = NoteState.success("Same content");

        assertEquals("Same states should be equal", state1, state2);
    }

    @Test
    public void testEquals_differentContent_returnsFalse() {
        NoteState state1 = NoteState.success("Content 1");
        NoteState state2 = NoteState.success("Content 2");

        assertNotEquals("Different content should not be equal", state1, state2);
    }

    @Test
    public void testEquals_loadingVsInitial_returnsFalse() {
        NoteState loading = NoteState.loading();
        NoteState initial = NoteState.initial();

        assertNotEquals("Loading and initial should not be equal", loading, initial);
    }

    @Test
    public void testEquals_sameInstance_returnsTrue() {
        NoteState state = NoteState.success("content");

        assertEquals("Same instance should be equal to itself", state, state);
    }

    @Test
    public void testHashCode_sameState_returnsSameHashCode() {
        NoteState state1 = NoteState.success("Same content");
        NoteState state2 = NoteState.success("Same content");

        assertEquals("Same states should have same hash code",
                     state1.hashCode(), state2.hashCode());
    }

    @Test
    public void testToString_containsRelevantInfo() {
        NoteState state = NoteState.success("Test content");
        String result = state.toString();

        assertNotNull("toString should not return null", result);
        assertTrue("toString should contain 'NoteState'", result.contains("NoteState"));
        assertTrue("toString should contain 'isLoading'", result.contains("isLoading"));
    }

    @Test
    public void testToString_truncatesLongContent() {
        String longContent = "This is a very long content that should be truncated in toString output";
        NoteState state = NoteState.success(longContent);
        String result = state.toString();

        assertTrue("toString should truncate long content", result.contains("..."));
    }

    @Test
    public void testHasError_returnsTrueWhenError() {
        NoteState state = NoteState.error("Error message");
        assertTrue("hasError should return true", state.hasError());
    }

    @Test
    public void testHasError_returnsFalseWhenNoError() {
        NoteState state = NoteState.success("content");
        assertFalse("hasError should return false", state.hasError());
    }

    @Test
    public void testHasContent_returnsTrueWhenContent() {
        NoteState state = NoteState.success("content");
        assertTrue("hasContent should return true", state.hasContent());
    }

    @Test
    public void testHasContent_returnsFalseWhenNoContent() {
        NoteState state = NoteState.loading();
        assertFalse("hasContent should return false", state.hasContent());
    }

    @Test
    public void testStateTransitions_typicalFlow() {
        // Initial state
        NoteState initial = NoteState.initial();
        assertFalse("Initial: not loading", initial.isLoading());
        assertFalse("Initial: no content", initial.hasContent());
        assertFalse("Initial: no error", initial.hasError());

        // Start loading
        NoteState loading = NoteState.loading();
        assertTrue("Loading: is loading", loading.isLoading());
        assertFalse("Loading: no content", loading.hasContent());

        // Success
        NoteState success = NoteState.success("Loaded content");
        assertFalse("Success: not loading", success.isLoading());
        assertTrue("Success: has content", success.hasContent());
        assertFalse("Success: no error", success.hasError());
    }

    @Test
    public void testStateTransitions_errorScenario() {
        // Loading
        NoteState loading = NoteState.loading();
        assertTrue("Should be loading", loading.isLoading());

        // Error
        NoteState error = NoteState.error("Network error");
        assertFalse("Error: not loading", error.isLoading());
        assertTrue("Error: has error", error.hasError());
        assertFalse("Error: no content", error.hasContent());
    }

    @Test
    public void testStateTransitions_errorWithPreservedContent() {
        // User has unsaved changes
        String unsavedText = "User typed this";

        // Try to save, but error occurs - preserve content
        NoteState errorState = NoteState.errorWithContent("Save failed", unsavedText);

        assertTrue("Should have error", errorState.hasError());
        assertTrue("Should preserve content", errorState.hasContent());
        assertEquals("Content should be preserved", unsavedText, errorState.getNoteContent());
        assertEquals("Error message should be set", "Save failed", errorState.getError());
    }
}

