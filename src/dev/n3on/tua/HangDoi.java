package dev.n3on.tua;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Thứ tự phát của danh sách: tới, lùi, lặp cả danh sách, trộn (không lặp lại video cho tới khi hết vòng). */
final class HangDoi {
  private final Random may;
  private final ArrayDeque<Integer> daQua = new ArrayDeque<>();
  private boolean[] roi = new boolean[0];
  int n, dang;
  boolean tron;

  HangDoi(Random r) { may = r; }

  void dat(int n, int dang) {
    this.n = n;
    this.dang = dang;
    daQua.clear();
    roi = new boolean[n];
    if (dang < n) roi[dang] = true;
  }

  void datTron(boolean t) {
    tron = t;
    dat(n, dang);
  }

  /** Video kế tiếp, -1 nếu đã hết. */
  int ke(boolean lapDs) {
    if (n == 0) return -1;
    if (!tron) return dang + 1 < n ? dang + 1 : lapDs ? 0 : -1;
    List<Integer> con = new ArrayList<>();
    for (int i = 0; i < n; i++) if (!roi[i]) con.add(i);
    if (con.isEmpty() && lapDs) for (int i = 0; i < n; i++) if (i != dang || n == 1) con.add(i);
    return con.isEmpty() ? -1 : con.get(may.nextInt(con.size()));
  }

  /** Video trước, -1 nếu không có. */
  int truoc(boolean lapDs) {
    if (tron) return daQua.isEmpty() ? -1 : daQua.peek();
    return dang > 0 ? dang - 1 : lapDs && n > 1 ? n - 1 : -1;
  }

  /** Danh sách đổi thứ tự: moi[i] là chỗ mới của video đang ở chỗ i. Vẫn nhớ những video đã phát. */
  void xep(int[] moi) {
    boolean[] r = new boolean[n];
    for (int i = 0; i < n; i++) r[moi[i]] = roi[i];
    roi = r;
    List<Integer> q = new ArrayList<>(daQua);
    daQua.clear();
    for (int i : q) daQua.addLast(moi[i]);
    dang = moi[dang];
  }

  void chuyen(int i, boolean lui) {
    if (tron && lui && !daQua.isEmpty() && daQua.peek() == i) daQua.pop();
    else if (i != dang) daQua.push(dang);
    if (roi[i] && !lui) {
      boolean het = true;
      for (boolean r : roi) het &= r;
      if (het) roi = new boolean[n]; // sang vòng mới
    }
    dang = i;
    roi[i] = true;
  }
}
