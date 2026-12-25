package dev.n3on.tua;

import android.icu.text.RuleBasedCollator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Sắp xếp danh sách phát. */
final class XepDs {
  static final int BAN_DAU = 0, TEN = 1, SUA = 2, THEM = 3, CO = 4, DAI = 5;
  static final String[] NHAN = {"Ban đầu", "Tên", "Ngày sửa", "Ngày thêm", "Dung lượng", "Thời lượng"};

  private static long so(Muc m, int kieu) { return kieu == SUA ? m.sua : kieu == THEM ? m.tao : kieu == CO ? m.co : kieu == DAI ? m.daiMs : m.thuTu; }

  /** Chỉ hỏi những cách xếp có dữ liệu. */
  static boolean duoc(List<Muc> ds, int kieu) {
    if (kieu == BAN_DAU || kieu == TEN) return true;
    for (Muc m : ds) if (so(m, kieu) > 0) return true;
    return false;
  }

  /** Lần bấm đầu: ngày và dung lượng thì mới nhất, lớn nhất lên trước. */
  static boolean nguocLucDau(int kieu) { return kieu >= SUA; }

  static List<Muc> xep(List<Muc> ds, int kieu, boolean nguoc) {
    RuleBasedCollator tt = CungThuMuc.thuTu();
    Comparator<Muc> ten = (x, y) -> tt.compare(String.valueOf(x.ten), String.valueOf(y.ten));
    Comparator<Muc> s = kieu == TEN ? ten : Comparator.comparingLong(m -> so(m, kieu));
    if (nguoc) s = s.reversed();
    List<Muc> r = new ArrayList<>(ds);
    r.sort(kieu == TEN || kieu == BAN_DAU ? s : s.thenComparing(ten));
    return r;
  }
}
