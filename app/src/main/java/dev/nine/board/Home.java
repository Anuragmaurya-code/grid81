package dev.nine.board;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;

public class Home extends Activity {
  Board d;
  View grid;
  TextView title, summary;
  AlertDialog dialog;
  int mint = 0xff8bebd1, muted = 0xffa6b4ba;

  int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  TextView text(String s, int size, int col) {
    TextView v = new TextView(this);
    v.setText(s);
    v.setTextSize(size);
    v.setTextColor(col);
    v.setPadding(0, dp(5), 0, dp(5));
    return v;
  }

  LinearLayout column() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    return l;
  }

  public void onCreate(Bundle state) {
    super.onCreate(state);
    d = new Board(this);
    LinearLayout root = column();
    root.setBackgroundColor(Color.BLACK);
    root.setOnApplyWindowInsetsListener(
        (view, in) -> {
          view.setPadding(
              dp(10) + in.getSystemWindowInsetLeft(),
              dp(8) + in.getSystemWindowInsetTop(),
              dp(10) + in.getSystemWindowInsetRight(),
              dp(8) + in.getSystemWindowInsetBottom());
          return in;
        });
    root.addView(text("N I N E    /    M A N D A L A R T", 11, mint));
    title = text("", 25, Color.WHITE);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    title.setMaxLines(2);
    title.setEllipsize(TextUtils.TruncateAt.END);
    title.setOnClickListener(v -> edit(40));
    root.addView(title);
    summary = text("", 14, muted);
    root.addView(summary);
    grid =
        new View(this) {
          protected void onDraw(Canvas c) {
            if (getWidth() > 90 && getHeight() > 100) d.draw(c, getWidth(), getHeight(), -1);
          }

          public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_UP) {
              int r = (int) (9 * e.getY() / getHeight()), c = (int) (9 * e.getX() / getWidth());
              if (r >= 0 && r < 9 && c >= 0 && c < 9) edit(Board.key(r * 9 + c));
            }
            return true;
          }
        };
    root.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));
    TextView help = text("Tap a cell to edit     ·     Widget & progress guide  ↗", 14, mint);
    help.setGravity(Gravity.CENTER);
    help.setMinHeight(dp(48));
    help.setOnClickListener(
        v ->
            new AlertDialog.Builder(this)
                .setTitle("Your 9 × 9 board")
                .setMessage(
                    "Start with the gold centre. Name the eight surrounding areas. Each area"
                        + " repeats in its outer block, with space for eight actions. Short names"
                        + " work best.\n\n"
                        + "Set a target of 1 for a checkbox. Other tasks track a count. Areas"
                        + " average their named tasks. Your goal averages areas with tasks. Blank"
                        + " tasks are ignored.\n\n"
                        + "Home screen → Widgets → Nine Goals. Drag to an empty page and stretch"
                        + " the edges. Tap a cell, then use − or + below the grid. Tap Edit to"
                        + " change details.\n\n"
                        + "Data stays on this device. Uninstalling clears it.")
                .setPositiveButton("Got it", null)
                .show());
    root.addView(help);
    setContentView(root);
    handle(getIntent());
  }

  protected void onResume() {
    super.onResume();
    reload();
  }

  void reload() {
    d = new Board(this);
    title.setText(d.label[40].isEmpty() ? "Set your main goal" : d.name(40));
    int all = 0, done = 0;
    for (int i = 0; i < 81; i++)
      if (!Board.head(i) && d.active(i)) {
        all++;
        if (d.ratio(i) == 1) done++;
      }
    summary.setText(
        all == 0
            ? "Start in the centre, then add areas and tasks."
            : d.percent(40) + " overall    /    " + done + " of " + all + " tasks complete");
    grid.invalidate();
  }

  protected void onNewIntent(Intent i) {
    super.onNewIntent(i);
    reload();
    handle(i);
  }

  void handle(Intent i) {
    int k = i.getIntExtra("key", -1);
    if (k >= 0 && k < 81) edit(k);
    i.removeExtra("key");
  }

  EditText field(String value, String hint, boolean number) {
    EditText e = new EditText(this);
    e.setSingleLine(true);
    e.setHint(hint);
    e.setTextSize(17);
    if (number) e.setInputType(InputType.TYPE_CLASS_NUMBER);
    e.setFilters(new InputFilter[] {new InputFilter.LengthFilter(number ? 9 : 40)});
    e.setText(value);
    e.setSelectAllOnFocus(true);
    return e;
  }

  CheckBox option(LinearLayout box, String s, boolean on) {
    CheckBox b = new CheckBox(this);
    b.setText(s);
    b.setChecked(on);
    b.setMinHeight(dp(42));
    box.addView(b);
    return b;
  }

  int number(EditText e) {
    try {
      return Integer.parseInt(e.getText().toString());
    } catch (Exception ignore) {
      return 0;
    }
  }

  void edit(int k) {
    if (dialog != null) dialog.dismiss();
    boolean head = Board.head(k);
    LinearLayout box = column();
    box.setPadding(dp(22), dp(8), dp(22), dp(10));
    ScrollView scroll = new ScrollView(this);
    scroll.addView(box);
    EditText name =
        field(
            d.label[k], head ? k == 40 ? "Your main goal" : "Area name" : "Short task name", false);
    box.addView(name);
    EditText current = field("" + d.count[k], "0", true), goal = field("" + d.goal[k], "1", true);
    if (!head) {
      LinearLayout row = new LinearLayout(this);
      for (int i = 0; i < 2; i++) {
        LinearLayout col = column();
        col.addView(text(i == 0 ? "Current" : "Target", 13, muted));
        col.addView(i == 0 ? current : goal);
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
      }
      box.addView(row);
      CheckBox check = option(box, "Completed", d.count[k] == 1 && d.goal[k] == 1);
      check.setVisibility(d.goal[k] == 1 ? 0 : 8);
      check.setOnClickListener(v -> current.setText(check.isChecked() ? "1" : "0"));
      TextWatcher watch =
          new TextWatcher() {
            public void afterTextChanged(Editable s) {
              check.setVisibility(number(goal) == 1 ? 0 : 8);
              check.setChecked(number(current) == 1);
            }

            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

            public void onTextChanged(CharSequence s, int a, int b, int c) {}
          };
      goal.addTextChangedListener(watch);
      current.addTextChangedListener(watch);
    } else box.addView(text("Progress is calculated automatically.", 13, muted));
    box.addView(text("CELL DISPLAY", 12, mint));
    CheckBox bar = option(box, "Progress bar", (d.flags[k] & 1) != 0),
        pct = option(box, "Percentage", (d.flags[k] & 2) != 0),
        num = head ? null : option(box, "Current / target", (d.flags[k] & 4) != 0);
    box.addView(text(head ? "Cell colour" : "Progress colour", 14, muted));
    LinearLayout palette = new LinearLayout(this);
    box.addView(palette);
    int[] choice = {d.color[k]};
    for (int j = 0; j < 9; j++) {
      final int index = j;
      TextView dot = text(j == choice[0] ? "✓" : "", 16, Color.BLACK);
      dot.setGravity(Gravity.CENTER);
      GradientDrawable bg = new GradientDrawable();
      bg.setShape(GradientDrawable.OVAL);
      bg.setColor(Board.tones[j]);
      dot.setBackground(bg);
      dot.setPadding(0, 0, 0, 0);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(30), 1);
      lp.setMargins(dp(1), dp(4), dp(1), dp(4));
      palette.addView(dot, lp);
      dot.setOnClickListener(
          v -> {
            ((TextView) palette.getChildAt(choice[0])).setText("");
            choice[0] = index;
            dot.setText("✓");
          });
    }
    AlertDialog.Builder builder =
        new AlertDialog.Builder(this)
            .setTitle(
                head ? k == 40 ? "Main goal" : "Focus area" : "Task  ·  " + d.name(k / 9 * 9 + 4))
            .setView(scroll)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null);
    if (!d.label[k].isEmpty())
      builder.setNeutralButton(
          "Clear",
          (v, t) ->
              new AlertDialog.Builder(this)
                  .setMessage(
                      head
                          ? "Clear this name? Tasks will stay."
                          : "Clear this task and its progress?")
                  .setNegativeButton("Cancel", null)
                  .setPositiveButton(
                      "Clear",
                      (a, z) -> {
                        d.label[k] = "";
                        d.count[k] = 0;
                        d.goal[k] = 1;
                        commit(k);
                      })
                  .show());
    dialog = builder.show();
    dialog
        .getButton(-1)
        .setOnClickListener(
            v -> {
              String label = name.getText().toString().trim();
              if (label.isEmpty()) {
                name.setError("Enter a name");
                return;
              }
              if (!head) {
                if (number(goal) < 1) {
                  goal.setError("Minimum 1");
                  return;
                }
                if (number(current) > number(goal)) {
                  current.setError("Above target");
                  return;
                }
                d.count[k] = number(current);
                d.goal[k] = number(goal);
              }
              d.label[k] = label;
              d.color[k] = choice[0];
              d.flags[k] =
                  (bar.isChecked() ? 1 : 0)
                      + (pct.isChecked() ? 2 : 0)
                      + (num != null && num.isChecked() ? 4 : 0);
              commit(k);
              dialog.dismiss();
            });
  }

  void commit(int k) {
    d.save(k);
    reload();
    Tile.refresh(this);
  }
}
