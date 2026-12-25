package dev.n3on.tua;

import android.content.Context;
import android.net.Uri;
import androidx.media3.common.C;
import androidx.media3.common.DataReader;
import androidx.media3.common.Format;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.text.Cue;
import androidx.media3.common.util.ParsableByteArray;
import androidx.media3.datasource.DataSpec;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.extractor.DefaultExtractorInput;
import androidx.media3.extractor.DiscardingTrackOutput;
import androidx.media3.extractor.Extractor;
import androidx.media3.extractor.ExtractorOutput;
import androidx.media3.extractor.PositionHolder;
import androidx.media3.extractor.SeekMap;
import androidx.media3.extractor.TrackOutput;
import androidx.media3.extractor.mkv.MatroskaExtractor;
import androidx.media3.extractor.mp4.Mp4Extractor;
import androidx.media3.extractor.text.CueDecoder;
import androidx.media3.extractor.text.CuesWithTiming;
import androidx.media3.extractor.text.DefaultSubtitleParserFactory;
import androidx.media3.extractor.text.SubtitleParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Lấy trọn phụ đề nhúng của một phim: nhờ Jellyfin tách sẵn, hoặc tự đọc tệp MKV trong máy. */
final class TrichLoi {
  private static final class Gom {
    final List<long[]> gio = new ArrayList<>();
    final List<List<Cue>> loi = new ArrayList<>();
    void them(CuesWithTiming c) {
      if (c.cues.isEmpty() || c.startTimeUs == C.TIME_UNSET) return;
      gio.add(new long[] {c.startTimeUs, c.durationUs == C.TIME_UNSET ? KhoLoi.CHUA_RO : c.startTimeUs + c.durationUs});
      loi.add(c.cues);
    }
    KhoLoi<List<Cue>> xong() { return loi.isEmpty() ? null : new KhoLoi<>(gio, loi); }
  }

  /** Địa chỉ phụ đề đã tách trên Jellyfin. chiSo là số thứ tự luồng trong tệp. */
  static String diaChi(Uri video, String id, int chiSo, boolean ass) {
    String ms = video.getQueryParameter("mediaSourceId");
    return Jelly.gocTu(video) + "/Videos/" + id + "/" + (ms == null ? id : ms) + "/Subtitles/" + chiSo + "/0/Stream." + (ass ? "ass" : "srt");
  }

  /** Lần đầu máy chủ phải đọc hết phim để tách, có thể mất 10 tới 20 giây; các lần sau có ngay. */
  static byte[] tai(String diaChi) throws IOException {
    HttpURLConnection h = (HttpURLConnection) new URL(diaChi).openConnection();
    try {
      h.setConnectTimeout(5000);
      h.setReadTimeout(180_000);
      if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
      ByteArrayOutputStream o = new ByteArrayOutputStream();
      byte[] b = new byte[16384];
      try (InputStream in = h.getInputStream()) {
        for (int n; (n = in.read(b)) > 0; ) { o.write(b, 0, n); if (o.size() > 32 << 20) throw new IOException("phu de qua lon"); }
      }
      return o.toByteArray();
    } finally { h.disconnect(); }
  }

  /** Tệp phụ đề rời, trên mạng hoặc trong máy. */
  static byte[] docRoi(Context c, Uri u) throws IOException {
    if (String.valueOf(u.getScheme()).startsWith("http")) return tai(u.toString());
    try (InputStream in = c.getContentResolver().openInputStream(u)) {
      if (in == null) throw new IOException("khong mo duoc phu de");
      return in.readNBytes(32 << 20);
    }
  }

  /** Các phông đính kèm mà Jellyfin tách ra từ tệp phim. */
  static List<byte[]> phongKem(Uri video, String id, List<Integer> so) {
    String ms = video.getQueryParameter("mediaSourceId");
    List<byte[]> r = new ArrayList<>();
    long tong = 0;
    for (int k : so) {
      try {
        byte[] b = tai(Jelly.gocTu(video) + "/Videos/" + id + "/" + (ms == null ? id : ms) + "/Attachments/" + k);
        if ((tong += b.length) > 96 << 20) break;
        r.add(b);
      } catch (IOException e) { android.util.Log.w("Tua", "chua lay duoc phong kem: " + e.getMessage()); }
    }
    return r;
  }

  static KhoLoi<List<Cue>> doc(byte[] b, boolean ass) { return doc(b, ass ? MimeTypes.TEXT_SSA : MimeTypes.APPLICATION_SUBRIP); }

