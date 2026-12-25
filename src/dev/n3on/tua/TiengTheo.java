package dev.n3on.tua;

import androidx.media3.common.Format;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.exoplayer.ExoPlaybackException;
import androidx.media3.exoplayer.ForwardingRenderer;
import androidx.media3.exoplayer.MediaClock;
import androidx.media3.exoplayer.Renderer;
import androidx.media3.exoplayer.RendererConfiguration;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.SampleStream;

/**
 * Luồng tiếng khi kéo tua. Media3 chỉ giải mã tiếp từ khung đang hiện (thay vì quay về khung khoá) khi mọi luồng đều chịu,
 * mà luồng tiếng gốc thì không. Lớp này cho phép: lúc kéo thì ngừng đọc tiếng, rồi nhảy thẳng tới chỗ mới trong dữ liệu đã tải.
 * Chỗ mới nằm trong phần tiếng đã đọc rồi thì giữ nguyên bộ giải mã, để GiuSink phát lại từ đoạn nó còn giữ.
 */
final class TiengTheo extends ForwardingRenderer {
  private boolean keo;
  private long goc;

  private final GiuSink sink;

  TiengTheo(Renderer r, GiuSink sink) {
    super(r);
    this.sink = sink;
    MediaClock g = r.getMediaClock();
    dongHo = g == null ? null : new DongHo(g);
  }

  /** Bộ đọc tiếng không biết mình vừa bị tua (không xoá gì cả), nên vị trí mới do lớp này trả lời cho tới khi loa đuổi kịp. */
  private static final class DongHo implements MediaClock {
    private final MediaClock g;
    long toi = Long.MIN_VALUE;
    DongHo(MediaClock g) { this.g = g; }
    @Override public long getPositionUs() {
      long v = g.getPositionUs();
      if (v >= toi) { toi = Long.MIN_VALUE; return v; }
      return toi;
    }
    @Override public void setPlaybackParameters(PlaybackParameters p) { g.setPlaybackParameters(p); }
    @Override public PlaybackParameters getPlaybackParameters() { return g.getPlaybackParameters(); }
    @Override public boolean hasSkippedSilenceSinceLastCall() { return g.hasSkippedSilenceSinceLastCall(); }
  }
  private final DongHo dongHo;

  @Override public MediaClock getMediaClock() { return dongHo; }

  @Override public void handleMessage(int loai, Object x) throws ExoPlaybackException {
    if (loai == Renderer.MSG_SET_SCRUBBING_MODE) keo = x != null;
    super.handleMessage(loai, x);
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

  @Override public void render(long p, long luc) throws ExoPlaybackException {
    if (keo) return;
    super.render(p, luc);
    // Giữ x4 thì hình chiếm gần hết mỗi vòng, một lượt giải mã tiếng không đủ: làm thêm vài lượt, tối đa 8 ms.
    long han = System.nanoTime() + 8_000_000;
    while (sink != null && sink.canThem() && System.nanoTime() < han) {
      java.util.concurrent.locks.LockSupport.parkNanos(300_000);
      super.render(p, luc);
    }
  }
  @Override public boolean isReady() { return keo || super.isReady(); }

  /** Tiếng đã đọc quá chỗ mới mà không còn giữ thì phải đọc lại từ đầu, không thì mất một đoạn. */
  @Override public boolean supportsResetPositionWithoutKeyFrameReset(long p) {
    return !hasReadStreamToEnd() && (p >= getReadingPositionUs() || sink != null && dongHo != null && sink.conTieng(p));
  }

  @Override public void resetPosition(long p, boolean veKhungKhoa) throws ExoPlaybackException {
    if (!veKhungKhoa && p < getReadingPositionUs() && dongHo != null && sink != null && sink.nhay(p, true)) { dongHo.toi = p; return; }
    if (!veKhungKhoa) boQua(this, p - goc);
    if (dongHo != null) dongHo.toi = Long.MIN_VALUE;
    super.resetPosition(p, true); // mỗi gói tiếng tự giải mã được, nên luôn coi là bắt đầu mới
    if (sink != null) sink.nhay(p, false);
  }

  static void boQua(Renderer r, long us) { SampleStream s = r.getStream(); if (s != null) s.skipData(us); }
}
