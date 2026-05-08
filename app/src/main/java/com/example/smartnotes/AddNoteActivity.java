package com.example.smartnotes;

import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.UUID;

public class AddNoteActivity extends AppCompatActivity {

    private TextInputEditText etTitle;
    private TextInputEditText etContent;
    private MaterialButton btnSave;

    private DatabaseReference dbRef;
    private OfflineNoteManager offlineNoteManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_note);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        etTitle = findViewById(R.id.et_title);
        etContent = findViewById(R.id.et_content);
        btnSave = findViewById(R.id.btn_save);

        dbRef = FirebaseDatabase.getInstance().getReference("notes");
        offlineNoteManager = new OfflineNoteManager(this);

        btnSave.setOnClickListener(v -> saveNote());
    }

    private void saveNote() {
        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
        String content = etContent.getText() != null ? etContent.getText().toString().trim() : "";

        if (title.isEmpty()) {
            etTitle.setError(getString(R.string.title_required));
            etTitle.requestFocus();
            return;
        }

        btnSave.setEnabled(false);

        String noteId = UUID.randomUUID().toString();
        long now = System.currentTimeMillis();
        Note note = new Note(noteId, title, content, now);

        if (isNetworkAvailable()) {
            dbRef.child(noteId).setValue(note).addOnCompleteListener(task -> {
                btnSave.setEnabled(true);
                if (task.isSuccessful()) {
                    Toast.makeText(this, R.string.note_saved, Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    saveOffline(note);
                }
            });
        } else {
            btnSave.setEnabled(true);
            saveOffline(note);
        }
    }

    private void saveOffline(Note note) {
        note.setOffline(true);
        note.setPendingSync(true);
        offlineNoteManager.saveNote(note);
        Toast.makeText(this, R.string.note_saved_offline, Toast.LENGTH_SHORT).show();
        finish();
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        Network network = cm.getActiveNetwork();
        if (network == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
}
