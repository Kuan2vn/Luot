package dev.n3on.tua;

import android.content.Context;
import android.content.SharedPreferences;

/** Các cài đặt người dùng chỉnh được. */
final class Dat {
  static final int HW_CONG = 0, HW = 1, SW = 2;
  static final float KEO_MIN = 1, KEO_MAX = 7200, TOC_MIN = .25f, TOC_MAX = 6;

  final SharedPreferences p;
  Dat(Context c) {
    p = c.getSharedPreferences("dat", 0);
    int ban = so("ban", 0);
    if (ban >= 6) return;
    SharedPreferences.Editor e = p.edit().putInt("ban", 6);
    String n = p.getString("nhanh", null);
    if (ban < 4) {
      // Mức kéo cũ tính theo mốc gợi ý cũ, giữ lại thì sai nghĩa. Bộ nút nhanh đã chỉnh thì thêm nút ghim.
      e.remove("keoTyLe");
      if (n != null && !n.contains("ghim")) n = n.isEmpty() ? "ghim" : "ghim," + n;
    }
    // Nút xoay hình tự thêm ở 0.7.2 nay để ẩn sẵn, ai cần thì bật lại
    if (n != null) e.putString("nhanh", java.util.Arrays.stream(n.split(",")).filter(s -> !s.equals("xoayhinh")).collect(java.util.stream.Collectors.joining(",")));
    e.apply();
  }

  int so(String k, int md) { return p.getInt(k, md); }
  float le(String k, float md) { return p.getFloat(k, md); }
  boolean bat(String k, boolean md) { return p.getBoolean(k, md); }
  void datSo(String k, int v) { p.edit().putInt(k, v).apply(); }
  void datLe(String k, float v) { p.edit().putFloat(k, v).apply(); }
  void datBat(String k, boolean v) { p.edit().putBoolean(k, v).apply(); }

  float giuTocDo() { return Math.max(TOC_MIN, Math.min(TOC_MAX, le("giu", 4f))); }
  int chamDoi() { return so("cham", 3); }
  boolean giuTieng() { return bat("giuTieng", true); }
  /** Phụ đề .ass: vẽ đúng thiết kế gốc, hay theo kiểu chữ của Lướt. */
  boolean assGoc() { return so("assKieu", 0) == 0; }
  boolean taiPhong() { return bat("taiPhong", true); }
  boolean muot() { return bat("muot", true); }
  /** Từ lúc đưa tiếng cho loa tới lúc nghe thấy, đo ở những lần trước (ms). */
  long treLoa(boolean khongDay) { return Math.max(0, Math.min(500, so(khongDay ? "treBt" : "treLoa", khongDay ? 180 : 60))); }
  void nhoTreLoa(boolean khongDay, long ms) { datSo(khongDay ? "treBt" : "treLoa", (int) ms); }
  boolean giuTruot() { return bat("giuTruot", true); }
  /** Tần số quét, xem TanSo. */
  int tanSo() { return so("tanSo", TanSo.THEO_VIDEO); }
  boolean nutXoayGd() { return bat("nutXoayGd", true); }
  boolean vuotDoc() { return bat("doc", true); }
  int giaiMa() { return so("giaima", HW_CONG); }

  /** 0 không lặp, 1 lặp video, 2 lặp danh sách. */
  int lap() { return so("lapKieu", bat("lap", false) ? 1 : 0); }
  boolean nen() { return bat("nen", false); }

  // ----- Nút nhanh trên màn hình phát, theo thứ tự hiện -----

  static final String[][] NHANH = {
      {"ghim", "Ghim nút tua"}, {"tieng", "Tắt tiếng"}, {"anh", "Chụp ảnh"}, {"ve", "Về chỗ trước khi tua"}, {"dau", "Dấu trang"},
      {"ab", "Lặp A-B"}, {"nen", "Phát ở nền"}, {"pip", "Cửa sổ nhỏ"}, {"lap", "Lặp lại"}, {"tron", "Phát trộn"}, {"xoayhinh", "Xoay hình"}};

  java.util.List<String> nhanh() {
    java.util.List<String> a = new java.util.ArrayList<>();
    for (String s : p.getString("nhanh", "ghim,tieng,anh,ve,dau,ab,nen,pip").split(",")) if (!s.isEmpty()) a.add(s);
    return a;
  }

  // ----- Kéo ngang hết màn hình ứng với bao nhiêu giây -----

  boolean keoTuDong() { return bat("keoTuDong", true); }

  /** Mốc gợi ý: ít nhất 300 giây, video dưới 1 phút là 150. Phim dài trên 1 tiếng thì tăng theo độ dài. */
  static float keoGoiY(long daiMs) {
    if (daiMs > 0 && daiMs < 60_000) return 150;
    return Math.max(300, Math.min(KEO_MAX, Math.round(daiMs / 12000f / 30) * 30));
  }

  /** Phông phụ đề: 0 của Tua, 1 của máy, 2 có chân, 3 hẹp, 4 đều nét, 5 tệp của người dùng. */
  int phongPd() { return so("pdPhong", 0); }

  // ----- Phụ đề song ngữ -----

