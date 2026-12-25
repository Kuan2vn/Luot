package dev.n3on.tua;

/** Ghi lại các khung vừa đưa ra màn hình (thời điểm trong phim, thời điểm hiện), để biết phát tiếp có đúng khung và có đều không. */
final class NhatHinh {
  private static final int N = 4096;
  private final long[] phim = new long[N], hien = new long[N];
  private int n, moc;
  private long mocNano;
  private volatile long cuoiUs = Long.MIN_VALUE;

  /** phimUs: giờ của bộ phát, cùng thước với đồng hồ tiếng. */
  synchronized void hinh(long phimUs, long hienNano, long lechUs) {
    phim[n % N] = phimUs; hien[n % N] = hienNano; n++;
    cuoiNano = hienNano;
    cuoiUs = phimUs;
    trongPhim = phimUs - lechUs;
  }

  // ---------- Số khung mỗi giây và bitrate đo thật ----------

  private final long[] napUs = new long[256];
  private final int[] napCo = new int[256];
  private int soNap;

  synchronized void nap(long us, int co) { napUs[soNap & 255] = us; napCo[soNap & 255] = co; soNap++; }

  /** Bitrate hình quanh chỗ đang xem (khoảng 2 giây phim vừa đưa vào bộ giải mã), 0 nếu chưa đủ. */
  synchronized double bitrate() {
    int so = Math.min(soNap, 256);
    if (so < 12) return 0;
    long cuoi = napUs[soNap - 1 & 255], min = Long.MAX_VALUE, max = Long.MIN_VALUE, tong = 0;
    int dem = 0;
    for (int i = 1; i <= so; i++) {
      long t = napUs[soNap - i & 255];
      if (Math.abs(t - cuoi) > 2_000_000) break; // vừa tua, phần trước là chỗ khác
      min = Math.min(min, t); max = Math.max(max, t);
      tong += napCo[soNap - i & 255];
      dem++;
    }
    return dem < 12 || max <= min ? 0 : tong * 8e6 / ((max - min) * (double) dem / (dem - 1));
  }

  private static final float[] CHUAN = {23.976f, 24, 25, 29.97f, 30, 48, 50, 59.94f, 60, 90, 119.88f, 120};

  private final long[] vaoUs = new long[256];
  private int soVao, dauVideo;

  /** Mọi khung đọc từ tệp, theo thứ tự giải mã, kể cả khung sau đó bị bỏ vì máy không kịp: máy chậm vẫn đo đúng nhịp của video. */
  synchronized void vao(long us) { vaoUs[soVao++ & 255] = us; }

  /** Sang video khác: không tính các khung của video trước. */
  synchronized void videoMoi() { dauVideo = soVao; }

  /** Mức chuẩn thấp nhất đủ cho f khung mỗi giây. */
  static float chuan(float f) {
    float gan = 0;
    for (float c : CHUAN) if (Math.abs(f - c) < Math.abs(f - gan)) gan = c;
    if (Math.abs(f - gan) < f * .01f) return gan;
    for (float c : CHUAN) if (c >= f * .97f) return c;
    return f;
  }

  /** Đo quanh chỗ đang xem: {khung mỗi giây, 1 nếu nhịp đều và 0 nếu thay đổi, chỗ dày khung nhất đạt bao nhiêu}. null là chưa đủ khung liền nhau. */
  synchronized float[] doKhung() {
    long[] t = new long[152], x = new long[144];
    int co = 0, so = 0, vua = 0;
    long het = 0, dem = 0;
    for (int i = soVao - 1; i >= dauVideo && i > soVao - 256 && co < t.length; i--) {
      if (co > 0 && Math.abs(vaoUs[i & 255] - vaoUs[i + 1 & 255]) > 1_500_000) break; // vừa tua
      t[co++] = vaoUs[i & 255];
    }
    java.util.Arrays.sort(t, 0, co);
    // Mấy khung xa nhất tới trước các khung nằm giữa chúng, chưa tính được
    for (int i = co - 7; i > 0 && so < x.length; i--) {
      long k = t[i] - t[i - 1];
      if (k == 0) continue; // tua lại chỗ vừa đọc
      if (k > 500_000) break;
      x[so++] = k; het += k;
    }
    if (so < 24) return null;
    // Tính theo từng 12 khung liền nhau, để giờ khung xê dịch lặt vặt không bị coi là nhanh hơn
    long nhom = 0, it = Long.MAX_VALUE;
    for (int i = 0; i < so; i++) { nhom += x[i]; if (i >= 12) nhom -= x[i - 12]; if (i >= 11) it = Math.min(it, nhom); }
    float day = chuan(12e6f / it);
    long[] xep = java.util.Arrays.copyOf(x, so);
    java.util.Arrays.sort(xep);
    // Tệp mkv làm tròn giờ tới 1 ms. Máy rớt vài khung thì có khoảng cách gấp đôi, không tính là đổi nhịp.
    for (int i = 0; i < so; i++) { if (Math.abs(x[i] - xep[so / 2]) <= 2100) vua++; dem += Math.round((double) x[i] / xep[so / 2]); }
    boolean deu = vua >= so * .9f;
    float f = (deu ? dem : so) * 1e6f / het;
    if (deu) {
      float gan = 0;
      for (float c : CHUAN) if (Math.abs(f - c) < c * .0009f && Math.abs(f - c) < Math.abs(f - gan)) gan = c;
      if (gan > 0) return new float[] {gan, 1, gan};
    }
    return new float[] {f, deu ? 1 : 0, deu ? f : day};
  }

