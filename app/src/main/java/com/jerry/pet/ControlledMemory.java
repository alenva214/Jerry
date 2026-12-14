package com.jerry.pet;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.util.AtomicFile;
import android.widget.EditText;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONException;

/** Explicitly saved, local facts. This class never supplies model or action context. */
final class ControlledMemory {
    private static final String FILE = "jarvis-controlled-memory-v1.json";
    private static AtomicFile file(Context c) { return new AtomicFile(new File(c.getNoBackupFilesDir(), ProfileScope.of(c).storageName(FILE))); }

    private static ArrayList<String> load(Context c) throws IOException, JSONException {
        AtomicFile f = file(c);
        ArrayList<String> items = new ArrayList<>();
        if (!f.getBaseFile().exists() && !new File(f.getBaseFile().getPath() + ".bak").exists()) return items;
        byte[] bytes = f.readFully();
        if (bytes.length > 65536) throw new IOException("Memory too large");
        JSONArray array = new JSONArray(new String(bytes, StandardCharsets.UTF_8));
        if (array.length() > MemoryCommand.CAPACITY) throw new JSONException("Too many items");
        for (int i = 0; i < array.length(); i++) {
            Object item = array.get(i);
            if (!(item instanceof String) || MemoryCommand.clean((String)item) == null)
                throw new JSONException("Invalid item");
            items.add((String)item);
        }
        return items;
    }

    private static void write(Context c, ArrayList<String> items) throws IOException {
        AtomicFile f = file(c);
        FileOutputStream stream = f.startWrite();
        boolean finished = false;
        try {
            stream.write(new JSONArray(items).toString().getBytes(StandardCharsets.UTF_8));
            f.finishWrite(stream);
            finished = true;
        } finally { if (!finished) f.failWrite(stream); }
    }

    static synchronized String answer(Context c, String raw) {
        final boolean saves = MemoryCommand.saves(raw);
        if (!saves && !MemoryCommand.reads(raw)) return null;
        try {
            ArrayList<String> items = load(c);
            if (!saves) {
                if (items.isEmpty()) return "You haven't saved any facts in memory.";
                StringBuilder result = new StringBuilder("Saved facts:");
                for (String item : items) result.append("\n• ").append(item);
                return result.toString();
            }
            String fact = MemoryCommand.fact(raw);
            if (fact == null) return "Say ‘Remember that’ followed by a fact of up to 300 characters.";
            if (items.contains(fact)) return "That fact is already saved.";
            if (items.size() >= MemoryCommand.CAPACITY) return "Memory is full. Forget a fact in Memory before adding another.";
            items.add(fact);
            write(c, items);
            return "Saved on this device. You can edit or forget it in Memory.";
        } catch (IOException | JSONException | SecurityException e) {
            return "I couldn't access local memory. No change was confirmed.";
        }
    }

    static synchronized void show(Activity a) {
        if (a.isFinishing() || a.isDestroyed()) return;
        try {
            ArrayList<String> items = load(a);
            AlertDialog.Builder d = new AlertDialog.Builder(a).setTitle("Memory on this device")
                    .setNegativeButton("Close", null).setPositiveButton("Add fact", (dlg, which) -> edit(a, null));
            if (items.isEmpty()) d.setMessage("Only facts you explicitly save appear here. They aren't shared with the AI or used to control your phone.");
            else d.setItems(items.toArray(new String[0]), (dlg, index) -> edit(a, items.get(index)));
            d.show();
        } catch (IOException | JSONException | SecurityException e) { toast(a, "Couldn't read local memory."); }
    }

    private static void edit(Activity a, String before) {
        EditText field = new EditText(a);
        field.setHint("Fact to remember");
        field.setMaxLines(5);
        field.setText(before);
        AlertDialog.Builder b = new AlertDialog.Builder(a).setTitle(before == null ? "Add a fact" : "Edit saved fact")
                .setView(field).setNegativeButton("Cancel", (d, k) -> show(a)).setPositiveButton("Save", null);
        if (before != null) b.setNeutralButton("Forget", (dialog, which) ->
                new AlertDialog.Builder(a).setTitle("Forget this fact?").setMessage("This removes it from Memory. It won't delete copies in saved chats.")
                .setNegativeButton("Cancel", (d, k) -> show(a))
                .setPositiveButton("Forget", (d, k) -> { toast(a, change(a, before, null)); show(a); }).show());
        AlertDialog dialog = b.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String value = MemoryCommand.clean(field.getText().toString());
            if (value == null) { field.setError("Enter 1–300 characters."); return; }
            String error = change(a, before, value);
            toast(a, error);
            if (error.equals("Saved on this device.")) { dialog.dismiss(); show(a); }
        });
    }

    private static synchronized String change(Context c, String before, String next) {
        try {
            ArrayList<String> items = load(c);
            int index = before == null ? -1 : items.indexOf(before);
            if (before != null && index < 0) return "That fact was already changed.";
            if (next == null) items.remove(index);
            else {
                if (!next.equals(before) && items.contains(next)) return "That fact is already saved.";
                if (before == null && items.size() >= MemoryCommand.CAPACITY) return "Memory is full.";
                if (before == null) items.add(next);
                else items.set(index, next);
            }
            write(c, items);
            return next == null ? "Forgot the fact." : "Saved on this device.";
        } catch (IOException | JSONException | SecurityException e) { return "Couldn't update local memory."; }
    }

    private static void toast(Activity a, String text) { Toast.makeText(a, text, Toast.LENGTH_SHORT).show(); }
}
