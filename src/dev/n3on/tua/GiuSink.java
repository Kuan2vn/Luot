package dev.n3on.tua;

import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.util.Util;
import androidx.media3.exoplayer.audio.AudioSink;
import androidx.media3.exoplayer.audio.DefaultAudioSink;
import androidx.media3.exoplayer.audio.DefaultAudioTrackProvider;
import androidx.media3.exoplayer.audio.ForwardingAudioSink;
import java.nio.ByteBuffer;

/**
 * Giữ để tăng tốc mà thả ra không giật.
 *
 * Bình thường hình chạy theo đồng hồ của loa. Loa luôn có sẵn vài trăm ms âm thanh ở tốc độ cũ, nên
 * khi đổi x4 -> x1 đồng hồ bị khựng hoặc nhảy, và hình mất vài khung. Ở đây trong lúc giữ (và ngay
 * sau khi thả) hình chạy theo đồng hồ riêng: đổi tốc độ là đổi ngay tại đúng vị trí đang hiện. Tiếng
 * được nạp lại sau đó, rồi đồng hồ riêng được nắn dần (2%, tối đa 5% khi loa trễ nhiều) cho khớp với loa.
 *
 * Lúc giữ vẫn có tiếng: loa bị xoá mỗi lần đổi tốc độ, nên đoạn tiếng vừa giải mã được giữ trong `bang` để
 * phát lại ngay từ đúng chỗ. Tắt tiếng khi giữ, hoặc tiếng không phải PCM, thì chạy câm (GIU).
 *
 * Tua xong cũng đi theo cách đó: hình chạy ngay từ khung đang thấy, không đứng đợi loa khởi động.
 */
final class GiuSink extends ForwardingAudioSink {
  interface DongHo { long nano(); }

  private static final int THUONG = 0, GIU = 1, KHOP = 2;
  private static final long CHUA = Long.MIN_VALUE;
  private static final long CUA_SO_US = 150_000, MO_LOA_US = 60_000, AN_HAN_US = 1_500_000;

  /** Đặt từ luồng giao diện ngay trước khi gọi setPlaybackParameters. */
  volatile boolean giu;
  /** Có phát tiếng trong lúc giữ không. */
  volatile boolean tieng = true;

  /** Hình tự giữ nhịp sau khi tua và khi đổi tốc độ. Tắt thì hình luôn theo loa, đúng cách mặc định của Media3. */
  volatile boolean muot = true;

  /** Một khối tiếng đã giải mã. */
  private static final class Khoi { ByteBuffer b; long pts, toi, nap; int goi; }
  private static final long GIU_LAI_US = 1_500_000, CHO_DOI_NANO = 120_000_000;
  private final java.util.ArrayList<Khoi> bang = new java.util.ArrayList<>();
  private final java.util.ArrayDeque<Khoi> ranh = new java.util.ArrayDeque<>();
  /** Khối kế tiếp trong bang cần đưa ra loa. */
  private int doc;
  /** Bộ đệm của bộ giải mã đã chép vào bang nhưng chưa trả lại. */
  private ByteBuffer daChep;
  /** Bộ đệm mới chép gần nhất, để biết loa đã ăn mất bao nhiêu nếu phải chép lại nó. */
  private ByteBuffer goc;
  private long gocPts;
  private int gocDau;
  private boolean truocGiu;
  private long moNano;
  /** Tiếng đã giải mã tới đâu, và lần gần nhất xét xem đồng hồ có chạy quá nhanh so với nó không. */
  private long cuoiUs = CHUA, nhipNano;
  private boolean hetNguon;

  /** Các khung vừa hiện; null khi chạy thử không có hình. */
  NhatHinh nhat;

  private final DongHo dongHo;
  private PlaybackParameters tocDo = PlaybackParameters.DEFAULT;
  private int cheDo = THUONG;
  private boolean dangChay, daNap, het;
  private long mocUs = CHUA, mocNano, napToiUs, thaNano, lanCuoiNano;
  private int soLanKhop;

