package dev.nine.board;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** One main goal, eight areas and 64 tasks. Repeated positions share one record. */
final class BoardFile {
  static final int LIMIT = 256 * 1024;
  static final String HEADER = "area,slot,name,current,target,colour,bar,percent,counts";
  static final String[] FIELDS = HEADER.split(",");
  static final String[] COLORS = {
    "mint", "blue", "peach", "lime", "gold", "purple", "sky", "pink", "orange"
  };

  static int key(int area, int slot) {
    if (area == 0 && slot == 0) return 40;
    if (area < 1 || area > 8 || slot < 0 || slot > 8)
      throw new IllegalArgumentException("Invalid area or slot.");
    return (area <= 4 ? area - 1 : area) * 9 + (slot == 0 ? 4 : slot <= 4 ? slot - 1 : slot);
  }

  static Model empty() {
    Model m = new Model();
    Arrays.fill(m.label, "");
    Arrays.fill(m.goal, 1);
    for (int k = 0; k < 81; k++) {
      m.color[k] = k / 9;
      m.flags[k] = Model.head(k) ? 3 : 1;
    }
    return m;
  }

  static void copy(Model source, Model dest, int k) {
    dest.label[k] = source.label[k];
    dest.count[k] = source.count[k];
    dest.goal[k] = source.goal[k];
    dest.color[k] = source.color[k];
    dest.flags[k] = source.flags[k];
  }

  static Model combine(Model current, Model incoming, boolean replace) {
    Model result = empty();
    for (int i = 0; i < 81; i++)
      copy(
          replace || (current.label[i].isEmpty() && !incoming.label[i].isEmpty())
              ? incoming
              : current,
          result,
          i);
    return result;
  }

  // Guard spreadsheet formulas and disambiguate literal leading apostrophes.
  static boolean guard(String name) {
    return !name.isEmpty() && "'=+-@＝＋－＠".indexOf(name.charAt(0)) >= 0;
  }

  static String encode(Model m, boolean csv) throws JSONException {
    StringBuilder out = new StringBuilder("\ufeff" + HEADER + "\r\n");
    JSONArray rows = new JSONArray();
    for (int a = 0; a <= 8; a++)
      for (int s = 0; s <= (a == 0 ? 0 : 8); s++) {
        int k = key(a, s), flags = m.flags[k];
        String name = m.label[k];
        Object[] values = {
          a,
          s,
          name,
          m.count[k],
          m.goal[k],
          COLORS[m.color[k]],
          flags & 1,
          (flags >> 1) & 1,
          (flags >> 2) & 1
        };
        if (csv) {
          for (int i = 0; i < values.length; i++) {
            if (i > 0) out.append(',');
            if (i == 2)
              out.append('"')
                  .append(guard(name) ? "'" : "")
                  .append(name.replace("\"", "\"\""))
                  .append('"');
            else out.append(values[i]);
          }
          out.append("\r\n");
        } else {
          JSONObject row = new JSONObject();
          for (int i = 0; i < values.length; i++) row.put(FIELDS[i], values[i]);
          rows.put(row);
        }
      }
    return csv
        ? out.toString()
        : new JSONObject().put("format", "Grid81").put("version", 1).put("cells", rows).toString();
  }

  static String read(InputStream in) throws IOException {
    if (in == null) throw new IOException("Unable to open file.");
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[4096];
    int n;
    while ((n = in.read(buf)) != -1) {
      if (out.size() + n > LIMIT)
        throw new IllegalArgumentException("Choose a Grid81 file under 256 KB.");
      out.write(buf, 0, n);
    }
    return StandardCharsets.UTF_8
        .newDecoder()
        .decode(ByteBuffer.wrap(out.toByteArray()))
        .toString();
  }

  static List<String> fields(String line) {
    List<String> result = new ArrayList<>();
    int i = 0;
    while (true) {
      StringBuilder f = new StringBuilder();
      if (i < line.length() && line.charAt(i) == '"') {
        i++;
        while (true) {
          if (i >= line.length()) throw new IllegalArgumentException("Unclosed CSV quote.");
          char ch = line.charAt(i++);
          if (ch != '"') {
            f.append(ch);
            continue;
          }
          if (i == line.length() || line.charAt(i) != '"') break;
          f.append('"');
          i++;
        }
      } else
        while (i < line.length() && line.charAt(i) != ',') {
          if (line.charAt(i) == '"') throw new IllegalArgumentException("Unexpected CSV quote.");
          f.append(line.charAt(i++));
        }
      result.add(f.toString());
      if (i == line.length()) return result;
      if (line.charAt(i++) != ',' || result.size() >= FIELDS.length)
        throw new IllegalArgumentException("Check CSV columns.");
    }
  }

