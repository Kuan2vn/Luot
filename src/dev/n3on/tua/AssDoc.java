package dev.n3on.tua;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Một phụ đề .ass: xem nó cần những phông nào, lấy phông đính trong tệp, và đổi tên phông thiếu sang phông thay thế. */
final class AssDoc {
  private static final Pattern FN = Pattern.compile("(\\\\fn)([^\\\\}]*)"), NGOAC = Pattern.compile("\\{[^}]*\\}");
  private static final Pattern DAM = Pattern.compile("\\\\b(1|[6-9]00)"), NGHIENG = Pattern.compile("\\\\i1");
  private final List<String> dong = new ArrayList<>();
  /** Phông đính trong mục [Fonts]. */
  final List<byte[]> phong = new ArrayList<>();
  /** Tên phông thật sự được dùng (chữ thường) -> các chữ cái sẽ viết bằng phông đó. */
  final Map<String, Set<Integer>> dung = new LinkedHashMap<>();
  boolean dam, nghieng;
  private int cotPhong = 1;

  static boolean la(String s) { return s.regionMatches(true, 0, "[Script Info]", 0, 13) || s.contains("[V4+ Styles]") || s.contains("[V4 Styles]"); }

  /** Phụ đề Việt cũ có đủ kiểu mã: UTF-8, UTF-16, Windows-1258. */
  static String chu(byte[] b) {
    if (b.length > 1 && (b[0] == -1 && b[1] == -2 || b[0] == -2 && b[1] == -1)) return new String(b, StandardCharsets.UTF_16);
    String s;
    try { s = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(b)).toString(); }
    catch (CharacterCodingException e) { s = new String(b, Charset.isSupported("windows-1258") ? Charset.forName("windows-1258") : StandardCharsets.ISO_8859_1); }
    return s.startsWith("\uFEFF") ? s.substring(1) : s;
  }

  /** Ghép lại tệp .ass từ phần đầu và các câu {đầu us, cuối us, "Layer,Style,...,Text"} lấy ra khỏi MKV. */
  static String ghep(String dau, List<Object[]> cau) {
    int i = dau.toLowerCase(Locale.ROOT).indexOf("[events]");
    StringBuilder s = new StringBuilder(i < 0 ? dau : dau.substring(0, i)).append("\n[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n");
    for (Object[] c : cau) {
      String t = (String) c[2];
      int p = t.indexOf(',');
      s.append("Dialogue: ").append(t, 0, p).append(',').append(gio((Long) c[0])).append(',').append(gio((Long) c[1])).append(t.substring(p)).append('\n');
    }
    return s.toString();
  }

  private static String gio(long us) {
    long x = us / 10_000;
    return String.format(Locale.ROOT, "%d:%02d:%02d.%02d", x / 360_000, x / 6000 % 60, x / 100 % 60, x % 100);
  }

  AssDoc(String s) {
    String muc = "";
    ByteArrayOutputStream tep = null;
    Map<String, String[]> kieu = new HashMap<>();
    int[] cotKieu = {0, 1, 7, 8}, cotCau = {3, 9};
    for (String x : s.split("\r\n|\r|\n", -1)) {
      String t = x.trim();
      // Dòng dữ liệu phông chỉ có ký tự 33..96, nên có chữ thường thì chắc chắn là tên mục.
      if (t.startsWith("[") && t.endsWith("]") && !t.equals(t.toUpperCase(Locale.ROOT))) { muc = t.toLowerCase(Locale.ROOT); tep = null; }
      if (muc.equals("[fonts]")) {
        if (t.regionMatches(true, 0, "fontname:", 0, 9)) { if (tep != null) phong.add(tep.toByteArray()); tep = new ByteArrayOutputStream(); }
        else if (tep != null && t.isEmpty()) { phong.add(tep.toByteArray()); tep = null; }
        else if (tep != null) giai(t, tep);
        continue;
      }
      if (tep != null) tep = null;
      dong.add(x);
      int h = t.indexOf(':');
      if (h < 0) continue;
      String k = t.substring(0, h).trim().toLowerCase(Locale.ROOT), v = t.substring(h + 1).trim();
      if (muc.contains("styles]")) {
        if (k.equals("format")) { cotKieu = cot(v, "name", "fontname", "bold", "italic"); cotPhong = cotKieu[1]; }
        else if (k.equals("style")) {
          String[] o = v.split(",");
          if (o.length > cotKieu[1] && cotKieu[0] >= 0 && cotKieu[1] >= 0) kieu.put(ten(o[cotKieu[0]]), new String[] {ho(o[cotKieu[1]]), o(o, cotKieu[2]), o(o, cotKieu[3])});
        }
      } else if (muc.equals("[events]")) {
        if (k.equals("format")) cotCau = cot(v, "style", "text");
        else if (k.equals("dialogue") && cotCau[1] >= 0) cau(v.split(",", cotCau[1] + 1), cotCau, kieu);
      }
    }
    dung.remove("");
  }

  private static int[] cot(String v, String... ten) {
    List<String> c = Arrays.asList(v.toLowerCase(Locale.ROOT).replace(" ", "").split(","));
    int[] r = new int[ten.length];
    for (int i = 0; i < r.length; i++) r[i] = c.indexOf(ten[i]);
    return r;
  }
  private static String o(String[] a, int i) { return i >= 0 && i < a.length ? a[i].trim() : "0"; }
  private static String ten(String s) { return s.trim().replaceFirst("^\\*+", ""); }
  /** Dấu @ ở đầu là kiểu viết dọc, không thuộc tên phông. */
  private static String ho(String s) { s = s.trim(); return (s.startsWith("@") ? s.substring(1) : s).toLowerCase(Locale.ROOT); }

  private void cau(String[] o, int[] cot, Map<String, String[]> kieu) {
    if (o.length <= cot[1]) return;
    String[] k = kieu.get(ten(o(o, cot[0])));
    if (k == null) k = kieu.get("Default");
    String t = o[cot[1]];
    Set<String> ho = new LinkedHashSet<>();
    if (k != null) { ho.add(k[0]); dam |= !k[1].equals("0"); nghieng |= !k[2].equals("0"); }
    if (t.indexOf('{') >= 0) {
      Matcher m = FN.matcher(t);
      while (m.find()) if (!m.group(2).trim().isEmpty()) ho.add(ho(m.group(2)));
      dam |= DAM.matcher(t).find();
      nghieng |= NGHIENG.matcher(t).find();
      t = NGOAC.matcher(t).replaceAll("");
    }
    t = t.replaceAll("\\\\[Nnh]", " ");
    for (String h : ho) {
      Set<Integer> c = dung.computeIfAbsent(h, z -> new HashSet<>());
      for (int i = 0; i < t.length(); i += Character.charCount(t.codePointAt(i))) if (Character.isLetter(t.codePointAt(i))) c.add(t.codePointAt(i));
    }
  }

  private static void giai(String t, ByteArrayOutputStream r) {
    for (int i = 0; i < t.length(); i += 4) {
      int n = Math.min(4, t.length() - i), v = 0;
      for (int k = 0; k < 4; k++) v = v << 6 | (k < n ? t.charAt(i + k) - 33 & 63 : 0);
      if (n > 1) r.write(v >> 16);
      if (n > 2) r.write(v >> 8);
      if (n > 3) r.write(v);
    }
  }

  /** Nội dung .ass sau khi đổi tên phông: doi là tên cũ (chữ thường) -> tên mới. */
  byte[] viet(Map<String, String> doi) {
    StringBuilder s = new StringBuilder();
    for (String x : dong) {
      String t = x.trim();
      if (!doi.isEmpty() && t.regionMatches(true, 0, "Style:", 0, 6)) {
        String[] o = t.substring(6).split(",", -1);
        String m = o.length > cotPhong && cotPhong >= 0 ? doi.get(ho(o[cotPhong])) : null;
        if (m != null) { o[cotPhong] = (o[cotPhong].trim().startsWith("@") ? "@" : "") + m; x = "Style:" + String.join(",", o); }
      } else if (!doi.isEmpty() && x.contains("\\fn")) {
        Matcher m = FN.matcher(x);
        StringBuilder r = new StringBuilder();
        while (m.find()) {
          String n = doi.get(ho(m.group(2)));
          m.appendReplacement(r, Matcher.quoteReplacement(n == null ? m.group() : m.group(1) + (m.group(2).trim().startsWith("@") ? "@" : "") + n));
        }
        x = m.appendTail(r).toString();
      }
      s.append(x).append('\n');
    }
    return s.toString().getBytes(StandardCharsets.UTF_8);
  }
}