  // ----- Độ trễ của loa: đo ở lần mở trước, để lần sau đưa tiếng vào đúng chỗ của hình (mpv cũng canh tiếng theo hình lúc bắt đầu) -----
  private static final long HAN_KHOP_US = 8_000_000;
  /** Từ lúc mở loa tới lúc nghe thấy (us thật). Tai nghe Bluetooth có thể tới 200-300 ms. */
  private volatile long treLoaUs = MO_LOA_US;
  /** Lần mở này: đã chừa trước bao nhiêu (us thật), tiếng bắt đầu từ đâu, đã nắn đồng hồ bao nhiêu (us phim). */
  private long daChua, moTuUs, daNan;

  /** Vừa mở app, hoặc đổi loa hay tai nghe: dùng số đo của lần trước với loại loa đó. */
  void datTre(long ms) { treLoaUs = ms * 1000; }
  long treLoaMs() { return treLoaUs / 1000; }
  private int byteMoiKhung, tanSo, kieuTieng;

  GiuSink(AudioSink that, DongHo dongHo) {
    super(that);
    this.dongHo = dongHo;
  }

  @SuppressWarnings("deprecation")
  static GiuSink tao(android.content.Context c, boolean soThuc, boolean tocDoCuaLoa) {
    GiuSink[] s = new GiuSink[1];
    DefaultAudioSink.AudioTrackProvider goc = new DefaultAudioTrackProvider();
    AudioSink that = new DefaultAudioSink.Builder(c).setEnableFloatOutput(soThuc).setEnableAudioOutputPlaybackParameters(tocDoCuaLoa)
        .setAudioTrackProvider((k, a, phien, ct) -> {
          android.media.AudioTrack t = goc.getAudioTrack(k, a, phien, ct);
          // Android đợi đầy bộ đệm (gần 1,5 giây phim ở x4) mới kêu. Lúc giữ và lúc thả thì kêu ngay khi có 50 ms.
          if (s[0] != null && s[0].cheDo == KHOP && !k.offload && !k.tunneling && Util.isEncodingLinearPcm(k.encoding))
            t.setStartThresholdInFrames(Math.min(t.getBufferSizeInFrames(), Math.max(1, k.sampleRate / 20)));
          return t;
        }).build();
    return s[0] = new GiuSink(that, System::nanoTime);
  }

  private long gio() {
    if (mocUs == CHUA || !dangChay) return mocUs;
    return mocUs + (long) ((dongHo.nano() - mocNano) / 1000 * (double) tocDo.speed);
  }

  private void datMoc(long us) {
    mocUs = us;
    mocNano = dongHo.nano();
  }

  @Override public void configure(Format f, int size, int[] map)
      throws ConfigurationException {
    int khung = Util.isEncodingLinearPcm(f.pcmEncoding) ? Util.getPcmFrameSize(f.pcmEncoding, f.channelCount) : 0;
    int kieu = f.pcmEncoding * 31 + f.channelCount;
    if (khung != byteMoiKhung || tanSo != f.sampleRate || kieu != kieuTieng) xoaBang(); // tiếng cũ khác kiểu, không phát lại được
    tanSo = f.sampleRate;
    byteMoiKhung = khung;
    kieuTieng = kieu;
    super.configure(f, size, map);
  }

  // ---------- Đoạn tiếng giữ lại ----------

  private void xoaBang() {
    for (Khoi k : bang) if (ranh.size() < 64) ranh.add(k);
    bang.clear();
    doc = 0;
    daChep = null;
    cuoiUs = CHUA;
  }

  /** Đang giữ mà tiếng giải mã sẵn chỉ còn dưới 150 ms nghe thật. */
  boolean canThem() {
    return cheDo == KHOP && giu && dangChay && !hetNguon && byteMoiKhung > 0 && cuoiUs != CHUA && mocUs != CHUA
        && cuoiUs - gio() < 150_000 * tocDo.speed && (doc >= bang.size() || !daNap);
  }

