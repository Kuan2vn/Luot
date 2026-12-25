package dev.n3on.tua;

import android.net.Uri;
import androidx.media3.common.MediaItem;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Một video trong danh sách phát. */
final class Muc {
  private static final Pattern ID = Pattern.compile("/videos/([0-9a-f]{8}-?[0-9a-f]{4}-?[0-9a-f]{4}-?[0-9a-f]{4}-?[0-9a-f]{12})/", Pattern.CASE_INSENSITIVE);
  final Uri uri;
  String ten;
  /** Mã video trên Jellyfin, null nếu là tệp trong máy. */
  String id;
  /** Đường dẫn tệp trên máy chủ, nếu biết. */
  String duongDan;
  long daiMs, viTriMs;
  /** Số thứ tự trong tệp của các phụ đề nhúng, theo máy chủ. null là chưa biết. */
  List<Integer> pdTrong;
  List<MediaItem.SubtitleConfiguration> phuDe = new ArrayList<>();
  /** Phông đính trong tệp, theo số thứ tự của máy chủ. */
  List<Integer> dinhKem = new ArrayList<>();
  /** Phụ đề người dùng thêm (tải về, tự mở) và phụ đề cùng tên nằm cạnh video. themTep: tên tệp trong kho của Lướt, null nếu là tệp cạnh video. */
  List<MediaItem.SubtitleConfiguration> them = new ArrayList<>();
  List<String> themTep = new ArrayList<>();
  boolean daNap;

  /** Tên và cỡ tệp trong máy, nếu biết. */
  String tenTep;
  long co = -1;
  /** Lúc sửa lần cuối và lúc thêm vào, ms; 0 là chưa biết. */
  long sua, tao;
  /** Thứ tự lúc nhận danh sách. */
  int thuTu;

  Muc(Uri uri, String ten) {
    this.uri = uri;
    this.ten = ten;
    id = maJelly(uri);
  }

  List<MediaItem.SubtitleConfiguration> moiPhuDe() {
    List<MediaItem.SubtitleConfiguration> r = new ArrayList<>(phuDe);
    r.addAll(them);
    return r;
  }

  static String maJelly(Uri u) {
    if (u == null || u.getScheme() == null || !u.getScheme().startsWith("http")) return null;
    Matcher m = ID.matcher(String.valueOf(u.getPath()));
    return m.find() ? m.group(1).replace("-", "").toLowerCase(java.util.Locale.ROOT) : null;
  }

  void datTep(String ten, long co) { if (ten != null) { tenTep = ten; this.co = co; } }

  /** Khoá để nhớ chỗ xem và các dấu trang. Tệp trong máy tính theo tên và cỡ, vì mỗi ứng dụng gọi nó bằng một địa chỉ khác. */
  String khoa() { return id != null ? id : tenTep != null && co > 0 ? "t" + Integer.toHexString(tenTep.hashCode()) + Long.toHexString(co) : khoaCu(); }
  String khoaCu() { return Integer.toHexString(uri.toString().hashCode()); }
}
