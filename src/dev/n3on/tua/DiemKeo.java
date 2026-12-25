package dev.n3on.tua;

/**
 * Chọn khung nào hiện tiếp theo khi đang kéo, để hình luôn chạy theo tay. Ngón tay dừng thì luôn tới đúng khung.
 * Mọi điểm trung gian đều nằm giữa khung đang hiện và ngón tay, nên hình không bao giờ chạy ngược hay vượt quá tay.
 */
final class DiemKeo {
  /** Khung khoá gần nhất không sau t, và khung khoá ngay sau t (ms); -1 nếu không có. */
  interface Khoa { long truoc(long ms); long sau(long ms); }

  private static final float NHANH = 35; // ms chờ tối đa mong muốn giữa hai hình
  /** Số ms thật để giải mã 1 ms phim, tự đo trên máy này với video này. */
  private float gia = .03f;

  void moi() { gia = .03f; }

  /** hien: khung đang hiện, den: chỗ ngón tay. */
  long tiep(long hien, long den, Khoa k) {
    if (hien == den || k == null) return den;
    long t = k.truoc(den);
    if (den > hien) {
      if (t > hien + 1 && t <= den) return (den - t) * gia <= NHANH ? den : t; // có khung khoá trên đường đi
      return Math.min(den, hien + Math.max(Math.max(45, (den - hien) / 5), (long) (NHANH / gia))); // cùng đoạn: giải mã tiếp, hiện dần các khung đi qua
    }
    if (t < 0 || (den - t) * gia <= NHANH) return den;
    long s = k.sau(den);
    return s > den && s < hien - 1 ? s : den;
  }

  /** Đang chờ khung gui khá lâu mà ngón tay đã qua một khung khoá: nên bỏ để hiện khung khoá đó ngay. */
  boolean nenBo(long hien, long gui, long den, long daCho, Khoa k) {
    if (k == null || den == gui || gui == k.truoc(gui)) return false;
    if (den > gui ? daCho < 90 || k.truoc(den) <= gui : gui >= hien || (gui - k.truoc(gui)) * gia - daCho < 60) return false; // sắp xong rồi thì để yên
    long t = tiep(hien, den, k);
    return (t - k.truoc(t)) * gia <= NHANH;
  }

  /** Ghi lại một lần tới nơi để đoán lần sau. */
  void daToi(long hien, long toi, long matMs, Khoa k) {
    if (k == null || matMs <= 0) return;
    long t = k.truoc(toi), dai = toi > hien && t <= hien ? toi - hien : toi - t;
    if (dai < 200) return;
    gia += (Math.max(.002f, Math.min(1, (float) matMs / dai)) - gia) * .3f;
  }
}