  /** Máy giải mã không kịp tốc độ đang giữ: cho hình chậm lại êm theo tiếng, thay vì chạy trước rồi mất tiếng. */
  private void choTieng() {
    long n = dongHo.nano(), troi = (n - nhipNano) / 1000;
    nhipNano = n;
    if (!giu || !dangChay || hetNguon || cuoiUs == CHUA || mocUs == CHUA) return;
    float nguong = 25_000 * tocDo.speed, truoc = cuoiUs - gio();
    if (truoc < nguong) mocUs -= (long) (troi * tocDo.speed * (1 - Math.max(.3f, truoc / nguong)));
  }

  /** Chép một bộ đệm vào cuối bang, bỏ phần đã phát xong từ lâu. */
  private void chep(ByteBuffer b, long pts, int goi) {
    if (b == goc && pts == gocPts) pts += Math.max(0, b.position() - gocDau) / byteMoiKhung * 1_000_000L / tanSo;
    else { goc = b; gocPts = pts; gocDau = b.position(); }
    Khoi k = ranh.poll();
    if (k == null) k = new Khoi();
    int n = b.remaining();
    if (k.b == null || k.b.capacity() < n) k.b = ByteBuffer.allocateDirect(n);
    k.b.clear();
    k.b.order(b.order());
    k.b.put(b.duplicate());
    k.b.flip();
    k.pts = k.nap = pts;
    k.toi = pts + n / byteMoiKhung * 1_000_000L / tanSo;
    k.goi = goi;
    cuoiUs = k.toi;
    bang.add(k);
    daChep = b;
    long cu = pts - (long) (GIU_LAI_US * Math.max(1, tocDo.speed));
    int bo = 0;
    while (bo < doc && bang.get(bo).toi < cu) bo++;
    if (bo == 0) return;
    for (int i = 0; i < bo; i++) if (ranh.size() < 64) ranh.add(bang.get(i));
    bang.subList(0, bo).clear();
    doc -= bo;
  }

  private void moLoa(long tuUs) {
    daNap = true;
    lanCuoiNano = dongHo.nano();
    moTuUs = tuUs;
    daNan = 0;
    daChua = (long) ((tuUs - gio()) / tocDo.speed);
  }

  /** Đưa tiếng trong bang ra loa. true: đã đưa hết, nhận thêm được. */
  private boolean bom() throws InitializationException, WriteException {
    if (cheDo == KHOP && !daNap) {
      if (dongHo.nano() < moNano) return false;
      // Chừa sẵn một đoạn cho loa khởi động; máy giải mã chậm không có đủ thì bớt dần, còn hơn im mãi.
      float chua = giu ? Math.max(0, 1 - (dongHo.nano() - moNano) / 150e6f) : 1;
      long can = gio() + (long) (treLoaUs * tocDo.speed * chua);
      while (doc < bang.size() && bang.get(doc).toi <= can) doc++;
      if (doc == bang.size()) return true;
      Khoi k = bang.get(doc);
      if (k.pts > can) return false;
      int khung = (int) ((can - k.pts) * tanSo / 1_000_000L);
      k.b.position(Math.min(k.b.limit() - byteMoiKhung, khung * byteMoiKhung));
      k.nap = k.pts + k.b.position() / byteMoiKhung * 1_000_000L / tanSo;
      moLoa(k.nap);
    }
    while (doc < bang.size()) {
      Khoi k = bang.get(doc);
      if (!super.handleBuffer(k.b, k.nap, k.goi)) return false;
      k.b.position(0);
      k.nap = k.pts;
      doc++;
    }
    return true;
  }

