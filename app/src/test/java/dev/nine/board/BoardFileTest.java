package dev.nine.board;

import static org.junit.Assert.*;

import java.io.*;
import java.util.*;
import org.junit.Test;

public class BoardFileTest {
  private Model sample() {
    Model m = BoardFile.empty();
    Demo.fill(m);
    m.label[40] = "मेरा लक्ष्य 🚲";
    m.label[0] = "Maps, \"Java\"";
    m.label[1] = "=1+1";
    m.label[2] = "'@sample";
    m.label[3] = "+10";
    m.goal[0] = 999999999;
    m.flags[0] = 7;
    m.color[0] = 8;
    return m;
  }

  private void same(Model a, Model b) {
    assertArrayEquals(a.label, b.label);
    assertArrayEquals(a.goal, b.goal);
    assertArrayEquals(a.count, b.count);
    assertArrayEquals(a.flags, b.flags);
    assertArrayEquals(a.color, b.color);
    assertEquals(a.ratio(40), b.ratio(40), 0);
  }

  @Test
  public void jsonBackup() throws Exception {
    Model m = sample();
    same(m, BoardFile.parse(BoardFile.encode(m, false)));
  }

  @Test
  public void csvQuotesAndUnicode() throws Exception {
    Model m = sample();
    String s = BoardFile.encode(m, true);
    assertTrue(s.contains("'=1+1"));
    assertEquals(74, s.split("\r\n").length);
    same(m, BoardFile.parse(s));
    same(m, BoardFile.parse(s.substring(1).replace("\r\n", "\n")));
  }

  @Test
  public void fillKeepsNamedCellsAndCanBeRepeated() throws Exception {
    Model old = BoardFile.empty(), incoming = sample();
    old.label[0] = "Keep";
    old.label[40] = "Personal";
    old.label[4] = "Area";
    old.goal[0] = 70;
    old.count[0] = 31;
    Model merged = BoardFile.combine(old, incoming, false);
    assertEquals("Personal", merged.label[40]);
    assertEquals("Area", merged.label[4]);
    assertEquals(31, merged.count[0]);
    assertEquals(70, merged.goal[0]);
    assertEquals("Keep", merged.label[0]);
    assertEquals(incoming.label[80], merged.label[80]);
    assertEquals("", old.label[80]);
    same(merged, BoardFile.combine(merged, incoming, false));
  }

  @Test
  public void replaceAndRestore() throws Exception {
    Model old = sample();
    String undo = BoardFile.encode(old, false);
    Model next = BoardFile.parse(BoardFile.HEADER + "\n8,8,Run,2,6,lime,1,1,0");
    Model result = BoardFile.combine(old, next, true);
    same(next, result);
    assertEquals("", result.label[40]);
    assertEquals("Run", result.label[80]);
    same(old, BoardFile.combine(result, BoardFile.parse(undo), true));
  }

  @Test
  public void invalidRowsRejected() {
    String row = "1,2,Test,1,5,lime,1,0,0";
    for (String invalid :
        new String[] {
          row + "\n" + row,
          row.replace("1,5", "6,5"),
          row.replace("lime", "bad"),
          row.replace("1,2", "9,2"),
          row.replace("Test", "\"bad"),
          row.replace("1,5", "0,0"),
          row.replace("Test", "12345678901234567890123456789012345678901")
        }) {
      assertThrows(
          IllegalArgumentException.class, () -> BoardFile.parse(BoardFile.HEADER + "\n" + invalid));
    }
  }

  @Test
  public void invalidBackupsRejected() throws Exception {
    String json = BoardFile.encode(sample(), false);
    assertThrows(IllegalArgumentException.class, () -> BoardFile.parse(json + " trailing"));
    assertThrows(
        IllegalArgumentException.class,
        () -> BoardFile.parse(json.replace("\"version\":1", "\"version\":2")));
    assertThrows(
        IllegalArgumentException.class,
        () -> BoardFile.parse("{\"version\":1,\"format\":\"Grid81\",\"cells\":[]}"));
  }

  @Test
  public void sizeAndEncoding() {
    assertThrows(
        IllegalArgumentException.class,
        () -> BoardFile.read(new ByteArrayInputStream(new byte[BoardFile.LIMIT + 1])));
    assertThrows(
        IOException.class, () -> BoardFile.read(new ByteArrayInputStream(new byte[] {(byte) 255})));
  }

  @Test
  public void blankBoard() throws Exception {
    for (boolean csv : new boolean[] {false, true})
      same(BoardFile.empty(), BoardFile.parse(BoardFile.encode(BoardFile.empty(), csv)));
  }
}
