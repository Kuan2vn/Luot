package dev.n3on.tua;

import androidx.media3.common.Format;
import androidx.media3.common.text.Cue;
import androidx.media3.exoplayer.ExoPlaybackException;
import androidx.media3.exoplayer.ForwardingRenderer;
import androidx.media3.exoplayer.Renderer;
import androidx.media3.exoplayer.RendererConfiguration;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.SampleStream;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Đồng hồ phụ đề: cho hiện sớm hoặc muộn hơn hình (số dương là muộn hơn), và lấy lời thoại từ KhoLoi khi đã có. */
final class LechPhuDe extends ForwardingRenderer {
  /** Phần màn hình phát chỉnh được. Mỗi màn hình có riêng, vì hai phim có thể cùng mở chồng lên nhau. */
  static final class Chinh {
    volatile long lechUs;
    volatile long lechPhuUs;
    volatile KhoLoi<List<Cue>> kho;
    volatile KhoLoi<List<Cue>> khoPhu;
    /** Nhận các câu cần hiện, gọi từ luồng phát. */
    volatile Consumer<List<Cue>> ra;
    volatile Consumer<List<Cue>> raPhu;
    /** Nhận giờ của phim (us), đã tính cả độ lệch. */
    volatile java.util.function.LongConsumer nhip;
  }

  private final Chinh ch;

  private long goc, dauCu, dauPhuCu;
  private KhoLoi<List<Cue>> khoCu, khoPhuCu;

  private boolean keo;

  LechPhuDe(Renderer r, Chinh ch) { super(r); this.ch = ch; }

  // Khi kéo tua: xem TiengTheo. Đã có trọn phụ đề trong KhoLoi thì chữ vẫn chạy theo hình.
  @Override public void handleMessage(int loai, Object x) throws ExoPlaybackException {
    if (loai == Renderer.MSG_SET_SCRUBBING_MODE) keo = x != null;
    super.handleMessage(loai, x);
  }
  @Override public boolean isReady() { return keo || super.isReady(); }
  @Override public boolean supportsResetPositionWithoutKeyFrameReset(long p) { return ch.kho != null || !hasReadStreamToEnd() && p >= getReadingPositionUs(); }
  @Override public void resetPosition(long p, boolean veKhungKhoa) throws ExoPlaybackException {
    if (!veKhungKhoa) TiengTheo.boQua(this, p - goc);
    super.resetPosition(p, true);
  }

  @Override public void enable(RendererConfiguration c, Format[] f, SampleStream s, long p, boolean j, boolean m, long st, long offsetUs,
      MediaSource.MediaPeriodId id) throws ExoPlaybackException {
    goc = offsetUs;
    super.enable(c, f, s, p, j, m, st, offsetUs, id);
  }

  @Override public void replaceStream(Format[] f, SampleStream s, long st, long offsetUs, MediaSource.MediaPeriodId id) throws ExoPlaybackException {
    goc = offsetUs;
    super.replaceStream(f, s, st, offsetUs, id);
  }

  @Override public void render(long positionUs, long elapsedRealtimeUs) throws ExoPlaybackException {
    if (!keo) super.render(positionUs - ch.lechUs, elapsedRealtimeUs);
    java.util.function.LongConsumer n = ch.nhip;
    if (n != null) n.accept(positionUs - goc - ch.lechUs);

    KhoLoi<List<Cue>> k = ch.kho;
    Consumer<List<Cue>> r = ch.ra;
    if (k != null && r != null) {
      long t = positionUs - goc - ch.lechUs, dau = k.dau(t);
      if (k != khoCu || dau != dauCu) {
        khoCu = k;
        dauCu = dau;
        List<Cue> c = new ArrayList<>();
        for (List<Cue> x : k.luc(t)) c.addAll(x);
        r.accept(c);
      }
    } else khoCu = null;

    KhoLoi<List<Cue>> kp = ch.khoPhu;
    Consumer<List<Cue>> rp = ch.raPhu;
    if (kp == null || rp == null) { khoPhuCu = null; return; }
    long tp = positionUs - goc - ch.lechPhuUs, dp = kp.dau(tp);
    if (kp == khoPhuCu && dp == dauPhuCu) return;
    khoPhuCu = kp;
    dauPhuCu = dp;
    List<Cue> cp = new ArrayList<>();
    for (List<Cue> x : kp.luc(tp)) cp.addAll(x);
    rp.accept(cp);
  }
}