  /**
   * Hình luôn được xếp lên màn hình sớm 50 ms, ở x4 là 200 ms phim. Về x1 mà đồng hồ đi tiếp từ chỗ cũ thì hình đứng lại
   * cho tới khi đồng hồ đuổi kịp các khung đã xếp. Vì vậy cho đồng hồ nối tiếp từ khung cuối cùng đã xếp.
   * Chip không kịp x4 thì ngược lại, hình chạy sau đồng hồ: lùi đồng hồ về khung vừa giải xong, thay vì nhảy khung để đuổi.
   */
  private Listener nghe;
  @Override public void setListener(Listener l) { nghe = l; super.setListener(l); }

  private long lienMach(long tai, float moi) {
    if (nhat == null || tai == CHUA || tai == AudioSink.CURRENT_POSITION_NOT_SET || !dangChay) return tai;
    long x = nhat.noiTiep(dongHo.nano(), moi);
    if (x > tai) return x - tai < 70_000 * Math.max(1, tocDo.speed) ? x : tai;
    // Lùi xa nhất là hết đoạn tiếng còn giữ; giữ câm thì không có đoạn nào, lùi xa sẽ im lâu.
    long xa = cheDo == GIU || bang.isEmpty() ? 1_000_000 : Math.max(1_000_000, tai - bang.get(0).pts);
    if (moi >= tocDo.speed || tai - x <= 60_000 || tai - x > xa) return tai;
    if (nghe != null) nghe.onPositionDiscontinuity(); // không báo thì bộ phát tiếng giữ giờ cũ, không cho lùi
    return x;
  }

  /** Đổi tốc độ ngay tại chỗ đang hiện: xoá loa, rồi phát lại đoạn tiếng giữ sẵn ở tốc độ mới. */
  private void chuyen(PlaybackParameters p, long choNano) {
    long truoc = cheDo == THUONG ? super.getCurrentPositionUs(false) : gio(), tai = lienMach(truoc, p.speed);
    // Hình đang trễ thì chưa có khung nào xếp sẵn: để hình chạy đều đã, mở loa làm luồng phát bận vài chục ms.
    if (tai < truoc) choNano = Math.max(choNano, CHO_DOI_NANO);
    super.flush();
    super.setPlaybackParameters(p);
    tocDo = p;
    datLai(tai, choNano);
  }

  /** Loa đã xoá: chạy đồng hồ riêng từ tai, rồi phát lại phần tiếng còn trong bang từ đó. */
  private void datLai(long tai, long choNano) {
    for (Khoi k : bang) { k.b.position(0); k.nap = k.pts; }
    doc = 0;
    daNap = false;
    het = false;
    soLanKhop = 0;
    thaNano = lanCuoiNano = nhipNano = dongHo.nano();
    hetNguon = false;
    moNano = thaNano + choNano;
    if (tai == CHUA || tai == AudioSink.CURRENT_POSITION_NOT_SET) { mocUs = CHUA; cheDo = THUONG; return; }
    datMoc(tai);
    cheDo = KHOP;
  }

  /** Tiếng từ chỗ này trở đi còn đủ trong bang (và trong bộ giải mã), không cần đọc lại. */
  boolean conTieng(long us) { return muot && byteMoiKhung > 0 && cheDo != GIU && !giu && !bang.isEmpty() && bang.get(0).pts <= us + 30_000; }

  /** Vừa tua tới us. giuBang: tiếng ở đó đã giải mã sẵn, chỉ xoá loa. Trả về false nếu không tự giữ nhịp được. */
  boolean nhay(long us, boolean giuBang) {
    if (!muot || byteMoiKhung == 0 || cheDo == GIU || giu) return false;
    if (giuBang) super.flush(); else flush();
    if (cuoiUs != CHUA && cuoiUs < us) cuoiUs = CHUA;
    datLai(us, 0);
    return true;
  }