  static final int SONG_TREN_DUOI = 0, SONG_CHONG = 1, SONG_CHINH_TREN = 2, SONG_TRAI_PHAI = 3, SONG_TU_CHON = 4;
  static final String[] TEN_SONG = {"Trên & Dưới", "Chồng ở dưới", "Chính trên · Phụ dưới", "Trái & Phải", "Tự chọn"};

  boolean pdSong() { return bat("pdSong", false); }
  int pdSongBoCuc() { return so("pdSongBoCuc", SONG_TREN_DUOI); }
  float pdCoPhu() { return le("pdCoPhu", 85); }
  int pdMauPhu() { return so("pdMauPhu", 1); }
  float pdCaoTren() { return le("pdCaoTren", 6); }
  float pdTuX1() { return le("pdTuX1", .5f); }
  float pdTuY1() { return le("pdTuY1", .88f); }
  float pdTuX2() { return le("pdTuX2", .5f); }
  float pdTuY2() { return le("pdTuY2", .12f); }

  /** Chỉnh mức kéo lúc đang xem thì chỉ nhớ cho video đó. */
  boolean keoRieng() { return bat("keoRieng", true); }

  /** Khoá video -> {giây kéo, độ dài tính bằng giây}. Đọc một lần, chỉ dùng ở luồng chính. */
  private static java.util.HashMap<String, int[]> keoVideo;

  private java.util.HashMap<String, int[]> keoVideo() {
    if (keoVideo == null) {
      keoVideo = new java.util.HashMap<>();
      for (java.util.Map.Entry<String, ?> x : p.getAll().entrySet()) if (x.getKey().startsWith("kn") && x.getValue() instanceof String) {
        String[] s = ((String) x.getValue()).split(",");
        try { keoVideo.put(x.getKey().substring(2), new int[] {Integer.parseInt(s[0]), Integer.parseInt(s[1])}); } catch (RuntimeException e) { /* bỏ dòng hỏng */ }
      }
    }
    return keoVideo;
  }

  /** Mức đã chỉnh riêng cho video này, 0 là chưa có. */
  int keoCua(String khoa) { int[] a = keoRieng() ? keoVideo().get(khoa) : null; return a == null ? 0 : a[0]; }

  void datKeoCua(String khoa, int giay, long daiMs) {
    if (giay <= 0) { keoVideo().remove(khoa); p.edit().remove("kn" + khoa).apply(); return; }
    int dai = (int) (Math.max(0, daiMs) / 1000);
    keoVideo().put(khoa, new int[] {giay, dai});
    p.edit().putString("kn" + khoa, giay + "," + dai).apply();
  }

  void doiKeoCua(String cu, String moi) {
    int[] a = keoVideo().get(cu);
    if (a == null) return;
    if (!keoVideo().containsKey(moi)) datKeoCua(moi, a[0], a[1] * 1000L);
    datKeoCua(cu, 0, 0);
  }

  static final String[] TEN_NHOM = {"dưới 1 phút", "1–5 phút", "5–20 phút", "20–60 phút", "trên 1 tiếng"};

  static int nhomDai(long giay) { return giay <= 0 ? -1 : giay < 60 ? 0 : giay < 300 ? 1 : giay < 1200 ? 2 : giay < 3600 ? 3 : 4; }

  /** Các mức đã chỉnh ở những video khác cùng nhóm độ dài, xếp từ nhỏ tới lớn. */
  int[] keoNhom(long daiMs, String tru) {
    int n = nhomDai(daiMs / 1000);
    if (n < 0 || !keoTuDong() || !keoRieng()) return new int[0];
    return keoVideo().entrySet().stream().filter(x -> !x.getKey().equals(tru) && nhomDai(x.getValue()[1]) == n).mapToInt(x -> x.getValue()[0]).sorted().toArray();
  }

  /** Mức chung cho một video: mức giữa của nhóm độ dài nếu đã từng chỉnh, chưa thì theo gợi ý. */
  float keoChung(long daiMs, String khoa) {
    int[] a = keoNhom(daiMs, khoa);
    return a.length == 0 ? keoGiay(daiMs) : Math.round((a[(a.length - 1) / 2] + a[a.length / 2]) / 2f);
  }

  private float keoGiay(long daiMs) {
    float v = keoTuDong() ? keoGoiY(daiMs) * le("keoTyLe", 1) : so("keo", 300);
    return Math.max(KEO_MIN, Math.min(KEO_MAX, Math.round(v)));
  }

  void datKeo(float giay, long daiMs) {
    if (keoTuDong()) datLe("keoTyLe", giay / keoGoiY(daiMs));
    else datSo("keo", Math.round(giay));
  }

  /** Dãy mốc: moc(0, 5,60, 15,300) = 0..60 mỗi bước 5, rồi tới 300 mỗi bước 15. */
  static float[] moc(float tu, float... buocToi) {
    java.util.ArrayList<Float> a = new java.util.ArrayList<>();
    a.add(tu);
    double v = tu;
    for (int i = 0; i < buocToi.length; i += 2) {
      int n = (int) Math.round((buocToi[i + 1] - v) / buocToi[i]);
      double goc = v;
      for (int k = 1; k <= n; k++) { v = goc + k * (double) buocToi[i]; a.add((float) (Math.round(v * 1000) / 1000.0)); }
    }
    float[] r = new float[a.size()];
    for (int i = 0; i < r.length; i++) r[i] = a.get(i);
    return r;
  }
}
