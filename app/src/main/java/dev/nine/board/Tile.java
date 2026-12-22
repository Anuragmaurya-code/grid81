package dev.nine.board;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.widget.*;

public class Tile extends AppWidgetProvider {
  static final String ACTION = "dev.nine.board.SELECT";

  static void refresh(Context c) {
    AppWidgetManager m = AppWidgetManager.getInstance(c);
    new Tile().onUpdate(c, m, m.getAppWidgetIds(new ComponentName(c, Tile.class)));
  }

  public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
    for (int id : ids) render(c, m, id);
  }

  public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle opts) {
    render(c, m, id);
  }

  public void onDeleted(Context c, int[] ids) {
    for (int id : ids) new Board(c).prefs.edit().remove("s" + id).apply();
  }

  public void onReceive(Context c, Intent intent) {
    if (!ACTION.equals(intent.getAction())) {
      super.onReceive(c, intent);
      return;
    }
    Board d = new Board(c);
    int id = intent.getIntExtra("widget", -1), op = intent.getIntExtra("op", -1);
    int old = d.prefs.getInt("s" + id, 40);
    if (op >= 81) {
      d.step(Board.key(old), op == 81 ? -1 : 1);
      refresh(c);
    } else if (op >= 0) {
      d.prefs.edit().putInt("s" + id, op).apply();
      render(c, AppWidgetManager.getInstance(c), id);
    }
  }

  static PendingIntent click(Context c, int id, int op) {
    Intent i =
        new Intent(c, Tile.class).setAction(ACTION).putExtra("widget", id).putExtra("op", op);
    return PendingIntent.getBroadcast(
        c, id * 100 + op, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }

  static void render(Context c, AppWidgetManager m, int id) {
    Board d = new Board(c);
    int sel = d.prefs.getInt("s" + id, 40), k = Board.key(sel);
    Bundle options = m.getAppWidgetOptions(id);
    int width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 330),
        height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 540);
    int w = 810,
        h = (int) (w * Math.max(1.05, Math.min(2.12, (height - 58f) / Math.max(1, width - 10))));
    Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
    d.draw(new Canvas(bmp), w, h, sel);
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.tile);
    v.setImageViewBitmap(R.id.art, bmp);
    for (int i = 0; i < 81; i++) {
      int res = c.getResources().getIdentifier("t" + i, "id", c.getPackageName());
      v.setOnClickPendingIntent(res, click(c, id, i));
      v.setContentDescription(res, d.name(Board.key(i)));
    }
    boolean change = !Board.head(k) && d.active(k);
    String status = change ? d.count[k] + "/" + d.goal[k] : d.active(k) ? d.percent(k) : "";
    v.setTextViewText(
        R.id.edit,
        (d.label[k].isEmpty() ? "Set " + (Board.head(k) ? d.name(k) : "task") : d.name(k))
            + "  "
            + status
            + "  •  Edit");
    v.setTextViewText(R.id.less, change ? "−" : "");
    v.setTextViewText(R.id.more, change ? "+" : "");
    v.setOnClickPendingIntent(R.id.less, click(c, id, 81));
    v.setOnClickPendingIntent(R.id.more, click(c, id, 82));
    Intent open =
        new Intent(c, Home.class)
            .putExtra("key", k)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    v.setOnClickPendingIntent(
        R.id.edit,
        PendingIntent.getActivity(
            c,
            id * 100 + k,
            open,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    m.updateAppWidget(id, v);
  }
}