  @Override public void setPlaybackParameters(PlaybackParameters p) {
    boolean dangGiu = truocGiu, pcm = byteMoiKhung > 0;
    truocGiu = giu;
    if (!muot && cheDo == THUONG && (tieng || !giu)) {
      tocDo = p;
      super.setPlaybackParameters(p);
      return;
    }
    if (pcm && cheDo != GIU && (giu ? tieng : dangGiu || cheDo == KHOP)) {
      // Trượt để đổi tốc độ thì đợi tay dừng một nhịp rồi mới mở lại loa.
      chuyen(p, giu && dangGiu ? CHO_DOI_NANO : 0);
    } else if (giu) {
      long tai = cheDo == THUONG ? super.getCurrentPositionUs(false) : gio();
      if (tai == AudioSink.CURRENT_POSITION_NOT_SET) tai = CHUA;
      tai = lienMach(tai, p.speed);
      boolean moi = cheDo != GIU;
      if (moi) { super.flush(); xoaBang(); }
      tocDo = p;
      cheDo = GIU;
      datMoc(tai);
      if (moi) { napToiUs = tai; het = false; }
    } else if (cheDo == GIU) {
      long tai = lienMach(gio(), p.speed);
      tocDo = p;
      datMoc(tai);
      daNap = false;
      soLanKhop = 0;
      thaNano = lanCuoiNano = dongHo.nano();
      cheDo = het || tai == CHUA ? THUONG : KHOP;
      super.setPlaybackParameters(p);
    } else {
      if (cheDo == KHOP) datMoc(gio());
      tocDo = p;
      super.setPlaybackParameters(p);
    }
  }

  @Override public PlaybackParameters getPlaybackParameters() {
    return cheDo == THUONG ? super.getPlaybackParameters() : tocDo;
  }

  @Override public long getCurrentPositionUs(boolean sourceEnded) {
    if (cheDo == THUONG) return super.getCurrentPositionUs(sourceEnded);
    if (cheDo == KHOP) choTieng();
    long c = gio();
    if (c == CHUA) return AudioSink.CURRENT_POSITION_NOT_SET;
    if (cheDo == GIU || !daNap || !dangChay) return c;
    long loa = super.getCurrentPositionUs(sourceEnded), n = dongHo.nano();
    long troi = (n - lanCuoiNano) / 1000;
    lanCuoiNano = n;
    if (loa == AudioSink.CURRENT_POSITION_NOT_SET) return c;
    if (loa <= moTuUs + 1_000) return c; // loa chưa kêu, chưa có gì để so
    long lech = loa - c;
    if (!giu) treLoaUs = Math.max(0, Math.min(500_000, daChua - (long) ((lech + daNan) / tocDo.speed)));
    float k = Math.max(1, tocDo.speed); // ngưỡng tính theo thời gian thật, không theo thời gian phim
    if (Math.abs(lech) < 4_000 * k) {
      if (++soLanKhop > 20 && !giu) { cheDo = THUONG; return loa; }
    } else {
      soLanKhop = 0;
      // Loa bị hụt dữ liệu thật (mạng nghẽn): thôi tự giữ nhịp, theo loa như bình thường.
      // Quá hạn mà vẫn chưa khớp cũng vậy: tiếng và hình không bao giờ lệch lâu hơn thế.
      long qua = (n - thaNano) / 1000;
      if (!giu && (Math.abs(lech) > 400_000 * k && qua > AN_HAN_US || qua > HAN_KHOP_US)) { cheDo = THUONG; return loa; }
    }
    long toiDa = (long) (troi * (Math.abs(lech) > 40_000 * k ? 0.05 : 0.02) * tocDo.speed) + 1;
    long nan = Math.max(-toiDa, Math.min(toiDa, lech));
    mocUs += nan;
    daNan += nan;
    return c + nan;
  }

