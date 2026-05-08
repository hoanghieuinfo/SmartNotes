package com.example.smartnotes;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class OfflineNoteManager {
    private static final String PREFS_NAME = "SmartNotesOffline";
    private static final String KEY_OFFLINE_NOTES = "offline_notes";

    private final SharedPreferences prefs;

    public OfflineNoteManager(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveNote(Note note) {
        List<Note> notes = getAllNotes();
        boolean updated = false;
        for (int i = 0; i < notes.size(); i++) {
            if (notes.get(i).getId().equals(note.getId())) {
                notes.set(i, note);
                updated = true;
                break;
            }
        }
        if (!updated) {
            notes.add(note);
        }
        persistNotes(notes);
    }

    public void removeNote(String noteId) {
        List<Note> notes = getAllNotes();
        notes.removeIf(n -> n.getId().equals(noteId));
        persistNotes(notes);
    }

    public List<Note> getAllNotes() {
        List<Note> notes = new ArrayList<>();
        String json = prefs.getString(KEY_OFFLINE_NOTES, "[]");
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                notes.add(Note.fromJson(arr.getJSONObject(i)));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return notes;
    }

    public List<Note> getPendingSyncNotes() {
        List<Note> pending = new ArrayList<>();
        for (Note n : getAllNotes()) {
            if (n.isPendingSync()) {
                pending.add(n);
            }
        }
        return pending;
    }

    public void syncPendingNotes(OnSyncCompleteListener listener) {
        List<Note> pending = getPendingSyncNotes();
        if (pending.isEmpty()) {
            if (listener != null) listener.onComplete(0);
            return;
        }

        DatabaseReference dbRef = FirebaseDatabase.getInstance().getReference("notes");
        final int[] remaining = {pending.size()};
        final int[] synced = {0};

        for (Note note : pending) {
            Note firebaseNote = new Note(note.getId(), note.getTitle(), note.getContent(), note.getUpdatedAt());
            dbRef.child(note.getId()).setValue(firebaseNote).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    removeNote(note.getId());
                    synced[0]++;
                }
                remaining[0]--;
                if (remaining[0] == 0 && listener != null) {
                    listener.onComplete(synced[0]);
                }
            });
        }
    }

    private void persistNotes(List<Note> notes) {
        JSONArray arr = new JSONArray();
        for (Note note : notes) {
            try {
                arr.put(note.toJson());
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        prefs.edit().putString(KEY_OFFLINE_NOTES, arr.toString()).apply();
    }

    public interface OnSyncCompleteListener {
        void onComplete(int syncedCount);
    }
}
