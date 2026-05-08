package com.example.smartnotes;

import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_NOTE_ID = "note_id";
    public static final String EXTRA_NOTE_TITLE = "note_title";
    public static final String EXTRA_NOTE_CONTENT = "note_content";
    public static final String EXTRA_NOTE_UPDATED_AT = "note_updated_at";
    public static final String EXTRA_NOTE_IS_OFFLINE = "note_is_offline";

    private RecyclerView recyclerView;
    private NoteAdapter adapter;
    private TextView tvEmpty;
    private TextView tvOfflineBanner;

    private DatabaseReference dbRef;
    private ValueEventListener valueEventListener;
    private OfflineNoteManager offlineNoteManager;
    private ConnectivityManager.NetworkCallback networkCallback;

    private final Map<String, Note> firebaseNotes = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        recyclerView = findViewById(R.id.recycler_notes);
        tvEmpty = findViewById(R.id.tv_empty);
        tvOfflineBanner = findViewById(R.id.tv_offline_banner);
        FloatingActionButton fab = findViewById(R.id.fab_add_note);

        offlineNoteManager = new OfflineNoteManager(this);

        adapter = new NoteAdapter(new ArrayList<>(), note -> {
            Intent intent = new Intent(this, NoteDetailActivity.class);
            intent.putExtra(EXTRA_NOTE_ID, note.getId());
            intent.putExtra(EXTRA_NOTE_TITLE, note.getTitle());
            intent.putExtra(EXTRA_NOTE_CONTENT, note.getContent());
            intent.putExtra(EXTRA_NOTE_UPDATED_AT, note.getUpdatedAt());
            intent.putExtra(EXTRA_NOTE_IS_OFFLINE, note.isOffline());
            startActivity(intent);
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        fab.setOnClickListener(v -> startActivity(new Intent(this, AddNoteActivity.class)));

        dbRef = FirebaseDatabase.getInstance().getReference("notes");
        setupFirebaseListener();
        setupNetworkCallback();
    }

    private void setupFirebaseListener() {
        valueEventListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                firebaseNotes.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Note note = child.getValue(Note.class);
                    if (note != null) {
                        note.setId(child.getKey());
                        firebaseNotes.put(note.getId(), note);
                    }
                }
                mergeAndDisplay();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                mergeAndDisplay();
            }
        };
        dbRef.addValueEventListener(valueEventListener);
    }

    private void setupNetworkCallback() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        NetworkRequest request = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();

        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                runOnUiThread(() -> {
                    tvOfflineBanner.setVisibility(View.GONE);
                    syncOfflineNotes();
                });
            }

            @Override
            public void onLost(@NonNull Network network) {
                runOnUiThread(() -> tvOfflineBanner.setVisibility(View.VISIBLE));
            }
        };
        cm.registerNetworkCallback(request, networkCallback);

        if (!isNetworkAvailable()) {
            tvOfflineBanner.setVisibility(View.VISIBLE);
        }
    }

    private void syncOfflineNotes() {
        offlineNoteManager.syncPendingNotes(count -> {
            if (count > 0) {
                runOnUiThread(() -> Toast.makeText(this,
                        getString(R.string.synced_notes, count),
                        Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void mergeAndDisplay() {
        Map<String, Note> merged = new HashMap<>(firebaseNotes);

        for (Note offline : offlineNoteManager.getAllNotes()) {
            if (!merged.containsKey(offline.getId())) {
                merged.put(offline.getId(), offline);
            }
        }

        List<Note> sorted = new ArrayList<>(merged.values());
        sorted.sort(Comparator.comparingLong(Note::getUpdatedAt).reversed());

        adapter.updateNotes(sorted);

        boolean isEmpty = sorted.isEmpty();
        recyclerView.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        tvEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        Network network = cm.getActiveNetwork();
        if (network == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    @Override
    protected void onResume() {
        super.onResume();
        mergeAndDisplay();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (valueEventListener != null) {
            dbRef.removeEventListener(valueEventListener);
        }
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (networkCallback != null) {
            cm.unregisterNetworkCallback(networkCallback);
        }
    }
}
