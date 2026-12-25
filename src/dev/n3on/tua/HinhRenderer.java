package dev.n3on.tua;

import static androidx.media3.exoplayer.Renderer.STATE_STARTED;

import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.MimeTypes;
import androidx.media3.decoder.DecoderInputBuffer;
import androidx.media3.exoplayer.DecoderReuseEvaluation;
import androidx.media3.exoplayer.ExoPlaybackException;
import androidx.media3.exoplayer.FormatHolder;
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo;
import androidx.media3.exoplayer.video.MediaCodecVideoRenderer;

/** HW+: giải mã bằng chip, luôn chạy ở tốc độ cao nhất chip hỗ trợ để tua nhanh và tăng tốc không hụt. */
final class HinhRenderer extends MediaCodecVideoRenderer {
  private final boolean hetSuc;
  private final NhatHinh nhat;

  HinhRenderer(Builder b, boolean hetSuc, NhatHinh nhat) { super(b); this.hetSuc = hetSuc; this.nhat = nhat; }

  @Override protected void renderOutputBufferV21(androidx.media3.exoplayer.mediacodec.MediaCodecAdapter c, int i, long phimUs, long hienNano) {
    super.renderOutputBufferV21(c, i, phimUs, hienNano);
    nhat.hinh(phimUs + getOutputStreamOffsetUs(), hienNano, getOutputStreamOffsetUs());
  }

  @Override protected float getCodecOperatingRateV23(float speed, Format f, Format[] all) {
    float thuong = super.getCodecOperatingRateV23(speed, f, all);
    if (!hetSuc) return thuong;
    // Giữ một mức cố định: đổi tốc độ phát thì không phải chỉnh lại chip giữa chừng.
    MediaCodecInfo i = getCodecInfo();
    float toiDa = i == null || f.width <= 0 ? -1 : i.getMaxSupportedFrameRate(f.width, f.height);
    return Math.max(thuong, toiDa);
  }

  // ---------- Xoay hình khi xem ----------

  /** Góc xoay thêm mà bộ giải mã đang chạy đã nhận. Chỉ nhận được lúc mở, nên đổi góc là phải mở lại. */
  private int xoayDang;

  private Format xoay(Format f) { return xoayDang == 0 ? f : f.buildUpon().setRotationDegrees((f.rotationDegrees + xoayDang) % 360).build(); }

  // Cùng cơ chế với video quay dọc của điện thoại: chip xoay lúc đưa ra màn hình, không phải vẽ lại từng khung.
  @Override protected android.media.MediaFormat getMediaFormat(Format f, String mime, CodecMaxValues m, float hz, boolean k, int id) {
    xoayDang = nhat.xoay;
    return super.getMediaFormat(xoay(f), mime, m, hz, k, id);
  }

  @Override protected void onOutputFormatChanged(Format f, android.media.MediaFormat m) { super.onOutputFormatChanged(xoay(f), m); }

  @Override protected void onPositionReset(long us, boolean noi, boolean tuKhungKhoa) throws ExoPlaybackException {
    boolean doi = tuKhungKhoa && getCodec() != null && nhat.xoay != xoayDang;
    if (doi) releaseCodec();
    super.onPositionReset(us, noi, tuKhungKhoa);
    if (doi) maybeInitCodecOrBypass();
  }

  // Bộ giải mã mới mở phải bắt đầu từ khung khoá.
  @Override public boolean supportsResetPositionWithoutKeyFrameReset(long us) { return nhat.xoay == xoayDang && super.supportsResetPositionWithoutKeyFrameReset(us); }

  @Override protected DecoderReuseEvaluation canReuseCodec(MediaCodecInfo i, Format cu, Format moi, boolean k) {
    if (nhat.xoay != xoayDang) return new DecoderReuseEvaluation(i.name, cu, moi, DecoderReuseEvaluation.REUSE_RESULT_NO, DecoderReuseEvaluation.DISCARD_REASON_VIDEO_ROTATION_CHANGED);
    return super.canReuseCodec(i, cu, moi, k);
  }

  // ---------- Bỏ khung phụ trước khi giải mã ----------

  /** Tần số màn hình, đặt từ luồng giao diện. */
  static volatile float hz = 60;
  private int kieu, lop;
  private float khungGiay;
  private long treLuc = Long.MIN_VALUE / 2, treTruoc = Long.MIN_VALUE / 2;
  private int soTre;

