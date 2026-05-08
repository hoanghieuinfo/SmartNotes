package com.example.smartnotes;

import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class NoteDetailActivity extends AppCompatActivity {

    private TextInputEditText etTitle;
    private TextInputEditText etContent;
    private MaterialButton btnSave;
    private TextView tvUpdatedAt;
    private TextView tvOfflineWarning;

    private DatabaseReference dbRef;
    private OfflineNoteManager offlineNoteManager;

    private String noteId;
    private boolean isOfflineNote;

    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_detail);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        etTitle = findViewById(R.id.et_title);
        etContent = findViewById(R.id.et_content);
        btnSave = findViewById(R.id.btn_save);
        tvUpdatedAt = findViewById(R.id.tv_updated_at);
        tvOfflineWarning = findViewById(R.id.tv_offline_warning);

        dbRef = FirebaseDatabase.getInstance().getReference("notes");
        offlineNoteManager = new OfflineNoteManager(this);

        noteId = getIntent().getStringExtra(MainActivity.EXTRA_NOTE_ID);
        String title = getIntent().getStringExtra(MainActivity.EXTRA_NOTE_TITLE);
        String content = getIntent().getStringExtra(MainActivity.EXTRA_NOTE_CONTENT);
        long updatedAt = getIntent().getLongExtra(MainActivity.EXTRA_NOTE_UPDATED_AT, 0);
        isOfflineNote = getIntent().getBooleanExtra(MainActivity.EXTRA_NOTE_IS_OFFLINE, false);

        etTitle.setText(title);
        etContent.setText(content);
        tvUpdatedAt.setText(String.format("Cập nhật lần cuối: %s", DATE_FORMAT.format(new Date(updatedAt))));

        if (isOfflineNote) {
            tvOfflineWarning.setVisibility(View.VISIBLE);
        }

        btnSave.setOnClickListener(v -> saveChanges(updatedAt));
    }

    private void saveChanges(long originalUpdatedAt) {
        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
        String content = etContent.getText() != null ? etContent.getText().toString().trim() : "";

        if (title.isEmpty()) {
            etTitle.setError(getString(R.string.title_required));
            etTitle.requestFocus();
            return;
        }

        btnSave.setEnabled(false);
        long now = System.currentTimeMillis();
        Note updatedNote = new Note(noteId, title, content, now);

        if (isNetworkAvailable()) {
            dbRef.child(noteId).setValue(updatedNote).addOnCompleteListener(task -> {
                btnSave.setEnabled(true);
                if (task.isSuccessful()) {
                    offlineNoteManager.removeNote(noteId);
                    Toast.makeText(this, R.string.note_updated, Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    saveOffline(updatedNote);
                }
            });
        } else {
            btnSave.setEnabled(true);
            saveOffline(updatedNote);
        }
    }

    private void saveOffline(Note note) {
        note.setOffline(true);
        note.setPendingSync(true);
        offlineNoteManager.saveNote(note);
        Toast.makeText(this, R.string.note_updated_offline, Toast.LENGTH_SHORT).show();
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
