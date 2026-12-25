package dev.n3on.tua;

import java.util.Map;

/** Mọi cỡ máy, mọi cách đặt nút: không thứ gì ra ngoài màn hình, không hai thứ cùng hiện mà đè nhau. */
public final class ThuBoTri {
  static boolean de(float[] a, float[] b) { return a[0] < b[2] - .6f && b[0] < a[2] - .6f && a[1] < b[3] - .6f && b[1] < a[3] - .6f; }

  static BoTri lam(float[] m, int nut, int the, float co, boolean hien, float tile, int kieu) {
    BoTri b = new BoTri();
    b.w = m[0]; b.h = m[1]; b.trai = m[2]; b.tren = m[3]; b.phai = m[4]; b.duoi = m[5];
    b.le = Math.max(0, (b.w - BoTri.hinh(b.w, b.h, tile, 0, 0, 1, 0, 0)[0]) / 2);
    b.leDoc = Math.max(0, (b.h - BoTri.hinh(b.w, b.h, tile, 0, 0, 1, 0, 0)[1]) / 2);
    b.nut = nut; b.the = the; b.coNut = co; b.hien = hien; b.duoiThanh = kieu % 2 == 1; b.nhieu = kieu / 2 == 1;
    b.tablet = Math.min(b.w, b.h) >= 600;
    b.theW = Math.min(the == 0 ? 170 : 74, b.theToiDa()); b.theH = the == 0 ? 34 : 42;
    return b.tinh();
  }

  public static void main(String[] a) {
    float[][] may = {
        {792, 363, 38, 0, 0, 0}, {792, 363, 0, 0, 38, 0}, {363, 792, 0, 38, 0, 0},
        {915, 412, 40, 0, 0, 0}, {412, 915, 0, 40, 0, 0},
        {780, 360, 0, 0, 0, 0}, {360, 780, 0, 0, 0, 0}, {853, 384, 44, 0, 0, 0},
        // OnePlus 15 (tỷ lệ màn dài + camera đục lỗ)
        {928, 412, 44, 0, 0, 0}, {928, 412, 0, 0, 44, 0}, {412, 928, 0, 44, 0, 0},
        // Tablet & OnePlus Pad Pro (tỷ lệ 7:5 ở nhiều mức DPI)
        {1280, 800, 0, 0, 0, 0}, {800, 1280, 0, 0, 0, 0}, {1000, 715, 0, 0, 0, 0},
        {1060, 748, 0, 0, 0, 0}, {748, 1060, 0, 0, 0, 0}, {1412, 998, 0, 0, 0, 0}};
    int sai = 0, lan = 0;
    java.util.Set<String> loi = new java.util.TreeSet<>();
    for (float[] m : may) for (int nut = 0; nut <= 5; nut++) for (int the = 0; the <= 2; the++) for (float co : new float[] {32, 46, 64, 96}) for (float tl : new float[] {16 / 9f, 4 / 3f, 2.39f, 9 / 16f}) for (int hien = 0; hien < 2; hien++) for (int kieu = 0; kieu < 4; kieu++) {
      BoTri b = lam(m, nut, the, co, hien == 1, tl, kieu);
      lan++;
      String[] ten = b.o.keySet().toArray(new String[0]);
      for (int i = 0; i < ten.length; i++) {
        float[] r = b.o.get(ten[i]);
        if (r[0] < -.5f || r[1] < -.5f || r[2] > m[0] + .5f || r[3] > m[1] + .5f || r[2] - r[0] < 20 || r[3] - r[1] < 12) { sai++; loi.add("ngoai " + ten[i] + " " + (int) m[0] + "x" + (int) m[1] + " kieu" + kieu + " nut" + nut + " co" + (int) co); }
        for (int j = i + 1; j < ten.length; j++) {
          String x = ten[i], y = ten[j];
          boolean truot = x.equals("sang") || x.equals("am") || y.equals("sang") || y.equals("am");
          boolean the1 = x.equals("the") || y.equals("the");
          if (truot) continue; // khi trượt thì mọi nút khác ẩn
          if (hien == 0 && !(the1 && nut >= 3 && (x + y).matches("(lui|toi)the"))) continue;
          if (de(r, b.o.get(y))) { sai++; loi.add(x + " de " + y + " " + (int) m[0] + "x" + (int) m[1] + " kieu" + kieu + " nut" + nut + " the" + the + " co" + (int) co); }
        }
      }
      if ((the > 0) && b.leDung(the == 1) >= 48) { float[] t = b.o.get("the"); if (the == 1 ? t[2] > b.le + .5f : t[0] < b.w - b.le - .5f) { sai++; loi.add("the lan vao hinh"); } }
    }

    // Kiểm tra kéo nút tua sát mép vật lý trên OnePlus 15 (928x412, camera trái 44dp)
    BoTri op = new BoTri();
    op.w = 928; op.h = 412; op.trai = 44; op.tren = 0; op.phai = 0; op.duoi = 0;
    op.le = 98; op.leDoc = 0;
    op.nut = BoCuc.NUT_TU_DAT; op.the = BoCuc.THE_TREN; op.coNut = 46; op.hien = true;
    op.theW = 120; op.theH = 34;
    op.choLui = new float[] {0.02f, 0.72f};
    op.choToi = new float[] {0.98f, 0.72f};
    op.tinh();
    float[] lui = op.o.get("lui"), toi = op.o.get("toi");
    if (lui[0] > 1.0f) { sai++; loi.add("lui bi day khoi mep trai: " + lui[0]); }
    if (toi[2] < 927.0f) { sai++; loi.add("toi bi day khoi mep phai: " + toi[2]); }
    lan++;

    int k = 0;
    for (String s : loi) if (k++ < 25) System.out.println(s);
    System.out.println(sai == 0 ? "BO TRI DUNG " + lan + " truong hop" : "BO TRI SAI " + sai + ", " + loi.size() + " loai");
    if (sai > 0) System.exit(1);
    if (a.length > 0) try (java.io.PrintWriter w = new java.io.PrintWriter(a[0], "UTF-8")) {
      w.print("const BT={");
      Object[][] c = {{"ngang", may[0], 2, 0}, {"ngangLe", may[0], 4, 2}, {"doc", may[2], 2, 0}, {"docLe", may[2], 3, 0}, {"may2", may[11], 2, 0}};
      for (Object[] x : c) {
        BoTri b = lam((float[]) x[1], (int) x[2], (int) x[3], 46, true, 16 / 9f, 2);
        w.print(x[0] + ":{w:" + b.w + ",h:" + b.h + ",le:" + b.le + ",o:{");
        for (Map.Entry<String, float[]> e : b.o.entrySet()) w.print(e.getKey() + ":" + java.util.Arrays.toString(e.getValue()) + ",");
        w.print("}},");
      }
      w.print("};");
    } catch (java.io.IOException e) { throw new RuntimeException(e); }
  }
}
