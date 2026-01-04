package pl.edu.pk.securenotepad.data.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

import pl.edu.pk.securenotepad.data.model.NoteData;

/**
 * NoteDatabase - SQLite database helper dla metadanych notatek.
 *
 * Tabela notes:
 * - id TEXT PRIMARY KEY (UUID)
 * - title TEXT NOT NULL
 * - created_at INTEGER NOT NULL (timestamp)
 * - updated_at INTEGER NOT NULL (timestamp)
 * - encrypted_file_path TEXT NOT NULL (ścieżka względna)
 *
 * Zaszyfrowana treść notatki jest przechowywana w osobnych plikach .enc
 */
public class NoteDatabase extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "secure_notes.db";
    private static final int DATABASE_VERSION = 1;

    // Tabela notes
    private static final String TABLE_NOTES = "notes";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_TITLE = "title";
    private static final String COLUMN_CREATED_AT = "created_at";
    private static final String COLUMN_UPDATED_AT = "updated_at";
    private static final String COLUMN_FILE_PATH = "encrypted_file_path";

    // CREATE TABLE statement
    private static final String CREATE_NOTES_TABLE =
            "CREATE TABLE " + TABLE_NOTES + " (" +
            COLUMN_ID + " TEXT PRIMARY KEY, " +
            COLUMN_TITLE + " TEXT NOT NULL, " +
            COLUMN_CREATED_AT + " INTEGER NOT NULL, " +
            COLUMN_UPDATED_AT + " INTEGER NOT NULL, " +
            COLUMN_FILE_PATH + " TEXT NOT NULL" +
            ")";

    public NoteDatabase(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_NOTES_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // W przyszłości: migracje między wersjami
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NOTES);
        onCreate(db);
    }

    // ========== CRUD Operations ==========

    /**
     * Wstawia nową notatkę do bazy danych.
     *
     * @param note Notatka do wstawienia
     * @return Row ID lub -1 w przypadku błędu
     */
    public long insert(@NonNull NoteData note) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COLUMN_ID, note.getId());
        values.put(COLUMN_TITLE, note.getTitle());
        values.put(COLUMN_CREATED_AT, note.getCreatedAt());
        values.put(COLUMN_UPDATED_AT, note.getUpdatedAt());
        values.put(COLUMN_FILE_PATH, "notes/" + note.getId() + ".enc");

        return db.insert(TABLE_NOTES, null, values);
    }

    /**
     * Aktualizuje istniejącą notatkę (title i updated_at).
     *
     * @param note Notatka do aktualizacji
     * @return Liczba zaktualizowanych wierszy
     */
    public int update(@NonNull NoteData note) {
        SQLiteDatabase db = getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, note.getTitle());
        values.put(COLUMN_UPDATED_AT, note.getUpdatedAt());

        return db.update(TABLE_NOTES, values,
                        COLUMN_ID + " = ?",
                        new String[]{note.getId()});
    }

    /**
     * Usuwa notatkę z bazy danych.
     * UWAGA: Nie usuwa pliku .enc - to robi NoteRepository.
     *
     * @param id ID notatki do usunięcia
     * @return Liczba usuniętych wierszy
     */
    public int delete(String id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_NOTES, COLUMN_ID + " = ?", new String[]{id});
    }

    /**
     * Pobiera wszystkie notatki posortowane po updated_at DESC (najnowsze pierwsze).
     *
     * @return Lista metadanych notatek (bez content)
     */
    public List<NoteData> getAll() {
        List<NoteData> notes = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
            TABLE_NOTES,
            null, // wszystkie kolumny
            null, // bez WHERE
            null,
            null,
            null,
            COLUMN_UPDATED_AT + " DESC" // sortowanie po updated_at malejąco
        );

        if (cursor.moveToFirst()) {
            do {
                NoteData note = cursorToNoteData(cursor);
                notes.add(note);
            } while (cursor.moveToNext());
        }

        cursor.close();
        return notes;
    }

    /**
     * Pobiera pojedynczą notatkę po ID.
     *
     * @param id ID notatki
     * @return NoteData lub null jeśli nie znaleziono
     */
    public NoteData getById(String id) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
            TABLE_NOTES,
            null,
            COLUMN_ID + " = ?",
            new String[]{id},
            null,
            null,
            null
        );

        NoteData note = null;
        if (cursor.moveToFirst()) {
            note = cursorToNoteData(cursor);
        }

        cursor.close();
        return note;
    }

    /**
     * Sprawdza czy notatka o danym ID istnieje.
     *
     * @param id ID notatki
     * @return true jeśli istnieje
     */
    public boolean exists(String id) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
            TABLE_NOTES,
            new String[]{COLUMN_ID},
            COLUMN_ID + " = ?",
            new String[]{id},
            null,
            null,
            null
        );

        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    /**
     * Pobiera liczbę notatek w bazie.
     *
     * @return Liczba notatek
     */
    public int getCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_NOTES, null);

        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }

        cursor.close();
        return count;
    }

    /**
     * Usuwa wszystkie notatki z bazy.
     * UWAGA: Nie usuwa plików .enc - to robi NoteRepository.
     *
     * @return Liczba usuniętych wierszy
     */
    public int deleteAll() {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE_NOTES, null, null);
    }

    /**
     * Konwertuje Cursor → NoteData.
     * UWAGA: Nie ładuje content (jest w pliku .enc).
     */
    private NoteData cursorToNoteData(Cursor cursor) {
        String id = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ID));
        String title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE));
        long createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_CREATED_AT));
        long updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_UPDATED_AT));

        // Content jest pusty - będzie załadowany później z pliku .enc
        return new NoteData(id, title, "", createdAt, updatedAt);
    }

    /**
     * Pobiera ścieżkę do pliku .enc dla danej notatki.
     *
     * @param id ID notatki
     * @return Ścieżka względna lub null
     */
    public String getFilePath(String id) {
        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
            TABLE_NOTES,
            new String[]{COLUMN_FILE_PATH},
            COLUMN_ID + " = ?",
            new String[]{id},
            null,
            null,
            null
        );

        String path = null;
        if (cursor.moveToFirst()) {
            path = cursor.getString(0);
        }

        cursor.close();
        return path;
    }
}

