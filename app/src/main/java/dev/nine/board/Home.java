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
  final Transfer transfer = new Transfer(this);

  @Override
  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (result == RESULT_OK && data != null && data.getData() != null)
      transfer.receive(request, data.getData());
  }

  View grid;
  TextView title, summary, mode;
  ProgressBar overall;
  Dialog dialog;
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
    LinearLayout tools = new LinearLayout(this);
    tools.setGravity(Gravity.CENTER_VERTICAL);
    tools.addView(text("Grid81", 20, mint), new LinearLayout.LayoutParams(0, -2, 1));
    mode = action("Demo", false);
    mode.setPadding(dp(9), 0, dp(9), 0);
    mode.setOnClickListener(
        v -> {
          d.settings.edit().putBoolean("demo", !d.demo).apply();
          reload();
          Tile.refresh(this);
          Toast.makeText(
                  this,
                  d.demo ? "Sample board active on app and widgets" : "Personal board restored",
                  Toast.LENGTH_SHORT)
              .show();
        });
    tools.addView(mode);
    TextView look = action("Widget", false);
    look.setPadding(dp(8), 0, dp(8), 0);
    look.setOnClickListener(v -> appearance());
    tools.addView(look);
    TextView files = action("Files", false);
    files.setMinWidth(dp(48));
    files.setContentDescription("Files, import and export");
    files.setOnClickListener(v -> transfer.menu());
    tools.addView(files);
    root.addView(tools);
    title = text("", 25, Color.WHITE);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    title.setMaxLines(2);
    title.setEllipsize(TextUtils.TruncateAt.END);
    title.setOnClickListener(v -> edit(40));
    root.addView(title);
    summary = text("", 14, muted);
    root.addView(summary);
    overall = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    overall.setMax(1000);
    overall.setProgressTintList(android.content.res.ColorStateList.valueOf(mint));
    overall.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff364047));
    root.addView(overall, new LinearLayout.LayoutParams(-1, dp(14)));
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
                        + "Home screen → Widgets → Grid81. Drag to an empty page and stretch the"
                        + " edges. Tap a cell, then use − or + below the grid. Tap Edit to change"
                        + " details.\n\n"
                        + "Use Files to export before uninstalling. Uninstalling clears the local"
                        + " boards.")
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
    mode.setText(d.demo ? "My board" : "Try demo");
    overall.setProgress((int) Math.round(d.ratio(40) * 1000));
    overall.setContentDescription(d.percent(40) + " overall");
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
    e.setBackground(surface(0xff242a31, 14));
    e.setPadding(dp(14), dp(12), dp(14), dp(12));
    e.setTextColor(Color.WHITE);
    e.setHintTextColor(muted);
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
    b.setMinHeight(dp(46));
    b.setButtonTintList(android.content.res.ColorStateList.valueOf(mint));
    b.setTextColor(0xffe0e7e8);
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

  GradientDrawable surface(int color, int radius) {
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(color);
    bg.setCornerRadius(dp(radius));
    return bg;
  }

  TextView action(String label, boolean primary) {
    TextView button = text(label, 15, primary ? 0xff09261d : mint);
    button.setGravity(Gravity.CENTER);
    button.setTypeface(Typeface.DEFAULT_BOLD);
    button.setMinHeight(dp(48));
    if (primary) button.setBackground(surface(mint, 24));
    return button;
  }

  Dialog sheet(LinearLayout box) {
    Dialog panel = new Dialog(this, android.R.style.Theme_Material_Dialog_NoActionBar);
    panel.requestWindowFeature(Window.FEATURE_NO_TITLE);
    ScrollView body = new ScrollView(this);
    body.addView(box);
    body.setClipToOutline(true);
    body.setBackground(surface(0xff12171c, 26));
    panel.setContentView(body);
    Window window = panel.getWindow();
    window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    window.setGravity(Gravity.BOTTOM);
    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    window.setDimAmount(.68f);
    panel.setCanceledOnTouchOutside(true);
    panel.show();
    window.setLayout(
        Math.min(getResources().getDisplayMetrics().widthPixels, dp(540)),
        WindowManager.LayoutParams.WRAP_CONTENT);
    body.setTranslationY(dp(80));
    body.animate().translationY(0).setDuration(190).start();
    return panel;
  }

  void edit(int k) {
    if (dialog != null) dialog.dismiss();
    boolean head = Board.head(k);
    LinearLayout box = column();
    box.setPadding(dp(22), dp(8), dp(22), dp(10));
    TextView heading =
        text(
            head ? k == 40 ? "Main goal" : "Focus area" : "Task  ·  " + d.name(k / 9 * 9 + 4),
            21,
            Color.WHITE);
    heading.setTypeface(Typeface.DEFAULT_BOLD);
    heading.setPadding(0, dp(12), 0, dp(16));
    box.addView(heading);
    EditText name =
        field(
            d.label[k], head ? k == 40 ? "Your main goal" : "Area name" : "Short task name", false);
    box.addView(name);
    EditText current = field("" + d.count[k], "0", true), goal = field("" + d.goal[k], "1", true);
    if (!head) {
      LinearLayout row = new LinearLayout(this);
      for (int i = 0; i < 2; i++) {
        LinearLayout col = column();
        col.setPadding(i == 0 ? 0 : dp(5), dp(6), i == 0 ? dp(5) : 0, 0);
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
      // Keep the whole slot tappable and draw an exact circle inside it.
      TextView dot =
          new TextView(this) {
            final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(Canvas canvas) {
              fill.setColor(Board.tones[index]);
              float radius = CellFit.radius(getWidth(), getHeight(), dp(30), dp(4));
              canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, radius, fill);
              super.onDraw(canvas);
            }
          };
      dot.setText(j == choice[0] ? "✓" : "");
      dot.setGravity(Gravity.CENTER);
      dot.setTextColor(Color.BLACK);
      dot.setIncludeFontPadding(false);
      dot.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16);
      dot.setContentDescription("Colour " + (index + 1));
      dot.setPadding(0, 0, 0, 0);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1);
      palette.addView(dot, lp);
      dot.setOnClickListener(
          v -> {
            ((TextView) palette.getChildAt(choice[0])).setText("");
            choice[0] = index;
            dot.setText("✓");
          });
    }
    LinearLayout actions = new LinearLayout(this);
    actions.setPadding(0, dp(14), 0, dp(10));
    box.addView(actions);
    TextView clear = action("Clear", false),
        cancel = action("Cancel", false),
        save = action("Save", true);
    clear.setTextColor(0xffffaba4);
    if (!d.label[k].isEmpty()) actions.addView(clear, new LinearLayout.LayoutParams(0, -2, 1));
    actions.addView(cancel, new LinearLayout.LayoutParams(0, -2, 1));
    actions.addView(save, new LinearLayout.LayoutParams(0, -2, 1.3f));
    dialog = sheet(box);
    cancel.setOnClickListener(v -> dialog.dismiss());
    clear.setOnClickListener(
        v ->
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
                      dialog.dismiss();
                    })
                .show());
    save.setOnClickListener(
        v -> {
          String label = name.getText().toString().trim();
          if (label.isEmpty() || label.matches("(?s).*\\p{Cntrl}.*")) {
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

  void appearance() {
    LinearLayout box = column();
    box.setPadding(dp(24), dp(22), dp(24), dp(22));
    box.addView(text("Widget background", 21, Color.WHITE));
    box.addView(
        text(
            "Reveal your wallpaper behind the grid. Text and goal colours stay solid.", 15, muted));
    TextView value = text("", 16, mint);
    box.addView(value);
    SeekBar slider = new SeekBar(this);
    slider.setMax(100);
    slider.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          public void onProgressChanged(SeekBar b, int n, boolean user) {
            value.setText(n + "% transparent");
          }

          public void onStartTrackingTouch(SeekBar b) {}

          public void onStopTrackingTouch(SeekBar b) {}
        });
    slider.setProgress(d.settings.getInt("transparency", 0));
    value.setText(slider.getProgress() + "% transparent");
    box.addView(slider, new LinearLayout.LayoutParams(-1, dp(60)));
    TextView apply = action("Apply to widgets", true);
    box.addView(apply);
    dialog = sheet(box);
    apply.setOnClickListener(
        v -> {
          d.settings.edit().putInt("transparency", slider.getProgress()).apply();
          Tile.refresh(this);
          dialog.dismiss();
        });
  }

  void commit(int k) {
    d.save(k);
    reload();
    Tile.refresh(this);
  }
}
