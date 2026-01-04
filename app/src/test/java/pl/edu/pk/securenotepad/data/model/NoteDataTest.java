package pl.edu.pk.securenotepad.data.model;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;

/**
 * Testy jednostkowe dla klasy NoteData.
 */
public class NoteDataTest {

    @Test
    public void testDefaultConstructor_createsEmptyNote() {
        NoteData note = new NoteData();

        assertNotNull("Note should not be null", note);
        assertEquals("Content should be empty string", "", note.getContent());
    }

    @Test
    public void testConstructorWithContent_setsContent() {
        String content = "Test note content";
        NoteData note = new NoteData(content);

        assertEquals("Content should match", content, note.getContent());
    }

    @Test
    public void testConstructorWithNull_setsEmptyString() {
        NoteData note = new NoteData(null);

        assertEquals("Null content should be converted to empty string", "", note.getContent());
    }

    @Test
    public void testSetContent_updatesContent() {
        NoteData note = new NoteData();
        String newContent = "Updated content";

        note.setContent(newContent);

        assertEquals("Content should be updated", newContent, note.getContent());
    }

    @Test
    public void testSetContent_withNull_setsEmptyString() {
        NoteData note = new NoteData("Initial content");

        note.setContent(null);

        assertEquals("Null content should be converted to empty string", "", note.getContent());
    }

    @Test
    public void testEquals_sameContent_returnsTrue() {
        NoteData note1 = new NoteData();
        note1.setContent("Same content");
        note1.setTitle("Title");

        NoteData note2 = new NoteData();
        note2.setId(note1.getId()); // Ten sam ID
        note2.setContent("Same content");
        note2.setTitle("Title");

        assertEquals("Notes with same ID should be equal", note1, note2);
    }

    @Test
    public void testEquals_differentContent_returnsFalse() {
        NoteData note1 = new NoteData("Content 1");
        NoteData note2 = new NoteData("Content 2");

        assertNotEquals("Notes with different content should not be equal", note1, note2);
    }

    @Test
    public void testEquals_sameInstance_returnsTrue() {
        NoteData note = new NoteData("Content");

        assertEquals("Same instance should be equal to itself", note, note);
    }

    @Test
    public void testHashCode_sameContent_returnsSameHashCode() {
        NoteData note1 = new NoteData();
        note1.setContent("Same content");
        note1.setTitle("Title");

        NoteData note2 = new NoteData();
        note2.setId(note1.getId()); // Ten sam ID
        note2.setContent("Same content");
        note2.setTitle("Title");

        assertEquals("Notes with same ID should have same hash code",
                     note1.hashCode(), note2.hashCode());
    }

    @Test
    public void testToString_containsContent() {
        String content = "Test content";
        NoteData note = new NoteData();
        note.setContent(content);
        note.setTitle("Test Title");

        String result = note.toString();

        assertNotNull("toString should not return null", result);
        // Sprawdź, czy zawiera kluczowe elementy
        assert result.contains("NoteData{");
        assert result.contains("id=");
        assert result.contains("title='Test Title'");
        assert result.contains("content.length=" + content.length());
    }
}