  @Override public boolean handleBuffer(ByteBuffer b, long ptsUs, int soGoi)
      throws InitializationException, WriteException {
    if (byteMoiKhung > 0 && cheDo != GIU) {
      if (b == daChep && (cheDo == KHOP || doc < bang.size())) { // đã nằm trong bang từ trước khi xoá loa
        b.position(b.limit());
        daChep = null;
        bom();
        return true;
      }
      if (b != daChep) {
        // Đang đợi tay dừng để mở loa: cứ nhận thêm vào bang, lát nữa có sẵn mà phát.
        boolean doi = cheDo == KHOP && !daNap && dongHo.nano() < moNano && (cuoiUs == CHUA || cuoiUs - gio() < 500_000 * tocDo.speed);
        if ((cheDo == KHOP || doc < bang.size()) && !doi && !bom()) return false;
        chep(b, ptsUs, soGoi);
      }
      if (cheDo == KHOP) {
        b.position(b.limit());
        daChep = null;
        bom();
        return true;
      }
      doc = bang.size();
      boolean xong = super.handleBuffer(b, ptsUs, soGoi);
      if (xong) daChep = null;
      return xong;
    }
    if (cheDo == THUONG) return super.handleBuffer(b, ptsUs, soGoi);
    long daiUs = byteMoiKhung > 0 && tanSo > 0
        ? b.remaining() / byteMoiKhung * 1_000_000L / tanSo : 20_000;
    if (cheDo == GIU) {
      if (mocUs == CHUA) datMoc(ptsUs);
      if (ptsUs > gio() + CUA_SO_US) return false;
      napToiUs = ptsUs + daiUs;
      b.position(b.limit());
      return true;
    }
    if (!daNap) {
      long can = gio() + (long) (treLoaUs * tocDo.speed);
      if (ptsUs + daiUs <= can) { b.position(b.limit()); return true; }
      if (ptsUs > can) return false;
      moLoa(ptsUs);
    }
    return super.handleBuffer(b, ptsUs, soGoi);
  }

  @Override public boolean hasPendingData() {
    if (cheDo == GIU) return mocUs != CHUA && napToiUs > gio() - 1_000_000;
    if (cheDo == KHOP && !dangChay) return true;
    if (cheDo == KHOP && (dongHo.nano() - thaNano) / 1000 < AN_HAN_US) return true;
    return doc < bang.size() || super.hasPendingData();
  }

  @Override public void playToEndOfStream() throws WriteException {
    hetNguon = true;
    if (cheDo == GIU) { het = true; return; }
    // Bộ phát gọi lại hàm này liên tục khi đã hết tiếng, nên phần còn trong bang được đưa ra dần ở đây.
    if (doc < bang.size()) {
      try { if (!bom()) return; } catch (InitializationException e) { bang.clear(); doc = 0; }
    }
    if (cheDo == KHOP && !daNap) cheDo = THUONG;
    super.playToEndOfStream();
  }

  @Override public boolean isEnded() {
    return cheDo == GIU ? het && (mocUs == CHUA || gio() >= napToiUs) : doc >= bang.size() && super.isEnded();
  }

  @Override public void play() {
    if (!dangChay) {
      mocNano = nhipNano = lanCuoiNano = dongHo.nano();
      if (cheDo == KHOP) {
        thaNano = mocNano;
        // Khung đang thấy là khung đầu tiên sau chỗ tua tới: chạy từ chính nó, kẻo nó đứng lâu hơn các khung sau.
        long k = nhat == null ? CHUA : nhat.dangHien();
        if (mocUs != CHUA && k > mocUs && k - mocUs < 100_000) { daChua -= (long) ((k - mocUs) / tocDo.speed); mocUs = k; }
      }
    }
    dangChay = true;
    super.play();
  }

  @Override public void pause() {
    long tai = gio();
    dangChay = false;
    datMoc(tai);
    super.pause();
  }

  @Override public void flush() {
    super.flush();
    xoaBang();
    hetNguon = false;
    mocUs = CHUA;
    het = false;
    if (cheDo == KHOP) cheDo = THUONG;
  }

  @Override public void reset() {
    super.reset();
    xoaBang();
    truocGiu = false;
    mocUs = CHUA;
    cheDo = THUONG;
  }
}