  /** Người dùng muốn xoay hình thêm bao nhiêu độ theo chiều kim đồng hồ: 0, 90, 180, 270. */
  volatile int xoay;

  /** Số khung phụ đã bỏ trước khi giải mã. */
  volatile int boQua;
  private volatile long trongPhim = Long.MIN_VALUE;
  /** Khung đang ở trên màn hình có phải là khung sẽ hiện nếu tua tới ms không. */
  boolean dungKhung(long ms, float khungGiay) { long l = trongPhim - ms * 1000; return l >= 0 && l < 950_000 / khungGiay; }

  /** Khung đang ở trên màn hình. */
  long dangHien() { return cuoiUs; }
  long trongPhimUs() { return trongPhim; }

  /** Khoảng đứng hình dài nhất (ms) từ khung cuối trước lần đánh dấu trở đi; -1 nếu chưa đủ hình. */
  synchronized int dungNhat() {
    if (moc < 1 || n - moc < 3 || n - moc > N - 2) return -1;
    long xa = 0;
    for (int i = moc; i < n; i++) xa = Math.max(xa, hien[i % N] - hien[(i - 1) % N]);
    return (int) (xa / 1_000_000);
  }

  private long cuoiNano;
  private long quaUs = Long.MIN_VALUE;
  /** Chip vừa giải xong khung này: đã đưa ra màn hình, hoặc trễ quá nên bị bỏ. */
  synchronized void qua(long phimUs) { quaUs = phimUs; }

  /** Đồng hồ phim phải chỉ bao nhiêu để khung cuối cùng đã xếp lên màn hình hiện đúng lúc nó được hẹn, nếu từ giờ chạy ở tốc độ moi. */
  synchronized long noiTiep(long nano, float moi) {
    if (cuoiUs == Long.MIN_VALUE) return cuoiUs;
    if (quaUs > cuoiUs) return quaUs; // hình đang chạy sau đồng hồ, các khung tới đây đã bị bỏ
    return cuoiUs - (long) (Math.max(-30_000_000, cuoiNano - nano) / 1000 * (double) moi);
  }

  synchronized void danhDau() { moc = n; mocNano = System.nanoTime(); }

  /** Từ lần đánh dấu gần nhất: {số hình, hình/giây, khoảng cách dài nhất ms, lệch nhịp nhiều nhất ms, ms tới hình đầu, khung đầu cách khung trước đó (ms phim)}. */
  synchronized int[] tinh(float tocDo) {
    int dau = Math.max(moc, n - N + 1), so = n - dau;
    if (so < 3 || dau < 1) return null;
    long xa = 0, lech = 0;
    for (int i = dau + 1; i < n; i++) {
      long d = hien[i % N] - hien[(i - 1) % N], p = (long) ((phim[i % N] - phim[(i - 1) % N]) * 1000 / tocDo);
      xa = Math.max(xa, d);
      lech = Math.max(lech, Math.abs(d - p));
    }
    long tong = Math.max(1, hien[(n - 1) % N] - hien[dau % N]);
    return new int[] {so, (int) ((so - 1) * 1_000_000_000L / tong), (int) (xa / 1_000_000), (int) (lech / 1_000_000),
        (int) ((hien[dau % N] - mocNano) / 1_000_000), (int) ((phim[dau % N] - phim[(dau - 1) % N]) / 1000)};
  }
}
