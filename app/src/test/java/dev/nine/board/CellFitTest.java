package dev.nine.board;

import static org.junit.Assert.*;

import org.junit.Test;

public class CellFitTest {
  @Test
  public void noSingleLetterOrphans() {
    for (String word :
        new String[] {
          "Backend",
          "Streams",
          "Threads",
          "Projects",
          "Network",
          "Generics",
          "Records",
          "Window",
          "Tradeoffs"
        }) {
      for (int i = 1; i < word.length(); i++) assertFalse(CellFit.wordBoundary(word, i));
      assertTrue(CellFit.wordBoundary(word, word.length()));
    }
    assertTrue(CellFit.wordBoundary("Rate limit", 5));
    assertTrue(CellFit.wordBoundary("Rate limit", 4));
  }

  @Test
  public void shrinkOnlyWhenNecessary() {
    assertEquals(18, CellFit.fit(18, 11, 64, 50), .01);
    assertEquals(14.4, CellFit.fit(18, 11, 64, 80), .01);
    assertEquals(11, CellFit.fit(18, 11, 64, 500), .01);
  }

  @Test
  public void circleFitsNarrowAndWideSlots() {
    assertEquals(12, CellFit.radius(28, 48, 30, 4), .01);
    assertEquals(12, CellFit.radius(48, 28, 30, 4), .01);
    assertEquals(15, CellFit.radius(60, 48, 30, 4), .01);
  }
}
