package com.example.smartnotes;

import org.json.JSONException;
import org.json.JSONObject;

public class Note {
    private String id;
    private String title;
    private String content;
    private long updatedAt;
    private transient boolean isOffline;
    private transient boolean isPendingSync;

    public Note() {}

    public Note(String id, String title, String content, long updatedAt) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.updatedAt = updatedAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public boolean isOffline() { return isOffline; }
    public void setOffline(boolean offline) { isOffline = offline; }

    public boolean isPendingSync() { return isPendingSync; }
    public void setPendingSync(boolean pendingSync) { isPendingSync = pendingSync; }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id != null ? id : "");
        obj.put("title", title != null ? title : "");
        obj.put("content", content != null ? content : "");
        obj.put("updatedAt", updatedAt);
        obj.put("isPendingSync", isPendingSync);
        return obj;
    }

    public static Note fromJson(JSONObject obj) throws JSONException {
        Note note = new Note();
        note.id = obj.optString("id");
        note.title = obj.optString("title");
        note.content = obj.optString("content");
        note.updatedAt = obj.optLong("updatedAt");
        note.isOffline = true;
        note.isPendingSync = obj.optBoolean("isPendingSync", true);
        return note;
    }
}
