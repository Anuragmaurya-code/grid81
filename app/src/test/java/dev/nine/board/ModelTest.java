package dev.nine.board;

import java.util.*;

public class ModelTest extends Model {
  @org.junit.Test
  public void boardInvariants() {
    int[] hits = new int[81];
    Arrays.fill(label, "");
    Arrays.fill(goal, 1);
    for (int i = 0; i < 81; i++) hits[key(i)]++;
    for (int k = 0; k < 81; k++) assert hits[k] == (k == 40 ? 1 : head(k) ? 2 : k / 9 == 4 ? 0 : 1);
    assert key(40) == 40 && key(30) == 4 && key(50) == 76;
    assert !active(40) && ratio(40) == 0;
    label[0] = "DSA";
    count[0] = 90;
    goal[0] = 150;
    assert percent(40).equals("60%");
    label[1] = "Done";
    count[1] = 1;
    assert percent(4).equals("80%");
    label[80] = "Later";
    assert percent(40).equals("40%");
    assert clamp(-1, 1) == 0 && clamp(151, 150) == 150;
    for (int i = 0; i < 81; i++) {
      label[i] = "Test";
      count[i] = goal[i];
    }
    assert ratio(40) == 1;
    System.out.println("Mapping, bounds, aggregation and completion passed");
  }
}
