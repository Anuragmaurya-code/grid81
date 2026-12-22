package dev.nine.board;

class Model {
  static int key(int cell) {
    int r = cell / 9, c = cell % 9, group = r / 3 * 3 + c / 3, slot = r % 3 * 3 + c % 3;
    return group == 4 ? slot * 9 + 4 : group * 9 + slot;
  }

  static boolean head(int k) {
    return k % 9 == 4;
  }

  static int clamp(int n, int max) {
    return Math.max(0, Math.min(n, max));
  }

  String[] label = new String[81];
  int[] count = new int[81], goal = new int[81], flags = new int[81], color = new int[81];

  boolean active(int k) {
    if (!head(k)) return !label[k].isEmpty();
    for (int j = 0; j < 9; j++)
      if (j != 4 && active((k == 40 ? j * 9 + 4 : k - 4 + j))) return true;
    return false;
  }

  double ratio(int k) {
    if (!head(k)) return count[k] / (double) goal[k];
    double total = 0;
    int n = 0;
    for (int j = 0; j < 9; j++)
      if (j != 4) {
        int t = k == 40 ? j * 9 + 4 : k - 4 + j;
        if (active(t)) {
          total += ratio(t);
          n++;
        }
      }
    return n == 0 ? 0 : total / n;
  }

  String name(int k) {
    return !label[k].isEmpty()
        ? label[k]
        : k == 40 ? "Main goal" : head(k) ? "Area " + (k / 9 + (k < 40 ? 1 : 0)) : "+";
  }

  String percent(int k) {
    double v = ratio(k);
    return (v == 1 ? 100 : Math.min(99, Math.round(v * 100))) + "%";
  }
}