  @Override protected DecoderReuseEvaluation onInputFormatChanged(FormatHolder h) throws ExoPlaybackException {
    DecoderReuseEvaluation r = super.onInputFormatChanged(h);
    Format f = h.format;
    if (f != null) {
      kieu = MimeTypes.VIDEO_H264.equals(f.sampleMimeType) ? KhungPhu.H264 : MimeTypes.VIDEO_H265.equals(f.sampleMimeType) ? KhungPhu.H265 : 0;
      lop = f.maxSubLayers;
      khungGiay = f.frameRate > 0 ? f.frameRate : 30;
    }
    return r;
  }

  @Override protected boolean shouldDiscardDecoderInputBuffer(DecoderInputBuffer b) {
    nhat.vao(b.timeUs);
    if (kieu != 0 && b.data != null && !b.notDependedOn() && !b.isKeyFrame() && !b.isEncrypted()) {
      java.nio.ByteBuffer d = b.data.duplicate();
      d.flip();
      // Media3 chỉ tự biết điều này với MP4. Đánh dấu thì lúc tua nó bỏ qua các khung phụ nằm trước chỗ cần hiện.
      if (KhungPhu.la(d, kieu, lop)) b.addFlag(C.BUFFER_FLAG_NOT_DEPENDED_ON);
    }
    if (super.shouldDiscardDecoderInputBuffer(b)) return true;
    // Đang giữ nhanh mà phim có nhiều khung hơn hẳn màn hình hiện được, hoặc chip vừa bị trễ: bỏ đều các khung phụ, thay vì để hình khựng.
    if (!b.notDependedOn() || b.isLastSample() || b.hasSupplementalData() || getState() != STATE_STARTED) return false;
    if (khungGiay * getPlaybackSpeed() < hz * 2 && System.nanoTime() - treLuc > 1_500_000_000L) return false;
    b.clear();
    nhat.boQua++;
    return true;
  }

  @Override protected void onQueueInputBuffer(DecoderInputBuffer b) throws ExoPlaybackException {
    if (b.data != null) nhat.nap(b.timeUs, b.data.remaining());
    super.onQueueInputBuffer(b);
  }

  @Override protected boolean processOutputBuffer(long viTri, long luc, androidx.media3.exoplayer.mediacodec.MediaCodecAdapter c, java.nio.ByteBuffer b,
      int i, int co, int so, long phimUs, boolean chiGiai, boolean cuoi, Format f) throws ExoPlaybackException {
    boolean xong = super.processOutputBuffer(viTri, luc, c, b, i, co, so, phimUs, chiGiai, cuoi, f);
    if (xong) nhat.qua(phimUs);
    return xong;
  }

  // Vừa thả tay về tốc độ chậm hơn: chip lại dư sức, đừng bỏ khung phụ nữa.
  @Override public void setPlaybackSpeed(float nay, float dich) throws ExoPlaybackException {
    if (nay < getPlaybackSpeed()) { treLuc = Long.MIN_VALUE / 2; soTre = 0; }
    super.setPlaybackSpeed(nay, dich);
  }

  @Override protected boolean shouldDropOutputBuffer(long early, long now, boolean last) {
    boolean r = super.shouldDropOutputBuffer(early, now, last);
    if (r) {
      // Một khung trễ lẻ thì kệ; trễ liền mấy khung mới là chip không kịp.
      long n = System.nanoTime();
      soTre = n - treTruoc < 200_000_000L ? soTre + 1 : 1;
      treTruoc = n;
      if (soTre >= 4) treLuc = n;
    }
    return r;
  }

  // Chip không kịp thì mọi khung đều trễ; mặc định khi đó chỉ hiện 10 hình mỗi giây. Hiện tới 30 hình thì vẫn nhìn ra chuyển động.
  @Override protected boolean shouldForceRenderOutputBuffer(long early, long tuLanTruocUs) {
    return early < -30_000 && tuLanTruocUs > 30_000;
  }

  // Trễ thì bỏ bớt khung, không nhảy cóc tới khung khoá kế tiếp (các khung khoá cách nhau tới 10 giây).
  @Override protected boolean shouldDropBuffersToKeyframe(long early, long now, boolean last) {
    return false;
  }
}
