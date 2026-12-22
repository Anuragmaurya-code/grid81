package dev.nine.board;

import android.content.*;
import android.graphics.*;
import android.text.*;

class Board extends Model {
  static final int[] tones = {
    0xff8bebd1,
    0xffa7baff,
    0xffffb59a,
    0xffc6e77e,
    0xffffdf91,
    0xffd5b2ff,
    0xff84d7ff,
    0xffffaaca,
    0xffffcd82
  };
  SharedPreferences prefs;

  SharedPreferences settings;
  boolean demo;

  Board(Context c) {
    settings = c.getSharedPreferences("display", 0);
    demo = settings.getBoolean("demo", false);
    prefs = c.getSharedPreferences(demo ? "example" : "nine", 0);
    for (int i = 0; i < 81; i++) {
      label[i] = prefs.getString("l" + i, "");
      goal[i] = prefs.getInt("g" + i, 1);
      count[i] = prefs.getInt("n" + i, 0);
      flags[i] = prefs.getInt("f" + i, head(i) ? 3 : 1);
      color[i] = prefs.getInt("c" + i, i / 9);
    }
    if (demo && !prefs.getBoolean("ready", false)) {
      Demo.fill(this);
      SharedPreferences.Editor e = prefs.edit();
      for (int i = 0; i < 81; i++) write(e, i);
      e.putBoolean("ready", true).apply();
    }
  }

  void save(int k) {
    SharedPreferences.Editor editor = prefs.edit();
    write(editor, k);
    editor.apply();
  }

  void write(SharedPreferences.Editor editor, int k) {
    editor
        .putString("l" + k, label[k])
        .putInt("g" + k, goal[k])
        .putInt("n" + k, count[k])
        .putInt("f" + k, flags[k])
        .putInt("c" + k, color[k]);
  }

  void step(int k, int delta) {
    if (!head(k) && active(k)) {
      count[k] = clamp(count[k] + delta, goal[k]);
      save(k);
    }
  }

  int accent(int k) {
    return tones[color[k]];
  }

  void draw(Canvas canvas, int w, int h, int selected) {
    if (selected < 0) canvas.drawColor(Color.BLACK);
    int transparency = selected < 0 ? 0 : settings.getInt("transparency", 0);
    float a = w / 9f, b = h / 9f;
    TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    for (int i = 0; i < 81; i++) {
      int k = key(i), r = i / 9, c = i % 9;
      boolean title = head(k), empty = label[k].isEmpty(), done = active(k) && ratio(k) == 1;
      int tone = accent(k);
      canvas.save();
      canvas.translate(a * c, b * r);
      float x = a * .023f, gap = a * .084f, rad = a * .115f;
      RectF box =
          new RectF(
              c % 3 == 0 ? gap : x,
              r % 3 == 0 ? gap : x,
              a - (c % 3 == 2 ? gap : x),
              b - (r % 3 == 2 ? gap : x));
      p.setColor(title ? tone : done ? 0xff16372f : empty ? 0xff101416 : 0xff1c2328);
      if (!title) p.setAlpha(255 - transparency * (empty ? 165 : 100) / 100);
      if (k == 40) {
        RectF halo = new RectF(box);
        halo.inset(-x, -x);
        p.setColor(0xffffefae);
        canvas.drawRoundRect(halo, rad * 1.6f, rad * 1.6f, p);
        p.setColor(0xff141d21);
        canvas.drawRoundRect(box, rad * 1.45f, rad * 1.45f, p);
        box.inset(x * 1.6f, x * 1.6f);
        p.setColor(tone);
      }
      canvas.drawRoundRect(box, rad, rad, p);
      if (selected == i) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(a * .042f);
        p.setColor(Color.WHITE);
        canvas.drawRoundRect(box, rad, rad, p);
        p.setStyle(Paint.Style.FILL);
      }
      canvas.clipRect(box);
      int flagsHere = flags[k];
      boolean bar = (!empty || title) && (flagsHere & 1) != 0;
      String detail = "";
      if (active(k)) {
        if ((flagsHere & 2) != 0) detail = percent(k);
        if (!title && (flagsHere & 4) != 0)
          detail += (detail.isEmpty() ? "" : "\n") + count[k] + "/" + goal[k];
        if (!title && goal[k] == 1 && done && detail.isEmpty()) detail = "✓";
      }
      float bottom = b - a * .14f;
      if (bar) {
        p.setColor(title ? 0x39000000 : 0xff374349);
        float l = a * .145f, t = bottom - a * .069f;
        canvas.drawRoundRect(l, t, a - l, bottom, x, x, p);
        p.setColor(title ? 0xff12242a : tone);
        if (ratio(k) > 0)
          canvas.drawRoundRect(l, t, l + (a - 2 * l) * (float) ratio(k), bottom, x, x, p);
        bottom = t - a * .05f;
      }
      p.setTypeface(Typeface.DEFAULT_BOLD);
      p.setTextAlign(Paint.Align.CENTER);
      if (!detail.isEmpty()) {
        String[] lines = detail.split("\n");
        p.setColor(title ? 0xff16252a : tone);
        for (int z = lines.length - 1; z >= 0; z--) {
          p.setTextSize(Math.min(a * .207f, b * .14f));
          if (p.measureText(lines[z]) > a * .79f)
            p.setTextSize(p.getTextSize() * a * .79f / p.measureText(lines[z]));
          canvas.drawText(lines[z], a / 2, bottom - p.descent(), p);
          bottom -= p.getTextSize() * 1.22f;
        }
      }
      p.setColor(title ? 0xff10191f : empty ? 0xff778489 : done ? tone : 0xffeef4f6);
      p.setTextAlign(Paint.Align.LEFT);
      float avail = Math.max(a * .13f, bottom - a * .09f);
      int width = Math.max(1, (int) (box.width() - a * .045f));
      String labelText = name(k).trim();
      float preferred = Math.min(a * (empty && !title ? .34f : .239f), avail * .78f);
      float minimum = Math.min(preferred, a * .145f);
      p.setTextSize(preferred);
      float widest = 0;
      for (String word : labelText.split("\\s+")) widest = Math.max(widest, p.measureText(word));
      float size = CellFit.fit(preferred, minimum, width * .97f, widest);
      StaticLayout s;
      while (true) {
        p.setTextSize(size);
        s = layout(labelText, p, width, 3);
        boolean fits = s.getHeight() <= avail;
        for (int line = 0; line < s.getLineCount(); line++) {
          if (s.getEllipsisCount(line) > 0 || !CellFit.wordBoundary(labelText, s.getLineEnd(line)))
            fits = false;
        }
        if (fits) break;
        if (size <= minimum) {
          // Preserve the full value in the editor, even if the grid needs an ellipsis.
          s = layout(labelText, p, width, 1);
          break;
        }
        size = Math.max(minimum, size * .95f);
      }
      canvas.translate((a - width) / 2, (bottom + a * .09f - s.getHeight()) / 2);
      s.draw(canvas);
      canvas.restore();
    }
  }

  private static StaticLayout layout(String label, TextPaint paint, int width, int lines) {
    return StaticLayout.Builder.obtain(label, 0, label.length(), paint, width)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setIncludePad(false)
        .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
        .setMaxLines(lines)
        .setEllipsize(TextUtils.TruncateAt.END)
        .build();
  }
}
