package dev.n3on.tua;

import java.util.HashSet;
import java.util.Random;

public final class ThuHangDoi {
  static int sai;
  static void dung(boolean b, String s) { if (!b) { sai++; System.out.println("SAI " + s); } }
  public static void main(String[] a) {
    for (int hat = 0; hat < 300; hat++) for (int n = 1; n <= 9; n++) {
      HangDoi h = new HangDoi(new Random(hat));
      h.dat(n, 0);
      int buoc = 0;
      while (h.ke(false) >= 0) { h.chuyen(h.ke(false), false); buoc++; }
      dung(buoc == n - 1 && h.dang == n - 1, "thu tu");
      dung(h.ke(true) == 0, "lap ds");
      dung(n == 1 ? h.truoc(false) == -1 : h.truoc(false) == n - 2, "truoc");
      h = new HangDoi(new Random(hat));
      h.dat(n, hat % n);
      h.datTron(true);
      HashSet<Integer> co = new HashSet<>();
      co.add(h.dang);
      java.util.ArrayList<Integer> di = new java.util.ArrayList<>();
      di.add(h.dang);
      for (int k; (k = h.ke(false)) >= 0; ) { dung(co.add(k), "tron lap lai"); h.chuyen(k, false); di.add(k); }
      dung(co.size() == n, "tron thieu");
      for (int i = n - 2; i >= 0; i--) { int t = h.truoc(false); dung(t == di.get(i), "tron lui"); if (t >= 0) h.chuyen(t, true); }
      dung(h.truoc(false) == -1, "tron dau");
      for (int i = 0; i < 40; i++) { int k = h.ke(true); dung(k >= 0 && (n == 1 || k != h.dang), "tron lap ds " + n); if (k >= 0) h.chuyen(k, false); }
    }
    for (int hat = 0; hat < 2000; hat++) { // đổi thứ tự giữa chừng: không phát lại video đã qua, vẫn đủ cả danh sách
      Random r = new Random(hat);
      int n = 2 + r.nextInt(9);
      HangDoi h = new HangDoi(r);
      h.dat(n, r.nextInt(n));
      h.datTron(true);
      int[] ten = new int[n];
      for (int i = 0; i < n; i++) ten[i] = i;
      HashSet<Integer> co = new HashSet<>();
      co.add(ten[h.dang]);
      for (int k; (k = h.ke(false)) >= 0; ) {
        dung(co.add(ten[k]), "xep: lap lai");
        h.chuyen(k, false);
        int[] moi = new int[n], t2 = new int[n];
        java.util.List<Integer> x = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) x.add(i);
        java.util.Collections.shuffle(x, r);
        int cu = ten[h.dang];
        for (int i = 0; i < n; i++) { moi[i] = x.get(i); t2[moi[i]] = ten[i]; }
        h.xep(moi);
        ten = t2;
        dung(ten[h.dang] == cu, "xep: mat video dang phat");
      }
      dung(co.size() == n, "xep: thieu");
    }
    System.out.println(sai == 0 ? "HANG DOI DUNG" : "HANG DOI SAI " + sai);
  }
}
