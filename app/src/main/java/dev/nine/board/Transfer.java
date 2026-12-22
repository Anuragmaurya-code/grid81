package dev.nine.board;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONException;

final class Transfer {
  private final Home h;
  private static final ExecutorService IO = Executors.newSingleThreadExecutor();
  private static final int JSON = 20, CSV = 21, OPEN = 22, DEMO = 10;
  private static final String UNDO = "beforeImport";

  Transfer(Home home) {
    h = home;
  }

  private void message(String s) {
    Toast.makeText(h, s, Toast.LENGTH_LONG).show();
  }

  private LinearLayout panel(String title) {
    if (h.dialog != null) h.dialog.dismiss();
    LinearLayout box = h.column();
    box.setPadding(h.dp(22), h.dp(18), h.dp(22), h.dp(22));
    box.addView(h.text(title, 22, 0xffffffff));
    return box;
  }

  private void button(LinearLayout box, String name, boolean primary, Runnable click) {
    TextView b = h.action(name, primary);
    box.addView(b);
    b.setOnClickListener(
        v -> {
          h.dialog.dismiss();
          click.run();
        });
  }

  private String boardName(boolean demo) {
    return demo ? "Demo board" : "My board";
  }

  void menu() {
    Board b = new Board(h);
    LinearLayout box = panel("Files  ·  " + boardName(b.demo));
    box.addView(
        h.text(
            "Export the active board including targets, progress, colours and display options."
                + " Files are readable by anyone you share them with.",
            15,
            h.muted));
    button(box, "Save JSON backup", true, () -> choose(JSON, b.demo));
    button(box, "Export editable CSV", false, () -> choose(CSV, b.demo));
    box.addView(h.text("Import a Grid81 file. Review the changes before saving.", 15, h.muted));
    button(box, "Import JSON or CSV", true, () -> choose(OPEN, b.demo));
    if (b.prefs.contains(UNDO))
      button(
          box,
          "Restore pre-import board",
          false,
          () -> {
            try {
              preview(BoardFile.parse(b.prefs.getString(UNDO, "")), b.demo, true);
            } catch (Exception ex) {
              message("Could not open the recovery copy.");
            }
          });
    button(box, "Close", false, () -> {});
    h.dialog = h.sheet(box);
  }

