package pl.edu.pk.securenotepad.ui.notelist;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import pl.edu.pk.securenotepad.R;
import pl.edu.pk.securenotepad.data.model.NoteData;

/**
 * Adapter dla RecyclerView wyświetlającego listę notatek.
 * Sprint 6: Multi-Note Support
 */
public class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.NoteViewHolder> {

    private List<NoteData> notes = new ArrayList<>();
    private OnNoteClickListener listener;

    public interface OnNoteClickListener {
        void onNoteClick(NoteData note);
        void onNoteLongClick(NoteData note);
    }

    public NotesAdapter(OnNoteClickListener listener) {
        this.listener = listener;
    }

    public void setNotes(List<NoteData> notes) {
        this.notes = notes != null ? notes : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        NoteData note = notes.get(position);
        holder.bind(note, listener);
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle;
        TextView tvPreview;
        TextView tvTimestamp;

        public NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_note_title);
            tvPreview = itemView.findViewById(R.id.tv_note_preview);
            tvTimestamp = itemView.findViewById(R.id.tv_note_timestamp);
        }

        public void bind(NoteData note, OnNoteClickListener listener) {
            // Tytuł
            tvTitle.setText(note.getTitle());

            // Podgląd (pierwsze 100 znaków content)
            String preview = note.getContent();
            if (preview.length() > 100) {
                preview = preview.substring(0, 97) + "...";
            }
            tvPreview.setText(preview.isEmpty() ? "(Pusta notatka)" : preview);

            // Timestamp - format relatywny
            tvTimestamp.setText(formatTimestamp(note.getUpdatedAt()));

            // Click listeners
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onNoteClick(note);
                }
            });

            itemView.setOnLongClickListener(v -> {
                if (listener != null) {
                    listener.onNoteLongClick(note);
                }
                return true;
            });
        }

        private String formatTimestamp(long timestamp) {
            long now = System.currentTimeMillis();
            long diff = now - timestamp;

            // Mniej niż 1 minuta
            if (diff < 60_000) {
                return "Teraz";
            }
            // Mniej niż 1 godzina
            if (diff < 3_600_000) {
                int minutes = (int) (diff / 60_000);
                return minutes + " min temu";
            }
            // Mniej niż 24 godziny
            if (diff < 86_400_000) {
                int hours = (int) (diff / 3_600_000);
                return hours + " godz. temu";
            }
            // Mniej niż 7 dni
            if (diff < 604_800_000) {
                int days = (int) (diff / 86_400_000);
                return days + " dni temu";
            }
            // Starsze - pełna data
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            return sdf.format(new Date(timestamp));
        }
    }
}

