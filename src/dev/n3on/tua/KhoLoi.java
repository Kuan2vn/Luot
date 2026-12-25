package dev.n3on.tua;

import java.util.ArrayList;
import java.util.List;

/**
 * Toàn bộ lời thoại của một phim, tra theo thời gian. Trình phát thường chỉ đọc phụ đề từ khung hình khoá gần nhất,
 * nên tua vào giữa một câu đã hiện từ trước đó thì mất câu ấy. Có đủ lời thoại thì tua vào đâu cũng tìm ra.
 */
final class KhoLoi<T> {
  static final long CHUA_RO = Long.MIN_VALUE;
  private final long[] tu, den, xa; // xa: giờ kết thúc muộn nhất tính tới câu này, để biết khi nào thôi tìm lùi
  private final List<T> loi = new ArrayList<>();

  /** ds: mỗi phần tử là {bắt đầu, kết thúc hoặc CHUA_RO}, cùng thứ tự với noiDung. */
  KhoLoi(List<long[]> ds, List<T> noiDung) {
    int n = ds.size();
    Integer[] tt = new Integer[n];
    for (int i = 0; i < n; i++) tt[i] = i;
    java.util.Arrays.sort(tt, (a, b) -> Long.compare(ds.get(a)[0], ds.get(b)[0]));
    tu = new long[n];
    den = new long[n];
    xa = new long[n];
    for (int i = 0; i < n; i++) { tu[i] = ds.get(tt[i])[0]; loi.add(noiDung.get(tt[i])); }
    for (int i = 0; i < n; i++) {
      long d = ds.get(tt[i])[1];
      if (d == CHUA_RO) { // không ghi giờ kết thúc: hiện tới câu sau
        int k = i + 1;
        while (k < n && tu[k] == tu[i]) k++;
        d = k < n ? tu[k] : tu[i] + 5_000_000;
      }
      den[i] = d;
      xa[i] = i > 0 ? Math.max(xa[i - 1], d) : d;
    }
  }

  int so() { return tu.length; }
  long het() { return xa.length == 0 ? 0 : xa[xa.length - 1]; }

  /** Các câu đang hiện ở thời điểm t, theo thứ tự bắt đầu. */
  List<T> luc(long t) {
    List<T> r = new ArrayList<>();
    for (int i = cuoi(t); i >= 0 && xa[i] > t; i--) if (den[i] > t) r.add(0, loi.get(i));
    return r;
  }

  /** Dấu của tập câu đang hiện: đổi khi và chỉ khi có câu vào hoặc ra. 0 là không có câu nào. */
  long dau(long t) {
    long h = 0;
    for (int i = cuoi(t); i >= 0 && xa[i] > t; i--) if (den[i] > t) h = h * 1_000_003 + i + 1;
    return h;
  }

  private int cuoi(long t) {
    int a = 0, b = tu.length;
    while (a < b) { int m = (a + b) >>> 1; if (tu[m] <= t) a = m + 1; else b = m; }
    return a - 1;
  }
}