  static int number(String value, int max) {
    if (!value.matches("[0-9]{1,9}") || Integer.parseInt(value) > max)
      throw new IllegalArgumentException("Invalid number.");
    return Integer.parseInt(value);
  }

  static void add(Model m, boolean[] seen, List<String> row, boolean csv) {
    if (row.size() != FIELDS.length) throw new IllegalArgumentException("Expected nine columns.");
    int k = key(number(row.get(0), 8), number(row.get(1), 8));
    if (seen[k]) throw new IllegalArgumentException("Repeated area and slot.");
    seen[k] = true;
    String name = row.get(2).trim();
    if (csv && name.startsWith("'") && guard(name.substring(1))) name = name.substring(1);
    if (name.length() > 40
        || name.matches("(?s).*\\p{Cntrl}.*")
        || !StandardCharsets.UTF_8.newEncoder().canEncode(name))
      throw new IllegalArgumentException("Use a single line of up to 40 characters.");
    int target = number(row.get(4), 999999999);
    if (target < 1) throw new IllegalArgumentException("Target must be at least 1.");
    int current = number(row.get(3), target);
    if (Model.head(k) && (current != 0 || target != 1))
      throw new IllegalArgumentException("Area and goal progress is automatic. Keep 0 and 1.");
    int colour = Arrays.asList(COLORS).indexOf(row.get(5).toLowerCase(Locale.ROOT));
    if (colour < 0) throw new IllegalArgumentException("Unknown colour.");
    m.label[k] = name;
    m.goal[k] = target;
    m.count[k] = current;
    m.color[k] = colour;
    m.flags[k] = number(row.get(6), 1) + 2 * number(row.get(7), 1) + 4 * number(row.get(8), 1);
  }

  static Model parse(String source) throws JSONException {
    String data = source.replaceFirst("^\\uFEFF", "").trim();
    if (data.indexOf(0) >= 0) throw new IllegalArgumentException("Choose a UTF-8 file.");
    Model m = empty();
    boolean[] seen = new boolean[81];
    if (data.startsWith("{")) {
      JSONTokener tok = new JSONTokener(data);
      JSONObject root = new JSONObject(tok);
      if (tok.nextClean() != 0
          || !"Grid81".equals(root.get("format"))
          || !Integer.valueOf(1).equals(root.get("version")))
        throw new IllegalArgumentException("Expected a Grid81 version 1 backup.");
      JSONArray cells = root.getJSONArray("cells");
      if (cells.length() != 73)
        throw new IllegalArgumentException("Incomplete backup. Expected 73 cells.");
      for (int i = 0; i < 73; i++) {
        JSONObject ob = cells.getJSONObject(i);
        List<String> row = new ArrayList<>();
        for (int j = 0; j < FIELDS.length; j++) {
          Object value = ob.get(FIELDS[j]);
          if (!(j == 2 || j == 5 ? value instanceof String : value instanceof Integer))
            throw new IllegalArgumentException("Invalid backup field.");
          row.add(value.toString());
        }
        add(m, seen, row, false);
      }
    } else {
      String[] lines = data.split("\\r\\n|\\n|\\r");
      if (lines.length < 2 || !fields(lines[0]).equals(Arrays.asList(FIELDS)))
        throw new IllegalArgumentException("Use a Grid81 JSON backup or the exported CSV header.");
      int rows = 0;
      for (int i = 1; i < lines.length; i++) {
        if (lines[i].trim().isEmpty()) continue;
        try {
          add(m, seen, fields(lines[i]), true);
          rows++;
        } catch (IllegalArgumentException e) {
          throw new IllegalArgumentException("CSV line " + (i + 1) + ". " + e.getMessage());
        }
      }
      if (rows == 0) throw new IllegalArgumentException("No CSV rows found.");
    }
    return m;
  }
}