  private void choose(int kind, boolean demo) {
    boolean read = kind == OPEN;
    Intent i = new Intent(read ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_CREATE_DOCUMENT);
    i.addCategory(Intent.CATEGORY_OPENABLE);
    i.setType(read ? "*/*" : kind == CSV ? "text/csv" : "application/json");
    if (!read)
      i.putExtra(
          Intent.EXTRA_TITLE,
          "Grid81-"
              + (demo ? "demo-" : "board-")
              + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date())
              + (kind == CSV ? ".csv" : ".json"));
    try {
      h.startActivityForResult(i, kind + (demo ? DEMO : 0));
    } catch (ActivityNotFoundException ex) {
      message("No Android document picker available.");
    }
  }

  private void post(Runnable r) {
    h.runOnUiThread(
        () -> {
          if (!h.isFinishing() && !h.isDestroyed()) r.run();
        });
  }

  void receive(int request, Uri uri) {
    boolean demo = request >= JSON + DEMO;
    int kind = demo ? request - DEMO : request;
    if (kind < JSON || kind > OPEN) return;
    if (!"content".equals(uri.getScheme())) {
      message("Select a file in the Android file picker.");
      return;
    }
    Board snapshot = new Board(h);
    if (snapshot.demo != demo) {
      message("Active board changed. Try again.");
      return;
    }
    ContentResolver resolver = h.getContentResolver();
    IO.execute(
        () -> {
          try {
            if (kind == OPEN) {
              Model m;
              try (InputStream in = resolver.openInputStream(uri)) {
                m = BoardFile.parse(BoardFile.read(in));
              }
              post(() -> preview(m, demo, false));
            } else {
              byte[] content =
                  BoardFile.encode(snapshot, kind == CSV).getBytes(StandardCharsets.UTF_8);
              try (OutputStream out = resolver.openOutputStream(uri, "wt")) {
                if (out == null) throw new IOException();
                out.write(content);
              }
              post(
                  () ->
                      message(
                          boardName(demo)
                              + (kind == CSV ? " exported to CSV." : " backed up to JSON.")));
            }
          } catch (IllegalArgumentException ex) {
            post(
                () ->
                    message(
                        kind == OPEN
                            ? "Import stopped. " + ex.getMessage()
                            : "Could not save the file."));
          } catch (JSONException | StackOverflowError ex) {
            post(() -> message("Invalid Grid81 backup. Board unchanged."));
          } catch (Exception ex) {
            post(
                () ->
                    message(
                        kind == OPEN
                            ? "Cannot read this file. Choose UTF-8 JSON or CSV."
                            : "Could not save. Check storage and try again."));
          }
        });
  }

  private void preview(Model incoming, boolean demo, boolean restore) {
    Board before = new Board(h);
    if (before.demo != demo) {
      message("Active board changed. Try again.");
      return;
    }
    int tasks = 0, conflicts = 0, additions = 0, old = 0;
    StringBuilder detail = new StringBuilder(), changes = new StringBuilder();
    for (int a = 0; a <= 8; a++) {
      int main = BoardFile.key(a, 0);
      String area = incoming.label[main];
      int n = 0;
      for (int s = 0; s <= (a == 0 ? 0 : 8); s++) {
        int k = BoardFile.key(a, s);
        if (!before.label[k].isEmpty()) old++;
        String was = before.label[k], next = incoming.label[k];
        if (!was.isEmpty() || !next.isEmpty()) {
          changes.append(a).append(".").append(s).append("   ");
          if (!was.isEmpty()) changes.append(was).append(" → ");
          changes.append(next.isEmpty() ? "Clear" : next);
          if (!next.isEmpty() && s != 0)
            changes.append("  ").append(incoming.count[k]).append("/").append(incoming.goal[k]);
          changes.append(was.isEmpty() ? "  (+)" : "  (replace only)").append("\n");
        }
        if (incoming.label[k].isEmpty()) continue;
        if (before.label[k].isEmpty()) additions++;
        else conflicts++;
        if (s > 0) {
          tasks++;
          n++;
        }
      }
      if (a > 0 && (n > 0 || !area.isEmpty()))
        detail
            .append("\n")
            .append(a)
            .append("   ")
            .append(area.isEmpty() ? "Unnamed area" : area)
            .append("   ·   ")
            .append(n)
            .append("/8");
    }
    LinearLayout box = panel((restore ? "Restore" : "Import") + "  ·  " + boardName(demo));
    box.addView(
        h.text(
            (incoming.label[40].isEmpty() ? "Untitled goal" : incoming.label[40])
                + "   ·   "
                + tasks
                + " tasks"
                + detail,
            15,
            0xffedf2f4));
    if (changes.length() > 0) {
      TextView expand = h.action("Show cell details", false);
      TextView list = h.text(changes.toString(), 14, h.muted);
      list.setVisibility(android.view.View.GONE);
      expand.setOnClickListener(
          v -> {
            boolean show = list.getVisibility() != android.view.View.VISIBLE;
            list.setVisibility(show ? android.view.View.VISIBLE : android.view.View.GONE);
            expand.setText(show ? "Hide cell details" : "Show cell details");
          });
      box.addView(expand);
      box.addView(list);
    }
    if (!restore) {
      box.addView(
          h.text(
              additions
                  + " empty cells to fill. "
                  + conflicts
                  + " occupied positions will be skipped. Tasks match by position, even if area"
                  + " names differ.",
              15,
              h.muted));
      if (additions > 0)
        button(box, "Fill empty cells", true, () -> apply(before, incoming, false, false));
    }
    box.addView(
        h.text(
            "Replacing overwrites all "
                + old
                + " named cells, including cells missing from the file. One recovery copy is kept.",
            14,
            0xffffb59a));
    button(
        box,
        restore ? "Restore board…" : "Replace entire board…",
        false,
        () ->
            new AlertDialog.Builder(h)
                .setTitle("Replace " + boardName(demo) + "?")
                .setMessage(
                    "All current entries and progress on this board will be replaced. The other"
                        + " board stays unchanged.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                    "Replace", (dialog, id) -> apply(before, incoming, true, restore))
                .show());
    button(box, "Cancel", false, () -> {});
    h.dialog = h.sheet(box);
  }

  private void apply(Board before, Model incoming, boolean replace, boolean restore) {
    Board live = new Board(h);
    try {
      String original = BoardFile.encode(before, false);
      if (live.demo != before.demo || !original.equals(BoardFile.encode(live, false))) {
        message("Board changed. Review the updated preview.");
        preview(incoming, before.demo, restore);
        return;
      }
      Model result = BoardFile.combine(live, incoming, replace);
      SharedPreferences.Editor editor = live.prefs.edit().putString(UNDO, original);
      for (int k = 0; k < 81; k++) {
        BoardFile.copy(result, live, k);
        live.write(editor, k);
      }
      if (live.demo) editor.putBoolean("ready", true);
      editor.apply();
    } catch (JSONException ex) {
      message("Cannot create recovery copy. Board unchanged.");
      return;
    }
    h.reload();
    Tile.refresh(h);
    message("Board saved. Recovery copy available in Files.");
  }
}