  static KhoLoi<List<Cue>> doc(byte[] b, String kieu) {
    Gom g = new Gom();
    SubtitleParser p = new DefaultSubtitleParserFactory().create(new Format.Builder()
        .setSampleMimeType(kieu).build());
    p.parse(b, 0, b.length, SubtitleParser.OutputOptions.allCues(), g::them);
    return g.xong();
  }

  /** Đọc lướt cả tệp MKV trong máy, chỉ giữ lại một luồng phụ đề. */
  static KhoLoi<List<Cue>> tuTep(Context c, Uri u, int soLuong, BooleanSupplier huy) throws IOException {
    Gom g = new Gom();
    return quet(c, u, new MatroskaExtractor(new DefaultSubtitleParserFactory(), MatroskaExtractor.FLAG_DISABLE_SEEK_FOR_CUES), id -> id == soLuong ? new Nhan(g) : null, huy) ? g.xong() : null;
  }

  /** Đọc lướt cả tệp MP4 trong máy, chỉ giữ lại một luồng phụ đề. */
  static KhoLoi<List<Cue>> tuTepMp4(Context c, Uri u, int soLuong, BooleanSupplier huy) throws IOException {
    Gom g = new Gom();
    return quet(c, u, new Mp4Extractor(new DefaultSubtitleParserFactory(), 0), id -> id == soLuong ? new Nhan(g) : null, huy) ? g.xong() : null;
  }

  /** Đọc hết tệp. false nếu bị huỷ hoặc tệp hỏng. */
  private static boolean quet(Context c, Uri u, Extractor x, java.util.function.IntFunction<TrackOutput> chon, BooleanSupplier huy) throws IOException {
    DefaultDataSource ds = new DefaultDataSource.Factory(c).createDataSource();
    try {
      long dai = ds.open(new DataSpec(u));
      x.init(new ExtractorOutput() {
        @Override public TrackOutput track(int id, int loai) { TrackOutput t = chon.apply(id); return t != null ? t : new DiscardingTrackOutput(); }
        @Override public void endTracks() {}
        @Override public void seekMap(SeekMap s) {}
      });
      DefaultExtractorInput in = new DefaultExtractorInput(ds, 0, dai);
      PositionHolder cho = new PositionHolder();
      int kq = Extractor.RESULT_CONTINUE;
      while (kq == Extractor.RESULT_CONTINUE) { if (huy.getAsBoolean()) return false; kq = x.read(in, cho); }
      return kq == Extractor.RESULT_END_OF_INPUT;
    } finally {
      x.release();
      ds.close();
    }
  }

  /** Phụ đề .ass lấy nguyên dạng từ MKV trong máy. */
  static final class Nguyen { String ass; final List<byte[]> phong = new ArrayList<>(); }

  private static final class MkvNguyen extends MatroskaExtractor {
    private static final int KEM = 0x1941A469, TEP = 0x61A7, TEN = 0x466E, KIEU = 0x4660, NOI_DUNG = 0x465C;
    private final Nguyen n;
    private String ten = "", kieu = "";
    MkvNguyen(Nguyen n) { super(SubtitleParser.Factory.UNSUPPORTED, FLAG_DISABLE_SEEK_FOR_CUES | FLAG_EMIT_RAW_SUBTITLE_DATA); this.n = n; }
    @Override protected int getElementType(int id) {
      return id == KEM || id == TEP ? androidx.media3.extractor.mkv.EbmlProcessor.ELEMENT_TYPE_MASTER : id == TEN || id == KIEU ? androidx.media3.extractor.mkv.EbmlProcessor.ELEMENT_TYPE_STRING
          : id == NOI_DUNG ? androidx.media3.extractor.mkv.EbmlProcessor.ELEMENT_TYPE_BINARY : super.getElementType(id);
    }
    @Override protected boolean isLevel1Element(int id) { return id == KEM || super.isLevel1Element(id); }
    @Override protected void startMasterElement(int id, long cho, long co) throws androidx.media3.common.ParserException {
      if (id == TEP) ten = kieu = ""; else if (id != KEM) super.startMasterElement(id, cho, co);
    }
    @Override protected void endMasterElement(int id) throws androidx.media3.common.ParserException { if (id != TEP && id != KEM) super.endMasterElement(id); }
    @Override protected void stringElement(int id, String v) throws androidx.media3.common.ParserException {
      if (id == TEN) ten = v; else if (id == KIEU) kieu = v; else super.stringElement(id, v);
    }
    @Override protected void binaryElement(int id, int co, androidx.media3.extractor.ExtractorInput in) throws IOException {
      if (id != NOI_DUNG) { super.binaryElement(id, co, in); return; }
      if (!laPhong(ten, kieu) || co > 48 << 20) { in.skipFully(co); return; }
      byte[] b = new byte[co];
      in.readFully(b, 0, co);
      n.phong.add(b);
    }
  }

