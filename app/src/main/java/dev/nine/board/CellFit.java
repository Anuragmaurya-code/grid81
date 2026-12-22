package dev.nine.board;

final class CellFit {
  private CellFit() {}

  static float radius(int width, int height, int maxDiameter, int gap) {
    return Math.max(0, Math.min(maxDiameter, Math.min(width - gap, height - gap)) / 2f);
  }

  // A line may end at whitespace, but never in the middle of a word.
  static boolean wordBoundary(String label, int offset) {
    return offset <= 0
        || offset >= label.length()
        || Character.isWhitespace(label.charAt(offset - 1))
        || Character.isWhitespace(label.charAt(offset));
  }

  static float fit(float preferred, float minimum, float width, float widestWord) {
    if (widestWord <= width) return preferred;
    return Math.min(preferred, Math.max(minimum, preferred * width / widestWord));
  }
}
