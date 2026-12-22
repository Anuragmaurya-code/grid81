package dev.nine.board;

/** The centre area is a projection of the eight outer blocks. */
final class Demo {
  static final String[] areas = {
    "DSA", "Java", "Spring", "SQL", "Backend", "Design", "Projects", "Network", "Mocks"
  };
  static final String[] tasks = {
    "Arrays|Trees|Lists|Graphs|DP|Stacks|Heaps|Tries",
    "Streams|Threads|JVM|GC|Records|Generics|Maps|Locks",
    "MVC|JPA|Beans|Auth|REST|Tests|AOP|Cache",
    "Joins|Index|Views|CTEs|Locks|MVCC|Plans|Window",
    "",
    "API|Scale|Queue|Shard|Rate limit|Cache|Proxy|Tradeoffs",
    "Build|Docs|Deploy|CI|Logs|Tests|Review|Demo",
    "DNS|HTTP|TLS|TCP|Ports|IP|UDP|Sockets",
    "Pitch|Coding|LLD|HLD|Java|SQL|Review|Retry"
  };

  static void fill(Model m) {
    for (int g = 0; g < 9; g++) {
      m.label[g * 9 + 4] = areas[g];
      if (g == 4) continue;
      String[] names = tasks[g].split("[|]");
      for (int i = 0; i < 8; i++) {
        int k = g * 9 + i + (i >= 4 ? 1 : 0);
        m.label[k] = names[i];
        m.goal[k] = 10;
        m.count[k] = (7 * g + 3 * i + 8) % 11;
        m.flags[k] = i % 3 == 0 ? 3 : 1;
      }
    }
  }
}