  static boolean laPhong(String ten, String kieu) {
    return (ten + "|" + kieu).toLowerCase(java.util.Locale.ROOT).matches(".*(\\.(ttf|otf|ttc)\\||font|opentype).*");
  }

  static Nguyen assTuTep(Context c, Uri u, int soLuong, BooleanSupplier huy) throws IOException {
    Nguyen n = new Nguyen();
    String[] dau = {""};
    List<Object[]> cau = new ArrayList<>();
    if (!quet(c, u, new MkvNguyen(n), id -> id != soLuong ? null : new NhanTho(f -> { if (f.initializationData.size() > 1) dau[0] = AssDoc.chu(f.initializationData.get(1)); }, (gio, s) -> {
      // Media3 đưa ra "Dialogue: bắt đầu, dài, ReadOrder, Layer, Style, ...".
      String[] o = s.substring(s.indexOf(':') + 1).trim().split(",", 4), t = o[1].split("[:.]");
      long dai = (Long.parseLong(t[0]) * 360_000 + Long.parseLong(t[1]) * 6000 + Long.parseLong(t[2]) * 100 + Long.parseLong(t[3])) * 10_000;
      cau.add(new Object[] {gio, gio + dai, o[3], Integer.parseInt(o[2].trim())});
    }), huy) || cau.isEmpty()) return null;
    cau.sort((a, b) -> Integer.compare((Integer) a[3], (Integer) b[3])); // thứ tự gốc quyết định câu nào nằm trên khi trùng giờ
    n.ass = AssDoc.ghep(dau[0], cau);
    return n;
  }

  private interface CoCau { void co(long gio, String s); }

  private static final class NhanTho implements TrackOutput {
    private final java.util.function.Consumer<Format> dau;
    private final CoCau ra;
    private byte[] b = new byte[4096];
    private int n;
    NhanTho(java.util.function.Consumer<Format> dau, CoCau ra) { this.dau = dau; this.ra = ra; }
    private void rong(int them) { if (n + them > b.length) b = java.util.Arrays.copyOf(b, Math.max(b.length * 2, n + them)); }
    @Override public void format(Format f) { dau.accept(f); }
    @Override public int sampleData(DataReader r, int len, boolean het, int phan) throws IOException {
      rong(len);
      int k = r.read(b, n, len);
      if (k == C.RESULT_END_OF_INPUT) { if (het) return k; throw new java.io.EOFException(); }
      n += k;
      return k;
    }
    @Override public void sampleData(ParsableByteArray d, int len, int phan) { rong(len); d.readBytes(b, n, len); n += len; }
    @Override public void sampleMetadata(long gio, int co, int len, int lui, CryptoData x) {
      try { ra.co(gio, new String(b, n - lui - len, len, java.nio.charset.StandardCharsets.UTF_8).replace("\0", "")); }
      catch (RuntimeException e) { android.util.Log.w("Tua", "bo mot cau ass hong"); }
      System.arraycopy(b, n - lui, b, 0, lui);
      n = lui;
    }
  }

  private static final class Nhan implements TrackOutput {
    private final Gom g;
    private final CueDecoder giai = new CueDecoder();
    private byte[] b = new byte[4096];
    private int n;

    Nhan(Gom g) { this.g = g; }
    private void rong(int them) { if (n + them > b.length) b = java.util.Arrays.copyOf(b, Math.max(b.length * 2, n + them)); }

    @Override public void format(Format f) {}
    @Override public int sampleData(DataReader r, int len, boolean het, int phan) throws IOException {
      rong(len);
      int k = r.read(b, n, len);
      if (k == C.RESULT_END_OF_INPUT) { if (het) return k; throw new java.io.EOFException(); }
      n += k;
      return k;
    }
    @Override public void sampleData(ParsableByteArray d, int len, int phan) {
      rong(len);
      d.readBytes(b, n, len);
      n += len;
    }
    @Override public void sampleMetadata(long gio, int co, int len, int lui, CryptoData x) {
      CuesWithTiming c = giai.decode(gio, b, n - lui - len, len);
      g.them(c);
      System.arraycopy(b, n - lui, b, 0, lui);
      n = lui;
    }
  }
}
