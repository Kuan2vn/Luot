package dev.n3on.tua;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.net.http.HttpEngine;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcelable;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.common.Tracks;
import androidx.media3.common.VideoSize;
import androidx.media3.common.text.Cue;
import androidx.media3.common.text.CueGroup;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.HttpEngineDataSource;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.PlayerMessage;
import androidx.media3.exoplayer.Renderer;
import androidx.media3.exoplayer.ScrubbingModeParameters;
import androidx.media3.exoplayer.SeekParameters;
import androidx.media3.exoplayer.analytics.AnalyticsListener;
import androidx.media3.exoplayer.audio.AudioSink;
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo;
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.exoplayer.text.TextOutput;
import androidx.media3.exoplayer.video.MediaCodecVideoRenderer;
import androidx.media3.exoplayer.video.VideoRendererEventListener;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;

public final class PhatActivity extends Activity implements CuChi.Nghe, Player.Listener {
  private static final String LOG = "Tua";

  /** Màn hình đang phát, cho thông báo điều khiển và trang chính. */
  static PhatActivity hienTai;
  /** Danh sách mở từ trang chính của Tua, quá dài để gửi kèm lệnh mở. */
  static List<Muc> dsCho;

  final LechPhuDe.Chinh pd = new LechPhuDe.Chinh();
  Dat dat;
  BoCuc bc;
  ExoPlayer may;
  private Bang caiDat;
  GiuSink sink;
  private ExecutorService luong;
  private HttpEngine mang;
  private final Handler tay = new Handler(Looper.getMainLooper());
  private float d;

  FrameLayout goc, bang;
  /** Ba lớp trên hình: cụm điều khiển, nút tua nổi, thẻ báo cùng thanh trượt. Vị trí đều do bt tính. */
  private Khung dieuKhien, lopNut, lopThe;
  private final BoTri bt = new BoTri();
  private android.graphics.Insets cat = android.graphics.Insets.NONE;
  private NutTua nLui, nToi;
  private SuaBoCuc sua;
  private SuaPhuDe suaPd;
  private List<android.graphics.Rect> catVung = List.of();
  PhuDeView phuDe;
  AssView ass;
  private SurfaceView hinh;
  private CuChi cuChi;
  private ThanhTua thanh;
  private ThanhDoc tSang, tAm;
  private boolean docMoi;
  private TinView tin;
  private TextView chuTen, chuTai, chuTo, chuNho, chuTocDo, loi;
  private LinearLayout the;
  private ImageView nutPhat, nutMoKhoa, nTruoc, nKe, nutHinh;
  private LinearLayout hangNhanh;
  private final Map<String, View> nhanh = new HashMap<>();
  private TextView chuDem;
  private View quay, khungLui, khungToi;

  private float tile = 16 / 9f, phong = 1, khungGiay = 30, giuMuc;
  float tocDo = 1;
  int rotKhung;
  String tenGiaiMa = "", tenGiaiMaTieng = "";
  long abA = -1, abB = -1;
  private PlayerMessage abTin;
  private long hetGio;
  // Danh sách phát
  List<Muc> ds = new ArrayList<>();
  final HangDoi hd = new HangDoi(new Random());
  Jelly jelly;
  /** Video mà app khác (Jellyfin) nhờ phát: kết quả trả về luôn là của video này. */
  private Muc nho;
  private long nhoMs, nhoDai, baoLuc;
  private boolean nhanHang, xoayTay;
  // Phát ở nền, tắt tiếng, về chỗ cũ
  MediaSession phien;
  private boolean coNen, tatTieng;
  private long veMs = -1;
  /** 0 vừa khung, 1 lấp đầy, 2 kéo giãn, 3 cỡ gốc, còn lại là tỷ lệ cố định. */
  int kieuHinh;
  static final String[] TEN_HINH = {"Vừa khung", "Lấp đầy", "Kéo giãn", "Cỡ gốc", "16:9", "4:3", "21:9", "1:1"};
  private static final float[] TY_LE = {0, 0, 0, 0, 16 / 9f, 4 / 3f, 21 / 9f, 1};
  private int hinhW, hinhH;
  private boolean dangTua, dangGiu, hien, khoa, xong, daHuong;
  private long tuaTu, tuaToi, giayDoc;
  private float docDau;
  private int amMax;
  private AudioManager am;
  /** Tai nghe không dây trễ hơn loa máy nhiều, nên nhớ độ trễ riêng cho từng loại. */
  private boolean loaKhongDay;
  private final android.media.AudioDeviceCallback doiLoa = new android.media.AudioDeviceCallback() {
    @Override public void onAudioDevicesAdded(android.media.AudioDeviceInfo[] d) { xem(); }
    @Override public void onAudioDevicesRemoved(android.media.AudioDeviceInfo[] d) { xem(); }
    private void xem() {
      boolean k = khongDay();
      if (k == loaKhongDay || sink == null) return;
      dat.nhoTreLoa(loaKhongDay, sink.treLoaMs());
      loaKhongDay = k;
      sink.datTre(dat.treLoa(k));
    }
  };

  private boolean khongDay() {
    for (android.media.AudioDeviceInfo i : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
      int t = i.getType();
      if (t == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || t == android.media.AudioDeviceInfo.TYPE_BLE_HEADSET || t == android.media.AudioDeviceInfo.TYPE_BLE_SPEAKER) return true;
    }
    return false;
  }

  // ---------- Vòng đời ----------

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    dat = new Dat(this);
    Ve.datMau(this, dat);
    Khoi.doc(dat);
    bc = BoCuc.doc(dat.p.getString("bocuc", null));
    pd.lechUs = 0;
    pd.lechPhuUs = 0;
    d = getResources().getDisplayMetrics().density;
    am = getSystemService(AudioManager.class);
    amMax = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
    loaKhongDay = khongDay();
    setVolumeControlStream(AudioManager.STREAM_MUSIC);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    tanSo = new TanSo(this);
    if (getIntent().getBooleanExtra("secure_uri", false)) setRecentsScreenshotEnabled2();
    jelly = new Jelly(this);
    kieuHinh = dat.so("tyLe", 0);
    hd.tron = dat.bat("tron", false);
    taoPhien();
    dungGiaoDien();
    anThanhHeThong();
    nguon(getIntent());
    taoMay();
    am.registerAudioDeviceCallback(doiLoa, tay);
    hienTai = this;
    mo(getIntent());
  }

  // ---------- Tần số quét ----------

  TanSo tanSo;
  private boolean chamGan;
  private final Runnable hetCham = () -> { chamGan = false; xinTanSo(); };

  /** Chạm là lên tần số cao ngay; nhấc tay thì giữ thêm một lúc cho danh sách trượt xong, các nút mờ hẳn. */
  @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) {
    int k = e.getActionMasked();
    if (k == android.view.MotionEvent.ACTION_DOWN) {
      tay.removeCallbacks(hetCham);
      if (!chamGan) { chamGan = true; xinTanSo(); }
    }
    boolean r = super.dispatchTouchEvent(e);
    if (k == android.view.MotionEvent.ACTION_UP || k == android.view.MotionEvent.ACTION_CANCEL) {
      tay.removeCallbacks(hetCham);
      tay.postDelayed(hetCham, hien || bang.getVisibility() == View.VISIBLE ? 3500 : 1200);
    }
    return r;
  }

  void xinTanSo() {
    if (tanSo == null || may == null) return;
    Format f = may.getVideoFormat();
    boolean chay = may.isPlaying() && f != null, theo = dat.tanSo() == TanSo.THEO_VIDEO;
    float[] k = chay && !chamGan && !moiSang ? nhat.doKhung() : null;
    if (k != null) {
      // Nhịp thay đổi thì theo chỗ dày khung nhất đã gặp, đoạn thưa khung không kéo màn hình xuống rồi lại lên.
      doiNhip |= k[1] == 0 || caoVideo > 0 && Math.abs(k[2] - caoVideo) > caoVideo * .03f;
      if (k[2] > caoVideo * 1.0005f) caoVideo = k[2];
    }
    float fps = caoVideo > 0 ? caoVideo : f != null && f.frameRate > 0 ? f.frameRate : 0;
    // Nhịp đều thì bộ phát tự báo cho màn hình. Nhịp thay đổi thì nó chỉ biết mức trung bình ghi trong tệp, nên tự báo mức cao nhất.
    boolean tu = theo && doiNhip && fps > 0;
    int cach = theo && !tu ? C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS : C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF;
    float bao = tu ? fps * tocDo : theo ? -1 : 0; // -1: để bộ phát báo, 0: thôi báo
    android.view.Surface m = hinh.getHolder().getSurface();
    if (may.getVideoChangeFrameRateStrategy() != cach) { may.setVideoChangeFrameRateStrategy(cach); daBao = -1; } // lượt sau mới báo, để không bị lệnh cũ của bộ phát ghi đè
    else if (bao >= 0 && m != null && m.isValid() && (m != noiBao || daBao != bao)) {
      noiBao = m;
      daBao = bao;
      m.setFrameRate(bao, bao > 0 ? android.view.Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE : android.view.Surface.FRAME_RATE_COMPATIBILITY_DEFAULT);
    }
    tanSo.dat(dat.tanSo(), chamGan, chay, fps * tocDo);
  }

  /** Số khung mỗi giây cao nhất đã đo được của video đang xem, và video này có đổi nhịp không. */
  private float caoVideo, daBao = -1;
  private boolean doiNhip, moiSang;
  private android.view.Surface noiBao;

  float caoVideo() { return doiNhip ? caoVideo : 0; }

  void datTanSo() {
    xinTanSo();
  }

  /** Jellyfin đánh dấu nội dung riêng tư: không để hình phim hiện trong danh sách ứng dụng gần đây. */
  private void setRecentsScreenshotEnabled2() {
    if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false);
  }

  @Override protected void onNewIntent(Intent i) {
    super.onNewIntent(i);
    if (i.getData() == null) return; // chỉ là quay lại từ thông báo
    roiVideo(false);
    setIntent(i);
    if (nguon(i)) { tamSW = tamTieng = false; may.release(); taoMay(); datTocDo(tocDo); } else boTamSW();
    mo(i);
  }

  @Override protected void onStart() {
    super.onStart();
    tatHinh(false);
    // Có thể vừa chỉnh ở trang cài đặt riêng.
    String moi = dat.p.getString("bocuc", null);
    if (moi != null && dat.bat("nhoBoCuc", true) && !moi.equals(bc.viet())) { bc = BoCuc.doc(moi); datBoCuc(); }
    int mauCu = Ve.NHAN, khoiCu = khoiDang;
    Ve.datMau(this, dat);
    Khoi.doc(dat);
    dangMo = true;
    batCamTay();
    datTanSo();
    if (Ve.NHAN != mauCu || Khoi.kieu != khoiCu) doiMau();
    thanh.doc();
    dungNhanh();
    datTin();
    may.setRepeatMode(dat.lap() == 1 ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF);
  }

  @Override protected void onResume() {
    super.onResume();
    if (choMoiTep) { choMoiTep = false; if (coQuyenVideo()) timCungThuMuc(); }
    if (coNen) { coNen = false; stopService(new Intent(this, NenService.class)); }
  }

  @Override protected void onPause() {
    super.onPause();
    // Phải xin chạy nền ngay lúc này, khi Android còn coi app đang mở.
    if (dat.nen() && may.getPlayWhenReady() && !isFinishing() && !isInPictureInPictureMode()) {
      coNen = true;
      goiNen();
    }
  }

  private void goiNen() {
    try { startService(new Intent(this, NenService.class)); }
    catch (IllegalStateException e) { matNen(); }
  }

  /** Android không cho chạy nền: dừng hẳn thay vì để tiếng tắt đột ngột. */
  void matNen() { Log.w(LOG, "khong chay nen duoc"); coNen = false; may.pause(); }

  void tatNen() { coNen = false; may.pause(); }

  @Override protected void onStop() {
    super.onStop();
    dangMo = false;
    kinh();
    if (dangGiu) giuXong();
    if (dangTua) keoXong();
    if (coNen) tatHinh(true); else may.pause();
    luuViTri();
    if (sink != null) dat.nhoTreLoa(loaKhongDay, sink.treLoaMs());
    if (tungThuNho && !isInPictureInPictureMode()) finish(); // người dùng đã đóng cửa sổ nhỏ
  }

  /** Ở nền thì chỉ giải mã tiếng, đỡ tốn pin. */
  private void tatHinh(boolean tat) {
    if (may.getTrackSelectionParameters().disabledTrackTypes.contains(C.TRACK_TYPE_VIDEO) == tat) return;
    may.setTrackSelectionParameters(may.getTrackSelectionParameters().buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, tat).build());
  }

  private boolean tungThuNho;

  void thuNho() {
    float t = Math.max(.42f, Math.min(2.38f, tile));
    try {
      enterPictureInPictureMode(new android.app.PictureInPictureParams.Builder()
          .setAspectRatio(new android.util.Rational(Math.round(t * 1000), 1000)).build());
    } catch (IllegalStateException | IllegalArgumentException e) { Log.w(LOG, "khong thu nho duoc", e); }
  }

  @Override public void onPictureInPictureModeChanged(boolean trong, Configuration c) {
    super.onPictureInPictureModeChanged(trong, c);
    if (trong) { tungThuNho = true; dongBang(); hienDieuKhien(false); }
    else goc.postDelayed(() -> tungThuNho = false, 500);
    lopNut.setVisibility(trong || khoa ? View.GONE : View.VISIBLE);
    phuDe.setVisibility(trong ? View.GONE : View.VISIBLE);
    ass.setVisibility(phuDe.getVisibility());
  }

  Muc dang() { return ds.isEmpty() ? null : ds.get(hd.dang); }

  /** Nhớ chỗ đang xem. Video của Jellyfin mở từ app Jellyfin thì app đó tự lưu khi Tua trả kết quả. */
  private void luuViTri() {
    Muc m = dang();
    if (m == null || may.getPlaybackState() == Player.STATE_IDLE) return;
    long v = may.getCurrentPosition(), dai = may.getDuration();
    if (dai == C.TIME_UNSET) return;
    boolean het = may.getPlaybackState() == Player.STATE_ENDED;
    if (m == nho) { nhoMs = het ? dai - 1 : v; nhoDai = dai; }
    boolean bo = het || v < 5000 || v > dai - 10_000;
    m.viTriMs = bo ? 0 : v;
    m.daiMs = dai;
    if (m.id != null) { if (m != nho) jelly.bao("/Progress", m, het ? dai : v, true); return; }
    if (m == nho) return;
    String k = "vt" + m.khoa();
    if (bo) dat.p.edit().remove(k).apply(); else dat.p.edit().putLong(k, v).apply();
  }

  /** Rời video đang xem để sang video khác hoặc đóng. */
  private void roiVideo(boolean dong) {
    Muc m = dang();
    if (m == null) return;
    luuViTri();
    boolean het = may.getPlaybackState() == Player.STATE_ENDED;
    long dai = may.getDuration();
    if (m != nho && dai != C.TIME_UNSET) jelly.bao("/Stopped", m, het ? dai : may.getCurrentPosition(), true);
  }

  @Override protected void onDestroy() {
    tay.removeCallbacksAndMessages(null);
    if (hienTai == this) { hienTai = null; stopService(new Intent(this, NenService.class)); }
    am.unregisterAudioDeviceCallback(doiLoa);
    phien.release();
    boLoi();
    boPhuDePhu();
    if (chupPhim != null) chupPhim.dong();
    pd.ra = null;
    pd.raPhu = null;
    pd.nhip = null;
    may.release();
    ass.dong();
    if (luong != null) luong.shutdown();
    super.onDestroy();
  }

  @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) anThanhHeThong(); }

  @Override public void onConfigurationChanged(Configuration c) {
    super.onConfigurationChanged(c);
    d = getResources().getDisplayMetrics().density;
    doiMau();
    if (goc != null) { goc.requestLayout(); xoayTheoTay(); mauXoay(); }
  }

  private void anThanhHeThong() {
    getWindow().setDecorFitsSystemWindows(false);
    WindowInsetsController w = getWindow().getInsetsController();
    if (w == null) return;
    w.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    w.hide(WindowInsets.Type.systemBars());
  }

  // ---------- Máy phát ----------

  private static KhoMucLuc kho;
  private DataSource.Factory http;
  /** Video ở ngoài mạng nhà: chờ tải dư hơn một chút để không bị khựng nhiều lần. */
  private boolean xa;
  private String[] dauTrang;

  private static boolean mangNha(String h) {
    if (h == null || !h.contains(".") || h.endsWith(".local") || h.startsWith("10.") || h.startsWith("192.168.") || h.startsWith("127.")) return true;
    String[] p = h.split("\\.");
    if (p.length != 4 || !p[1].matches("\\d{1,3}")) return false;
    int b = Integer.parseInt(p[1]);
    return p[0].equals("172") && b >= 16 && b < 32 || p[0].equals("100") && b >= 64 && b < 128;
  }

  /** Xem video đến từ đâu. Trả về true nếu phải dựng lại máy phát cho hợp. */
  private boolean nguon(Intent i) {
    Uri u = i.getData();
    boolean x = u != null && String.valueOf(u.getScheme()).startsWith("http") && !mangNha(u.getHost());
    String[] t = i.getStringArrayExtra("headers"); // trình duyệt gửi kèm theo cách của MX Player: tên, giá trị, tên, giá trị
    boolean doi = x != xa || !java.util.Arrays.equals(t, dauTrang);
    xa = x;
    dauTrang = t;
    return doi;
  }

  private void taoMay() {
    DefaultRenderersFactory rf = new DefaultRenderersFactory(this) {
      @Override protected AudioSink buildAudioSink(Context c, boolean f, boolean p) {
        sink = GiuSink.tao(c, f, p);
        sink.nhat = nhat;
        sink.muot = dat.muot();
        sink.datTre(dat.treLoa(loaKhongDay));
        return sink;
      }
      @Override protected void buildVideoRenderers(Context c, int mode, MediaCodecSelector s, boolean fb,
          Handler h, VideoRendererEventListener l, long join, ArrayList<Renderer> out) {
        int gm = tamSW ? Dat.SW : dat.giaiMa();
        MediaCodecSelector chon = gm != Dat.SW ? s : (mime, bm, th) -> {
          List<MediaCodecInfo> tat = s.getDecoderInfos(mime, bm, th), mem = new ArrayList<>();
          for (MediaCodecInfo i : tat) if (i.softwareOnly) mem.add(i);
          return mem.isEmpty() ? tat : mem;
        };
        out.add(new HinhRenderer(new MediaCodecVideoRenderer.Builder(c)
            .setCodecAdapterFactory(getCodecAdapterFactory()).setMediaCodecSelector(chon)
            .setAllowedJoiningTimeMs(join).setEnableDecoderFallback(fb)
            .setEventHandler(h).setEventListener(l).setMaxDroppedFramesToNotify(10), gm == Dat.HW_CONG, nhat));
      }
      @Override protected void buildAudioRenderers(Context c, int mode, MediaCodecSelector s, boolean fb, AudioSink as,
          Handler h, androidx.media3.exoplayer.audio.AudioRendererEventListener l, ArrayList<Renderer> out) {
        int dau = out.size();
        super.buildAudioRenderers(c, mode, s, fb, as, h, l, out);
        // Dolby, DTS, TrueHD: chip không có bộ giải mã thì FFmpeg đi kèm app nhận thay.
        if (androidx.media3.decoder.ffmpeg.FfmpegLibrary.isAvailable()) out.add(tamTieng ? dau : out.size(), new androidx.media3.decoder.ffmpeg.FfmpegAudioRenderer(h, l, as));
        else Log.w(LOG, "khong nap duoc FFmpeg");
        for (int k = dau; k < out.size(); k++) out.set(k, new TiengTheo(out.get(k), as instanceof GiuSink ? (GiuSink) as : null));
      }
      @Override protected void buildTextRenderers(Context c, TextOutput o, Looper lp, int mode, ArrayList<Renderer> out) {
        ArrayList<Renderer> t = new ArrayList<>();
        super.buildTextRenderers(c, o, lp, mode, t);
        for (Renderer x : t) out.add(new LechPhuDe(x, pd));
      }
    };
    rf.setEnableDecoderFallback(true);

    Map<String, String> tieuDe = new HashMap<>();
    for (int k = 0; dauTrang != null && k + 1 < dauTrang.length; k += 2) tieuDe.put(dauTrang[k], dauTrang[k + 1]);
    if (Build.VERSION.SDK_INT >= 34) {
      // Huỷ yêu cầu cũ ngay khi tua, không phải đọc nốt dữ liệu thừa như kết nối mặc định.
      if (luong == null) {
        luong = Executors.newSingleThreadExecutor();
        mang = new HttpEngine.Builder(this).build();
      }
      http = new HttpEngineDataSource.Factory(mang, luong).setConnectionTimeoutMs(8000).setReadTimeoutMs(15000).setDefaultRequestProperties(tieuDe);
    } else http = new DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true).setDefaultRequestProperties(tieuDe);
    // Bản trước có thể đã lẫn phụ đề vào kho này, bỏ đi và dùng kho mới.
    java.io.File khoCu = new java.io.File(getCacheDir(), "mucluc");
    if (khoCu.isDirectory()) { for (java.io.File f : khoCu.listFiles()) f.delete(); khoCu.delete(); }
    if (kho == null) kho = new KhoMucLuc(new java.io.File(getCacheDir(), "mucluc2"), 500L << 20);
    DataSource.Factory mangHoac = http;

    int tran = (int) Math.min(220L << 20, Runtime.getRuntime().maxMemory() / 2);
    DefaultLoadControl lc = new DefaultLoadControl.Builder()
        .setBufferDurationsMs(60_000, 120_000, xa ? 1000 : 250, xa ? 2500 : 500)
        .setTargetBufferBytes(tran).setPrioritizeTimeOverSizeThresholds(false)
        .setBackBuffer(60_000, true).build();

    may = new ExoPlayer.Builder(this, rf)
        .setMediaSourceFactory(new DefaultMediaSourceFactory(new DefaultDataSource.Factory(this, () -> new DocMucLuc(mangHoac.createDataSource(), kho)), mocKhoa))
        .setLoadControl(lc).setSeekParameters(SeekParameters.EXACT)
        .setWakeMode(C.WAKE_MODE_NETWORK).setHandleAudioBecomingNoisy(true)
        .setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
        .build();
    // Giữ luồng tiếng khi kéo: thả tay là chạy tiếp, không phải nạp lại tiếng.
    may.setScrubbingModeParameters(new ScrubbingModeParameters.Builder().setDisabledTrackTypes(Set.of()).build());
    datTanSo();
    may.setVideoSurfaceView(hinh);
    may.addListener(this);
    may.setVolume(tatTieng ? 0 : 1);
    may.addAnalyticsListener(new AnalyticsListener() {
      @Override public void onDroppedVideoFrames(EventTime t, int n, long ms) {
        rotKhung += n;
        Log.i(LOG, "rot " + n + " khung / " + ms + " ms, toc do " + may.getPlaybackParameters().speed);
      }
      @Override public void onRenderedFirstFrame(EventTime t, Object o, long ms) {
        if (tuaLuc > 0) Log.i(LOG, "tua xong sau " + (SystemClock.elapsedRealtime() - tuaLuc) + " ms, khung " + nhat.trongPhimUs());
        tuaLuc = 0;
        if (moiSang) { moiSang = false; nhat.videoMoi(); }
        if (dangTua) hinhToi();
      }
      @Override public void onAudioDecoderInitialized(EventTime t, String ten, long a, long b) {
        tenGiaiMaTieng = ten;
        Log.i(LOG, "giai ma tieng: " + ten);
      }
      @Override public void onVideoDecoderInitialized(EventTime t, String ten, long a, long b) {
        tenGiaiMa = ten;
        Log.i(LOG, "giai ma: " + ten + ", mo sau " + (SystemClock.elapsedRealtime() - moLuc) + " ms");
      }
    });
  }

  private long tuaLuc, moLuc;
  final Nhip demKeo = new Nhip();
  final NhatHinh nhat = new NhatHinh();
  /** Đo lần giữ và lần thả tay gần nhất, xem NhatHinh.tinh; null nếu chưa có. */
  int[] soGiu, soTha;
  int soThaGiu = -1;
  private final Runnable doThaGiu = () -> { capNhatPhien(); soThaGiu = nhat.dungNhat(); Log.i(LOG, "tha giu: dung " + soThaGiu + " ms"); };
  private final Runnable doTha = () -> { if (!may.getPlayWhenReady()) return; soTha = nhat.tinh(tocDo); Log.i(LOG, "tha tay: " + java.util.Arrays.toString(soTha)); };
  /** Chip không giải được video này: tạm dùng phần mềm, sang video khác thì thôi. */
  private boolean tamSW;
  /** Bộ giải mã tiếng của máy từ chối video này: tạm để FFmpeg nhận trước. */
  private boolean tamTieng;

  private void boTamSW() {
    if (!tamSW && !tamTieng) return;
    tamSW = tamTieng = false;
    may.release();
    taoMay();
    datTocDo(tocDo);
  }

  /** Đổi bộ giải mã: dựng lại máy phát rồi chạy tiếp đúng chỗ đang xem. */
  void doiGiaiMa(int g) {
    if (g == dat.giaiMa()) return;
    dat.datSo("giaima", g);
    tamSW = tamTieng = false;
    dungLai();
  }

  private void dungLai() {
    long v = may.getCurrentPosition();
    boolean chay = may.getPlayWhenReady();
    may.release();
    taoMay();
    phat(v);
    may.setPlayWhenReady(chay);
    may.setPlaybackParameters(new PlaybackParameters(tocDo));
  }

  /** Đọc lệnh mở: một video, hoặc cả danh sách. */
  private void mo(Intent i) {
    Uri u = i.getData();
    if (u == null) { finish(); return; }
    List<Muc> l = new ArrayList<>();
    int cho = 0;
    Parcelable[] vl = i.getParcelableArrayExtra("video_list");
    if (i.getBooleanExtra("dsCho", false) && dsCho != null) {
      l = dsCho;
      for (int k = 0; k < l.size(); k++) if (l.get(k).uri.equals(u)) cho = k;
    } else if (vl != null) { // cách gửi danh sách của MX Player
      String[] ten = i.getStringArrayExtra("video_list.name");
      for (int k = 0; k < vl.length; k++) if (vl[k] instanceof Uri) {
        if (vl[k].equals(u)) cho = l.size();
        l.add(new Muc((Uri) vl[k], ten != null && k < ten.length ? ten[k] : ((Uri) vl[k]).getLastPathSegment()));
      }
    }
    dsCho = null;
    if (l.isEmpty() || !l.get(cho).uri.equals(u)) { l = new ArrayList<>(); cho = 0; l.add(new Muc(u, null)); }
    Muc m = l.get(cho);
    if (i.getStringExtra("title") != null) m.ten = i.getStringExtra("title");
    biMuc = false;
    if (m.id == null && m.tenTep == null) CungThuMuc.docTep(this, m);
    if (m.ten == null) m.ten = String.valueOf(u.getLastPathSegment());
    docPhuDe(i, m);
    ds = l;
    danhSo();
    hd.dat(l.size(), cho);
    nho = i.hasExtra("position") || i.getBooleanExtra("return_result", false) ? m : null;
    nhoMs = Math.max(0, i.getIntExtra("position", 0));
    nhoDai = 0;
    nhanHang = xong = false;
    phat(i.hasExtra("position") ? nhoMs : -1);
    if (m.id != null) jelly.hangDoi(u, m.id, System.currentTimeMillis(), this::nhanDs);
    else if (l.size() == 1 && CungThuMuc.trongMay(u) && dat.bat("cungThuMuc", true)) {
      if (coQuyenVideo()) timCungThuMuc();
      else if (!dat.bat("daXinQuyen", false)) xinQuyenVideo();
    }
  }

  // ---------- Video trong máy: thêm cả thư mục ----------

  boolean coQuyenVideo() {
    return CungThuMuc.moiTep() || checkSelfPermission(CungThuMuc.QUYEN) == android.content.pm.PackageManager.PERMISSION_GRANTED;
  }

  /** Hỏi một lần khi mở video. Sau đó chỉ hỏi khi người dùng tự bấm trong trang Danh sách phát. */
  void xinQuyenVideo() {
    boolean chan = dat.bat("daXinQuyen", false) && !shouldShowRequestPermissionRationale(CungThuMuc.QUYEN);
    dat.datBat("daXinQuyen", true);
    if (chan) startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
    else requestPermissions(new String[] {CungThuMuc.QUYEN}, 7);
  }

  @Override public void onRequestPermissionsResult(int ma, String[] q, int[] kq) {
    super.onRequestPermissionsResult(ma, q, kq);
    if (ma == 7 && coQuyenVideo()) timCungThuMuc();
    if (caiDat != null) caiDat.dsDoi();
  }

  /** Biết tệp nằm đâu nhưng thư mục bị ẩn khỏi thư viện Android. */
  boolean biMuc;
  private boolean choMoiTep;

  void xinMoiTep() {
    choMoiTep = true;
    Uri u = Uri.parse("package:" + getPackageName());
    try { startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, u)); }
    catch (android.content.ActivityNotFoundException e) { startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)); }
  }

  void timCungThuMuc() {
    Muc m = dang();
    if (m == null || m.id != null || ds.size() > 1) return;
    new Thread(() -> {
      CungThuMuc.KetQua q = new CungThuMuc.KetQua();
      try { q = CungThuMuc.tim(this, m); } catch (RuntimeException e) { Log.w(LOG, "cung thu muc: " + e.getClass().getSimpleName()); }
      List<Muc> kq = q.ds;
      boolean muc = q.biMuc;
      runOnUiThread(() -> {
        if (isDestroyed() || isFinishing() || dang() != m || ds.size() > 1) return;
        biMuc = muc;
        if (kq == null) {
          if (caiDat != null) caiDat.dsDoi();
          int lan = dat.so("nhacMoiTep", 0);
          if (muc && lan < 2) { // chỉ nhắc hai lần đầu
            dat.datSo("nhacMoiTep", lan + 1);
            android.widget.Toast.makeText(this, "Chưa thấy các video cùng thư mục. Bấm nút Danh sách phát để cho phép", android.widget.Toast.LENGTH_LONG).show();
          }
          return;
        }
        ds = kq;
        danhSo();
        xep = dat.so("xep", XepDs.TEN);
        xepNguoc = dat.bat("xepNguoc", false);
        ds = XepDs.xep(kq, xep, xepNguoc);
        hd.dat(ds.size(), ds.indexOf(m));
        hienTen();
        if (caiDat != null) caiDat.dsDoi();
      });
    }).start();
  }

  // ---------- Thứ tự danh sách ----------

  /** Cách xếp đang dùng, -1 là đã kéo tay. */
  int xep;
  boolean xepNguoc;

  private void danhSo() { for (int k = 0; k < ds.size(); k++) ds.get(k).thuTu = k; xep = XepDs.BAN_DAU; xepNguoc = false; }

  private void datThuTu(List<Muc> moi) {
    int[] cho = new int[ds.size()];
    java.util.IdentityHashMap<Muc, Integer> v = new java.util.IdentityHashMap<>();
    for (int k = 0; k < moi.size(); k++) v.put(moi.get(k), k);
    for (int k = 0; k < cho.length; k++) cho[k] = v.get(ds.get(k));
    ds = moi;
    hd.xep(cho);
    tay.removeCallbacks(napKe);
    tay.postDelayed(napKe, 4000);
    hienTen();
  }

  void xepDs(int kieu, boolean nguoc) {
    xep = kieu;
    xepNguoc = nguoc;
    // Nhớ cho các thư mục trong máy lần sau; danh sách của Jellyfin luôn mở theo thứ tự Jellyfin gửi.
    if (dang() != null && dang().id == null && kieu != XepDs.BAN_DAU) { dat.datSo("xep", kieu); dat.datBat("xepNguoc", nguoc); }
    datThuTu(XepDs.xep(ds, kieu, nguoc));
  }

  void doiCho(int tu, int toi) {
    if (tu == toi) return;
    List<Muc> moi = new ArrayList<>(ds);
    moi.add(toi, moi.remove(tu));
    xep = -1;
    datThuTu(moi);
  }

  /** Jellyfin gửi hàng đợi sang. Video đang chạy giữ nguyên, chỉ thêm những video quanh nó. */
  private void nhanDs(List<Muc> l, int cho) {
    Muc cu = dang(), moi = l.get(cho);
    if (isDestroyed() || isFinishing() || cu == null || ds.size() > 1 || !moi.id.equals(cu.id)) return;
    cu.ten = moi.ten;
    cu.duongDan = moi.duongDan;
    cu.daiMs = moi.daiMs;
    cu.pdTrong = moi.pdTrong;
    boolean coKem = !moi.dinhKem.isEmpty() && cu.dinhKem.isEmpty();
    cu.dinhKem = moi.dinhKem;
    cu.co = moi.co;
    cu.tao = moi.tao;
    if (cu.phuDe.isEmpty() && !moi.phuDe.isEmpty()) { // app Jellyfin không gửi kèm phụ đề rời: gắn vào phim đang mở
      cu.phuDe = moi.phuDe;
      napLai(cu, chonThem(cu));
    } else if (coKem && ass.dangDung()) loiLai();
    l.set(cho, cu);
    ds = l;
    danhSo();
    hd.dat(l.size(), cho);
    nhanHang = l.size() > 1;
    tay.removeCallbacks(napKe);
    tay.postDelayed(napKe, 4000);
    hienTen();
    if (caiDat != null) caiDat.dsDoi();
  }

  private void docPhuDe(Intent i, Muc m) {
    Parcelable[] p = i.getParcelableArrayExtra("subs"), bat = i.getParcelableArrayExtra("subs.enable");
    String[] nhan = i.getStringArrayExtra("subs.name");
    for (int k = 0; p != null && k < p.length; k++) {
      if (!(p[k] instanceof Uri)) continue;
      Uri s = (Uri) p[k];
      boolean chon = bat != null && bat.length > 0 && s.equals(bat[0]);
      m.phuDe.add(new MediaItem.SubtitleConfiguration.Builder(s).setMimeType(kieuPhuDe(s))
          .setLabel(nhan != null && k < nhan.length ? nhan[k] : "Phụ đề " + (k + 1))
          .setSelectionFlags(chon ? C.SELECTION_FLAG_DEFAULT : 0).build());
    }
  }

  /** Phát video đang chọn trong danh sách. tuCho < 0: tự chọn chỗ bắt đầu. */
  private void phat(long tuCho) {
    Muc m = dang();
    moLuc = SystemClock.elapsedRealtime();
    rotKhung = 0;
    mocKhoa.xoa();
    diemKeo.moi();
    veMs = -1;
    datAB(-1, -1);
    boLoi();
    boPhuDePhu();
    if (m.id == null && !m.khoa().equals(m.khoaCu())) doiKhoa(m);
    tay.removeCallbacks(huongTheo);
    nhat.xoay = dat.so("xh" + m.khoa(), 0);
    moiSang = true;
    caoVideo = 0;
    doiNhip = false;
    datGd(dat.nutXoayGd() ? dat.so("ug" + m.khoa(), 0) : 0, false);
    if (tuCho < 0) tuCho = !dat.bat("xemTiep", true) ? 0 : m.id != null ? m.viTriMs : dat.p.getLong("vt" + m.khoa(), 0);
    tiengThieu = null;
    tay.removeCallbacks(napKe);
    hienTen();
    if (androidx.media3.common.util.Util.inferContentType(m.uri) != C.CONTENT_TYPE_OTHER) {
      loi.setText("Lướt chưa phát được luồng HLS hoặc DASH");
      loi.setVisibility(View.VISIBLE);
      may.stop();
      return;
    }
    DocMucLuc.CHO_PHEP.clear();
    if (DocMucLuc.khoa(m.uri) != null) DocMucLuc.CHO_PHEP.add(DocMucLuc.khoa(m.uri));
    may.setTrackSelectionParameters(may.getTrackSelectionParameters().buildUpon()
        .setPreferredTextLanguages("vi", "vie").setSelectUndeterminedTextLanguage(true).build()); // phụ đề không ghi ngôn ngữ vẫn được bật
    napThem(m);
    int them = chonThem(m);
    choPd = them < 0 ? -1 : m.phuDe.size() + them;
    choTieng = -1;
    may.setMediaItem(goi(m), tuCho);
    may.setPlayWhenReady(true);
    may.setRepeatMode(dat.lap() == 1 ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF);
    may.prepare();
    tay.postDelayed(napKe, 4000);
    baoLuc = SystemClock.elapsedRealtime();
    if (m != nho) jelly.bao("", m, tuCho, false);
    tay.removeCallbacks(nhip);
    tay.post(nhip);
    if (caiDat == null || bang.getVisibility() != View.VISIBLE) hienDieuKhien(!coNen);
  }

  /** Khi video đang xem đã chạy êm, tải sẵn mục lục của video kế để chuyển sang là có hình ngay. */
  private final Runnable napKe = new Runnable() {
    @Override public void run() {
      int k = hd.tron ? -1 : hd.ke(dat.lap() == 2);
      if (k < 0 || k == hd.dang) return;
      if (may.getPlaybackState() != Player.STATE_READY || may.getTotalBufferedDuration() < 5000) { tay.postDelayed(this, 4000); return; }
      Uri u = ds.get(k).uri;
      String khoa = DocMucLuc.khoa(u);
      if (khoa == null || getSystemService(android.net.ConnectivityManager.class).isActiveNetworkMetered()) return;
      DataSource s = http.createDataSource();
      Muc mk = ds.get(k);
      if (mk.id != null && mk.pdTrong != null && !mk.pdTrong.isEmpty()) new Thread(() -> {
        // Để máy chủ tách phụ đề của video kế từ bây giờ.
        try { TrichLoi.tai(TrichLoi.diaChi(u, mk.id, mk.pdTrong.get(0), false)); } catch (java.io.IOException e) { Log.i(LOG, "chua tach duoc phu de video ke"); }
      }).start();
      new Thread(() -> {
        KhoMucLuc.Ban co = kho.lay(khoa);
        if (co != null) { co.dong(); return; }
        try { Log.i(LOG, "tai san muc luc video ke: " + kho.nap(khoa, new DocMucLuc.Mang(s, u))); }
        catch (java.io.IOException | RuntimeException e) { Log.w(LOG, "chua tai san duoc: " + e.getClass().getSimpleName()); }
      }).start();
    }
  };

  /** Chỗ xem và dấu trang lưu theo khoá cũ thì chuyển sang khoá mới. */
  private void doiKhoa(Muc m) {
    android.content.SharedPreferences.Editor e = dat.p.edit();
    String a = m.khoaCu(), b = m.khoa();
    if (dat.p.contains("vt" + a)) { if (!dat.p.contains("vt" + b)) e.putLong("vt" + b, dat.p.getLong("vt" + a, 0)); e.remove("vt" + a); }
    if (dat.p.contains("dt" + a)) { if (!dat.p.contains("dt" + b)) e.putString("dt" + b, dat.p.getString("dt" + a, "")); e.remove("dt" + a); }
    if (dat.p.contains("xh" + a)) { if (!dat.p.contains("xh" + b)) e.putInt("xh" + b, dat.p.getInt("xh" + a, 0)); e.remove("xh" + a); }
    if (dat.p.contains("ug" + a)) { if (!dat.p.contains("ug" + b)) e.putInt("ug" + b, dat.p.getInt("ug" + a, 0)); e.remove("ug" + a); }
    e.apply();
    dat.doiKeoCua(a, b);
  }

  private void hienTen() {
    Muc m = dang();
    if (bt.nhieu != ds.size() > 1) { bt.nhieu = !bt.nhieu; goc.requestLayout(); }
    chuTen.setText(m.ten);
    chuDem.setText("Video " + (hd.dang + 1) + " trên " + ds.size());
    chuDem.setVisibility(ds.size() > 1 ? View.VISIBLE : View.GONE);
    nTruoc.setVisibility(ds.size() > 1 ? View.VISIBLE : View.GONE);
    nKe.setVisibility(nTruoc.getVisibility());
    nTruoc.setAlpha(hd.truoc(dat.lap() == 2) >= 0 ? 1 : .35f);
    nKe.setAlpha(hd.ke(dat.lap() == 2) >= 0 ? 1 : .35f);
    hienMoc();
    capNhatPhien();
  }

  void sangMuc(int k, boolean lui) {
    if (k < 0 || k >= ds.size()) return;
    roiVideo(false);
    boTamSW();
    hd.chuyen(k, lui);
    pd.lechUs = 0;
    phong = 1;
    khungGiay = 30;
    daHuong = xoayTay;
    loi.setVisibility(View.GONE);
    phat(-1);
    baoThe(ds.size() > 1 ? (k + 1) + "/" + ds.size() : "", dang().ten);
    anThe(1200);
    if (caiDat != null) caiDat.dsDoi();
  }

  void sau() { sangHoacBao(hd.ke(dat.lap() == 2), false); }
  void truoc() { sangHoacBao(hd.truoc(dat.lap() == 2), true); }

  private void sangHoacBao(int k, boolean lui) {
    if (k >= 0) { sangMuc(k, lui); return; }
    if (ds.size() < 2 && !coNen) { moBang(Bang.DANH_SACH); return; }
    baoThe(lui ? "Đầu danh sách" : "Hết danh sách", "");
    anThe(900);
  }

  // ---------- Phiên phát: tai nghe, màn hình khoá, thông báo ----------

  private void taoPhien() {
    phien = new MediaSession(this, "Lướt");
    phien.setCallback(new MediaSession.Callback() {
      @Override public void onPlay() { may.play(); }
      @Override public void onPause() { may.pause(); }
      @Override public void onSkipToNext() { sau(); }
      @Override public void onSkipToPrevious() { truoc(); }
      @Override public void onSeekTo(long ms) { may.seekTo(ms); }
    });
  }

  String tenChoThongBao() { return dat.bat("tenThongBao", false) && dang() != null ? dang().ten : "Đang phát trong Lướt"; }

  private void capNhatPhien() {
    if (may == null || dang() == null) return;
    boolean chay = may.getPlayWhenReady() && may.getPlaybackState() != Player.STATE_ENDED;
    phien.setPlaybackState(new PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
        | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SEEK_TO | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS)
        .setState(chay ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, may.getCurrentPosition(), chay ? tocDo : 0).build());
    phien.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, tenChoThongBao())
        .putLong(MediaMetadata.METADATA_KEY_DURATION, Math.max(0, may.getDuration())).build());
    phien.setActive(true);
    if (coNen) goiNen();
  }

  @Override public void onPositionDiscontinuity(Player.PositionInfo a, Player.PositionInfo b, int r) { if (!dangTua) capNhatPhien(); }

  private static String kieuPhuDe(Uri u) {
    String s = String.valueOf(u.getPath()).toLowerCase(Locale.ROOT);
    if (s.endsWith(".vtt")) return MimeTypes.TEXT_VTT;
    if (s.endsWith(".ass") || s.endsWith(".ssa")) return MimeTypes.TEXT_SSA;
    if (s.endsWith(".ttml")) return MimeTypes.APPLICATION_TTML;
    return MimeTypes.APPLICATION_SUBRIP;
  }

  @Override public void onVideoSizeChanged(VideoSize v) {
    if (v.width == 0 || v.height == 0) return;
    tile = v.width * v.pixelWidthHeightRatio / v.height;
    hinhW = Math.round(v.height * tile);
    hinhH = v.height;
    ass.phim(Math.round(hinhW), v.height);
    if (!daHuong) {
      daHuong = true;
      huongTheoHinh();
    }
    canHinh();
  }

  // ---------- Chiều màn hình ----------

  /** Người dùng tự chọn ngang hay dọc (xoayTay), và khoá xoay. */
  private boolean tayNgang, khoaXoay, daHuongLan;

  private boolean dangNgang() { return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE; }

  /** Điện thoại: hình ngang thì để màn hình ngang, hình dọc thì để dọc. Đang khoá, hoặc giao diện xoay riêng, thì màn hình đứng yên dù tay cầm nghiêng. */
  private void huongTheoHinh() {
    boolean laTablet = getResources().getConfiguration().smallestScreenWidthDp >= 600
        || goc != null && goc.getWidth() > 0 && goc.getHeight() > 0 && Math.min(goc.getWidth(), goc.getHeight()) / d >= 600;
    boolean tuDo = laTablet && !xoayTay, ngang = xoayTay ? tayNgang : tile >= 1;
    daHuongLan = true;
    if (khoaXoay || gdTu || lop.goc() != 0) setRequestedOrientation(tuDo || ngang == dangNgang() ? ActivityInfo.SCREEN_ORIENTATION_LOCKED
        : ngang ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
    else setRequestedOrientation(tuDo ? ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        : ngang ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
  }

  // ---------- Xoay riêng giao diện, hình đứng yên ----------

  LopXoay lop;
  private NutXoayGd nutGd;
  private NutXoayMan nutMan;
  /** Tự xoay giao diện theo tay cầm. */
  private boolean gdTu;
  private android.view.OrientationEventListener camTay;
  private int tayDung = -1, tayMoi; // chiều đứng của tay cầm so với thân máy, tính theo số lần 90°
  private final Runnable theoTay = () -> { tayDung = tayMoi; xoayTheoTay(); };

  private void xoayTheoTay() {
    if (gdTu && tayDung >= 0) quayGd((tayDung - getDisplay().getRotation() + 4) % 4, true);
  }

  private void quayGd(int g, boolean chuyen) {
    if (g == lop.goc()) return;
    Khoi.goc = g;
    lop.dat(g, chuyen);
    goc.requestLayout();
    mauXoay();
  }

  private void nghieng(int deg) {
    if (deg < 0 || !gdTu) return; // máy đang nằm ngửa thì giữ nguyên
    int k = (4 - Math.round(deg / 90f) % 4) % 4;
    if (tayDung >= 0) { // phải nghiêng hẳn sang phía khác mới đổi
      int lech = Math.abs(deg - (360 - 90 * tayDung) % 360);
      if (Math.min(lech, 360 - lech) < 60) k = tayDung;
    }
    if (k == tayMoi) return;
    tayMoi = k;
    tay.removeCallbacks(theoTay);
    if (k != tayDung) tay.postDelayed(theoTay, tayDung < 0 ? 0 : 180);
  }

  private void batCamTay() {
    if (camTay == null) camTay = new android.view.OrientationEventListener(this) {
      @Override public void onOrientationChanged(int deg) { nghieng(deg); }
    };
    tay.removeCallbacks(theoTay);
    tayDung = tayMoi = -1;
    if (gdTu && dangMo) camTay.enable(); else camTay.disable();
  }

  /** g: 0 tới 3 là số lần 90° theo chiều kim đồng hồ so với hình, 4 là tự xoay theo tay cầm. */
  private void datGd(int g, boolean chuyen) {
    gdTu = g == 4;
    if (!gdTu) quayGd(g, chuyen);
    batCamTay();
    mauXoay();
    if (daHuongLan) huongTheoHinh();
  }

  private void chonGd(int g) {
    datGd(g, true);
    if (dang() == null) return;
    String k = "ug" + dang().khoa();
    if (g == 0) dat.p.edit().remove(k).apply(); else dat.p.edit().putInt(k, g).apply();
  }

  private void mauXoay() {
    if (nutGd == null) return;
    nutGd.trangThai(lop.goc() != 0, gdTu);
    nutMan.trangThai(dangNgang(), khoaXoay);
  }

  private void dungNutXoay() {
    nutGd = new NutXoayGd(this, new NutXoayGd.Nghe() {
      @Override public void cham() {
        boolean san = lop.goc() == 0 && !gdTu;
        chonGd(0);
        if (san) baoThe("Vuốt nút này để xoay", "Trái, phải: 90° · Lên: lật ngược · Giữ: tự xoay"); else baoThe("Giao diện mặc định", "");
        anThe(san ? 2200 : 800);
        henAn();
      }
      @Override public void giu() { chonGd(4); baoThe("Tự xoay giao diện", "Các nút xoay theo tay cầm, hình đứng yên"); anThe(1600); henAn(); }
      @Override public void dangVuot(int h) {
        if (h == 0) { anThe(0); henAn(); return; }
        tay.removeCallbacks(anDi);
        baoThe(h == NutXoayGd.LEN ? "Lật ngược giao diện" : h == NutXoayGd.PHAI ? "Xoay giao diện sang phải" : "Xoay giao diện sang trái", "");
      }
      @Override public void vuot(int h) {
        int n = dat.so("vuotGd", 0);
        if (n < 9) dat.datSo("vuotGd", n + 1);
        the.animate().cancel();
        the.setAlpha(0);
        chonGd((lop.goc() + h) % 4);
        henAn();
      }
    });
    dieuKhien.them("xoaygd", nutGd);
    nutMan = new NutXoayMan(this);
    nutMan.setOnClickListener(v -> { xoay(); henAn(); });
    nutMan.setOnLongClickListener(v -> { datKhoaXoay(!khoaXoay); henAn(); return true; });
    dieuKhien.them("xoay", nutMan);
  }

  void datNutXoayGd() {
    if (!dat.nutXoayGd()) chonGd(0);
    nutGd.setVisibility(dat.nutXoayGd() ? View.VISIBLE : View.GONE);
    dieuKhien.requestLayout();
    goc.requestLayout();
  }

  /** Chạm: đổi ngang, dọc. */
  private void xoay() {
    if (!gdTu && lop.goc() != 0) chonGd(0);
    boolean ngang = !dangNgang();
    xoayTay = true;
    tayNgang = ngang;
    huongTheoHinh();
    tay.postDelayed(() -> { // có máy tính bảng không cho app xoay, chỉ thu khung lại
      if (isDestroyed() || !xoayTay || tayNgang != ngang || dangNgang() == ngang && !bThuKhung()) return;
      xoayTay = khoaXoay = false;
      huongTheoHinh();
      mauXoay();
      baoThe("Máy không cho app xoay màn hình", "");
      anThe(1600);
    }, 900);
  }

  /** Cửa sổ của app nhỏ hơn hẳn màn hình. */
  private boolean bThuKhung() {
    if (isInMultiWindowMode()) return false;
    android.graphics.Rect c = getWindowManager().getCurrentWindowMetrics().getBounds(), m = getWindowManager().getMaximumWindowMetrics().getBounds();
    return (long) c.width() * c.height() < (long) m.width() * m.height() * 8 / 10;
  }

  /** Giữ: khoá đúng chiều đang xem. Mở khoá thì lại theo video. */
  private void datKhoaXoay(boolean k) {
    khoaXoay = xoayTay = k;
    tayNgang = dangNgang();
    huongTheoHinh();
    mauXoay();
    baoThe(k ? "Đã khoá xoay" : "Đã mở khoá xoay", k ? "Giữ nút này lần nữa để mở" : "Màn hình theo chiều của video");
    anThe(1400);
  }

  // ---------- Xoay hình khi xem ----------

  int xoayHinh() { return nhat.xoay; }

  /** Bấm liền vài lần để tới đúng góc thì màn hình chưa đổi chiều vội. */
  private final Runnable huongTheo = () -> { if (!xoayTay) huongTheoHinh(); };

  void datXoayHinh(int gocXoay) {
    if (gocXoay == nhat.xoay || dang() == null) return;
    android.content.SharedPreferences.Editor e = dat.p.edit();
    String k = "xh" + dang().khoa();
    if (gocXoay == 0) e.remove(k); else e.putInt(k, gocXoay);
    e.apply();
    nhat.xoay = gocXoay;
    phong = 1;
    mauNhanh();
    if (may.getVideoFormat() == null) return;
    // Tua về đúng khung đang hiện để bộ giải mã mở lại với góc mới. Tua tới đúng chỗ đang đứng thì máy phát bỏ qua, nên lệch đi 1 ms.
    long nay = may.getCurrentPosition(), us = nhat.trongPhimUs(), ms = us == Long.MIN_VALUE || Math.abs(us / 1000 - nay) > 1000 ? nay : Math.max(0, us / 1000);
    if (ms == nay) ms = ms > 0 ? ms - 1 : 1;
    may.seekTo(ms);
    tay.removeCallbacks(huongTheo);
    tay.postDelayed(huongTheo, 1000);
  }

  @Override public void onTracksChanged(Tracks t) {
    chonLai(t);
    timLoi(t);
    if (dat.pdSong() && pdPhuId == null) tuChonPhuDePhu();
    xemTieng(t);
    for (Tracks.Group g : t.getGroups()) for (int k = 0; k < g.length; k++) {
      Format f = g.getTrackFormat(k);
      if (g.getType() == C.TRACK_TYPE_VIDEO && g.isTrackSelected(k) && f.frameRate > 0) khungGiay = f.frameRate;
    }
  }

  @Override public void onPlaybackStateChanged(int s) {
    quay.animate().alpha(s == Player.STATE_BUFFERING && !dangTua ? 1 : 0).setDuration(150)
        .setStartDelay(s == Player.STATE_BUFFERING ? 350 : 0);
    if (s == Player.STATE_READY) { loi.setVisibility(View.GONE); hienMoc(); capNhatPhien(); }
    if (s != Player.STATE_ENDED || dangTua) return;
    int k = dat.bat("tuKe", true) ? hd.ke(dat.lap() == 2) : -1;
    if (k >= 0) sangMuc(k, false); else { xong = true; finish(); }
  }

  @Override public void onIsPlayingChanged(boolean c) { capNhatNut(); xinTanSo(); }
  @Override public void onPlayWhenReadyChanged(boolean p, int r) { capNhatNut(); }

  private void capNhatNut() {
    nutPhat.setImageResource(may.getPlayWhenReady() ? R.drawable.i_pause : R.drawable.i_play);
    for (View v : new View[] {khungLui, khungToi}) v.setVisibility(may.getPlayWhenReady() ? View.GONE : View.VISIBLE);
    thanh.chay(may.isPlaying());
    capNhatPhien();
    henAn();
    kinh();
  }

  // ---------- Kiểu khối ----------

  private int khoiDang;
  private boolean dangMo;
  private ChupPhim chupPhim;

  /** Chép hình phim cho kiểu Kính lỏng, chỉ trong lúc có thứ bằng kính đang hiện trên hình. */
  private void kinh() {
    if (the == null) return;
    boolean can = Khoi.kieu == Khoi.KINH && Build.VERSION.SDK_INT >= 33 && dangMo && !isInPictureInPictureMode()
        && (dieuKhien.getVisibility() == View.VISIBLE || bang.getVisibility() == View.VISIBLE || the.getAlpha() > 0 && the.getBackground() != null
            || tSang.getVisibility() == View.VISIBLE || tAm.getVisibility() == View.VISIBLE || nutMoKhoa.getVisibility() == View.VISIBLE
            || bc.luon && bc.nut >= BoCuc.NUT_TRAI && bc.moNut > 0 && lopNut.getVisibility() == View.VISIBLE);
    if (chupPhim == null) { if (!can) return; chupPhim = new ChupPhim(hinh); }
    // Đang kéo hoặc giữ x4 thì chỉ còn thẻ báo là kính: chép thưa lại, nhường máy cho việc tua.
    chupPhim.chay(!can ? 0 : dangTua || dangGiu ? 100 : may != null && may.isPlaying() ? 33 : 250);
  }

  /** Vừa đổi kiểu khối trong cài đặt. */
  void doiKhoi() { Khoi.doc(dat); doiMau(); kinh(); }

  void doiThanh() { thanh.doc(); }

  @Override public void onPlayerError(PlaybackException e) {
    Log.w(LOG, "loi " + e.getErrorCodeName());
    for (Throwable t = e; t != null; t = t.getCause())
      if (t instanceof KhoMucLuc.DaDoi) { phat(may.getCurrentPosition()); return; } // mục lục cũ đã bỏ, mở lại từ máy chủ
    boolean giaiLoi = e.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED || e.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED
        || e.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED || e.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES;
    Format fl = e instanceof androidx.media3.exoplayer.ExoPlaybackException x ? x.rendererFormat : null;
    boolean tieng = fl != null && androidx.media3.common.MimeTypes.isAudio(fl.sampleMimeType);
    if (giaiLoi && tieng && !tamTieng) {
      tamTieng = true;
      dungLai();
      return;
    }
    if (giaiLoi && !tieng && !tamSW && dat.giaiMa() != Dat.SW) {
      tamSW = true;
      dungLai();
      baoThe("Chuyển sang SW", "Chip không giải mã được video này");
      anThe(2500);
      return;
    }
    boolean mangLoi = e.errorCode >= 2000 && e.errorCode < 3000;
    loi.setText((mangLoi ? "Mất kết nối tới máy chủ." : "Không phát được video này (" + e.getErrorCodeName() + ").")
        + "\nChạm vào đây để thử lại");
    loi.setVisibility(View.VISIBLE);
  }

  @Override protected void onActivityResult(int q, int r, Intent i) {
    super.onActivityResult(q, r, i);
    if (q == Bang.CHON_PHONG && caiDat != null) caiDat.phongToi(r == RESULT_OK && i != null ? i.getData() : null);
    if (q == Bang.CHON_BO && r == RESULT_OK && caiDat != null) caiDat.boPhongToi(i);
    if (q == Bang.CHON_PD && r == RESULT_OK && i != null && i.getData() != null) moTepPhuDe(i.getData());
  }

  // ---------- Phụ đề thêm vào: tải trên mạng, tự mở, hoặc nằm cạnh video ----------

  /** Luồng cần bật lại sau khi nạp lại video: số thứ tự phụ đề rời, số thứ tự tiếng. -1 là không. */
  private int choPd = -1, choTieng = -1;

  private static MediaItem goi(Muc m) { return new MediaItem.Builder().setUri(m.uri).setSubtitleConfigurations(m.moiPhuDe()).build(); }
  private java.io.File khoPd(Muc m) { return new java.io.File(getFilesDir(), "pd/" + m.khoa()); }

  private static MediaItem.SubtitleConfiguration cauHinh(java.io.File f, String nhan, String ngon) {
    Uri u = Uri.fromFile(f);
    return new MediaItem.SubtitleConfiguration.Builder(u).setMimeType(kieuPhuDe(u)).setLabel(nhan).setLanguage(ngon).build();
  }

  /** Phụ đề đã thêm lần trước, và tệp phụ đề cùng tên trong thư mục của video. */
  private void napThem(Muc m) {
    if (m.daNap) return;
    m.daNap = true;
    if (m.id == null && CungThuMuc.moiTep() && CungThuMuc.trongMay(m.uri)) for (java.io.File f : CungThuMuc.phuDeCanh(this, m.uri)) {
      String n = f.getName().toLowerCase(Locale.ROOT);
      m.them.add(cauHinh(f, f.getName(), n.matches(".*[._ -](vi|vie|viet|vietsub)[._ -][^.]*$") ? "vi" : n.matches(".*[._ -](en|eng|english)[._ -][^.]*$") ? "en" : null));
      m.themTep.add(null);
    }
    try {
      JSONArray a = new org.json.JSONObject(dat.p.getString("pd" + m.khoa(), "{}")).optJSONArray("ds");
      for (int k = 0; a != null && k < a.length(); k++) {
        JSONArray x = a.getJSONArray(k);
        java.io.File f = new java.io.File(khoPd(m), x.getString(0));
        if (!f.exists()) continue;
        m.them.add(cauHinh(f, x.getString(1), x.isNull(2) ? null : x.getString(2)));
        m.themTep.add(x.getString(0));
      }
    } catch (org.json.JSONException e) { Log.w(LOG, "doc phu de da them: " + e.getMessage()); }
  }

  /** Phụ đề đã thêm mà lần trước đang bật. */
  private int chonThem(Muc m) {
    try { return m.themTep.indexOf(new org.json.JSONObject(dat.p.getString("pd" + m.khoa(), "{}")).optString("chon", "?")); }
    catch (org.json.JSONException e) { return -1; }
  }

  private void luuThem(Muc m, String chon) {
    JSONArray a = new JSONArray();
    for (int k = 0; k < m.them.size(); k++) if (m.themTep.get(k) != null) a.put(new JSONArray().put(m.themTep.get(k)).put(m.them.get(k).label).put(m.them.get(k).language == null ? org.json.JSONObject.NULL : m.them.get(k).language));
    try {
      if (a.length() == 0) dat.p.edit().remove("pd" + m.khoa()).apply();
      else dat.p.edit().putString("pd" + m.khoa(), new org.json.JSONObject().put("ds", a).put("chon", chon == null ? "?" : chon).toString()).apply();
    } catch (org.json.JSONException e) { Log.w(LOG, "luu phu de: " + e.getMessage()); }
  }

  /** Người dùng tự chọn luồng phụ đề trong bảng: nhớ nếu đó là phụ đề đã thêm. */
  void nhoPhuDe(String nhom) {
    Muc m = dang();
    choPd = -1;
    if (m == null || m.them.isEmpty()) return;
    int k = thuThem(m, nhom);
    luuThem(m, k < 0 ? null : m.themTep.get(k));
  }

  /** Nhóm luồng của Media3 ("2:..." là phụ đề rời thứ hai) -> chỗ trong m.them, -1 nếu không phải. */
  private static int thuThem(Muc m, String nhom) {
    if (nhom == null || nhom.indexOf(':') < 1 || m.moiPhuDe().isEmpty()) return -1;
    try { int k = Integer.parseInt(nhom.substring(0, nhom.indexOf(':'))) - 1 - m.phuDe.size(); return k >= 0 && k < m.them.size() ? k : -1; }
    catch (NumberFormatException e) { return -1; }
  }

  /** Phụ đề đã thêm đang bật, -1 nếu không có. */
  int themDangBat() {
    for (Tracks.Group g : may.getCurrentTracks().getGroups()) if (g.getType() == C.TRACK_TYPE_TEXT && g.isSelected()) return thuThem(dang(), g.getMediaTrackGroup().id);
    return -1;
  }

  /** Media3 chỉ nhận thêm phụ đề khi nạp lại video; giữ nguyên chỗ xem và tiếng đang chọn. */
  private void napLai(Muc m, int them) {
    int k = 0;
    choTieng = -1;
    for (Tracks.Group g : may.getCurrentTracks().getGroups()) if (g.getType() == C.TRACK_TYPE_AUDIO) { if (g.isSelected() && k > 0) choTieng = k; k++; }
    choPd = them < 0 ? -1 : m.phuDe.size() + them;
    if (them >= 0) may.setTrackSelectionParameters(may.getTrackSelectionParameters().buildUpon().clearOverridesOfType(C.TRACK_TYPE_TEXT).setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).build());
    boLoi();
    may.setMediaItem(goi(m), may.getCurrentPosition());
    if (may.getPlaybackState() == Player.STATE_IDLE) may.prepare();
  }

  private void chonLai(Tracks t) {
    if (choPd < 0 && choTieng < 0) return;
    var b = may.getTrackSelectionParameters().buildUpon();
    int k = 0;
    boolean co = false;
    for (Tracks.Group g : t.getGroups()) {
      boolean chon = g.getType() == C.TRACK_TYPE_TEXT && choPd >= 0 && g.getMediaTrackGroup().id.startsWith((choPd + 1) + ":") || g.getType() == C.TRACK_TYPE_AUDIO && k++ == choTieng;
      if (!chon) continue;
      b.setOverrideForType(new androidx.media3.common.TrackSelectionOverride(g.getMediaTrackGroup(), 0));
      co = true;
    }
    if (!co) return;
    choPd = choTieng = -1;
    may.setTrackSelectionParameters(b.build());
  }

  interface Xong { void bao(String loi); }

  /** Thêm một phụ đề vào video đang xem và bật nó lên. */
  void ganPhuDe(byte[] b, String nhan, String ngon, Xong xong) {
    Muc m = dang();
    long dai = may.getDuration();
    new Thread(() -> {
      String s = AssDoc.chu(b), loi = null, duoi = AssDoc.la(s) ? ".ass" : s.startsWith("WEBVTT") ? ".vtt" : ".srt", ten = Long.toString(System.currentTimeMillis(), 36) + duoi;
      java.io.File f = new java.io.File(khoPd(m), ten);
      long cuoi = 0;
      try {
        byte[] u = s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        KhoLoi<List<Cue>> k = TrichLoi.doc(u, kieuPhuDe(Uri.fromFile(f)));
        if (k == null) loi = "Tệp này không phải phụ đề Lướt đọc được";
        else {
          cuoi = k.het() / 1000;
          f.getParentFile().mkdirs();
          java.nio.file.Files.write(f.toPath(), u);
        }
      } catch (java.io.IOException | RuntimeException e) { Log.w(LOG, "gan phu de: " + e.getClass().getSimpleName()); loi = "Không đọc được phụ đề này"; }
      String l = loi;
      boolean lech = dai > 0 && cuoi > dai + 90_000;
      tay.post(() -> {
        if (isDestroyed()) return;
        if (l == null && m == dang()) {
          m.them.add(cauHinh(f, nhan, ngon));
          m.themTep.add(ten);
          luuThem(m, ten);
          pd.lechUs = 0;
          napLai(m, m.them.size() - 1);
          if (lech) { baoThe("Phụ đề dài hơn video", "Có thể là của bản phim khác"); anThe(3500); }
        }
        xong.bao(l);
      });
    }).start();
  }

  void goPhuDe(int k) {
    Muc m = dang();
    String ten = m.themTep.get(k);
    if (ten == null) return;
    new java.io.File(khoPd(m), ten).delete();
    m.them.remove(k);
    m.themTep.remove(k);
    luuThem(m, null);
    napLai(m, -1);
  }

  private void moTepPhuDe(Uri u) {
    new Thread(() -> {
      byte[] b = null;
      String ten = null;
      try (android.database.Cursor q = getContentResolver().query(u, new String[] {android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) { if (q != null && q.moveToFirst()) ten = q.getString(0); }
      catch (RuntimeException e) { Log.i(LOG, "khong ro ten tep phu de"); }
      try { b = TrichLoi.docRoi(this, u); } catch (java.io.IOException | RuntimeException e) { Log.w(LOG, "mo phu de: " + e.getClass().getSimpleName()); }
      byte[] bb = b;
      String t = ten == null ? "Tệp của bạn" : ten;
      tay.post(() -> {
        Xong x = l -> { if (l != null) android.widget.Toast.makeText(this, l, android.widget.Toast.LENGTH_LONG).show(); if (caiDat != null) caiDat.pdDoi(); };
        if (bb == null) x.bao("Không đọc được tệp này"); else ganPhuDe(bb, t, null, x);
      });
    }).start();
  }

  float khungGiay() { return khungGiay; }

  // ---------- Phụ đề song ngữ ----------

  String pdPhuId;
  String pdPhuLoi;
  private int pdPhuLuot;

  void datSongNgu(boolean bat) {
    dat.datBat("pdSong", bat);
    if (bat) {
      if (pdPhuId == null) tuChonPhuDePhu();
    } else {
      boPhuDePhu();
    }
    phuDe.invalidate();
  }

  void boPhuDePhu() {
    pdPhuLuot++;
    pdPhuId = null;
    pdPhuLoi = null;
    pd.khoPhu = null;
    pd.lechPhuUs = 0;
    if (phuDe != null) phuDe.datPhu(List.of());
  }

  void tuChonPhuDePhu() {
    Muc m = dang();
    if (m == null || may == null) return;
    String primaryLang = "";
    for (Tracks.Group g : may.getCurrentTracks().getGroups()) {
      if (g.getType() == C.TRACK_TYPE_TEXT && g.isSelected()) {
        String l = g.getTrackFormat(0).language;
        if (l != null) primaryLang = l.toLowerCase(Locale.ROOT);
      }
    }
    String wantLang = primaryLang.startsWith("vi") ? "en" : primaryLang.startsWith("en") ? "vi" : "";
    Tracks.Group bestG = null;
    int bestK = 0, bestEmb = -1;
    String bestId = null;
    int bestScore = -1, embDem = 0;
    for (Tracks.Group g : may.getCurrentTracks().getGroups()) {
      if (g.getType() != C.TRACK_TYPE_TEXT) continue;
      String gid = g.getMediaTrackGroup().id;
      boolean laRoi = !m.moiPhuDe().isEmpty() && !gid.startsWith("0:");
      int embOrd = laRoi ? -1 : embDem++;
      for (int k = 0; k < g.length; k++) {
        if (!g.isTrackSupported(k)) continue;
        if (g.isTrackSelected(k)) continue;
        Format f = g.getTrackFormat(k);
        String id = laRoi ? "roi:" + gid : "emb:" + f.id + ":" + embOrd;
        String lang = f.language == null ? "" : f.language.toLowerCase(Locale.ROOT);
        int score = !wantLang.isEmpty() && lang.startsWith(wantLang) ? 2 : 1;
        if (score > bestScore) {
          bestScore = score;
          bestG = g;
          bestK = k;
          bestEmb = embOrd;
          bestId = id;
        }
      }
    }
    if (bestG != null) chonPhuDePhu(bestId, bestG, bestK, bestEmb);
  }

  void chonPhuDePhu(String id, Tracks.Group g, int trackIdx, int embOrder) {
    Muc m = dang();
    if (m == null || g == null) return;
    pdPhuId = id;
    pdPhuLoi = "Đang tải phụ đề phụ…";
    int luot = ++pdPhuLuot;
    pd.khoPhu = null;
    phuDe.datPhu(List.of());
    pd.raPhu = c -> tay.post(() -> { if (pd.khoPhu != null) phuDe.datPhu(c); });
    String gid = g.getMediaTrackGroup().id;
    Format f = g.getTrackFormat(trackIdx);
    Context app = getApplicationContext();
    new Thread(() -> {
      KhoLoi<List<Cue>> kq = null;
      String loiMsg = null;
      try {
        if (id.startsWith("roi:")) {
          int so = Integer.parseInt(gid.substring(0, gid.indexOf(':'))) - 1;
          if (so >= 0 && so < m.moiPhuDe().size()) {
            MediaItem.SubtitleConfiguration x = m.moiPhuDe().get(so);
            byte[] b = TrichLoi.docRoi(app, x.uri);
            kq = TrichLoi.doc(b, x.mimeType);
          }
        } else {
          String goc = String.valueOf(f.codecs != null ? f.codecs : f.sampleMimeType);
          boolean laAss = goc.contains("ssa");
          String container = String.valueOf(f.containerMimeType);
          int so = Integer.parseInt(f.id.substring(f.id.indexOf(':') + 1));
          boolean mang = String.valueOf(m.uri.getScheme()).startsWith("http");
          if (mang && m.id != null) {
            int chiSo = m.pdTrong == null || m.pdTrong.contains(so - 1) || embOrder < 0 || embOrder >= m.pdTrong.size() ? so - 1 : m.pdTrong.get(embOrder);
            byte[] b = TrichLoi.tai(TrichLoi.diaChi(m.uri, m.id, chiSo, laAss));
            kq = TrichLoi.doc(b, laAss);
          } else if (!mang && container.contains("matroska")) {
            kq = TrichLoi.tuTep(app, m.uri, so, () -> luot != pdPhuLuot || isDestroyed());
          } else if (!mang && container.contains("mp4")) {
            kq = TrichLoi.tuTepMp4(app, m.uri, so, () -> luot != pdPhuLuot || isDestroyed());
          } else {
            loiMsg = "Phụ đề phụ hỗ trợ tệp rời, MKV/MP4 trong máy và Jellyfin";
          }
        }
      } catch (java.io.IOException | RuntimeException e) {
        Log.w(LOG, "chua lay duoc phu de phu: " + e.getClass().getSimpleName());
        loiMsg = "Không đọc được phụ đề phụ này";
      }
      KhoLoi<List<Cue>> k = kq;
      String err = k == null ? (loiMsg != null ? loiMsg : "Không đọc được phụ đề phụ này") : null;
      tay.post(() -> {
        if (luot != pdPhuLuot || isDestroyed()) return;
        pd.khoPhu = k;
        pdPhuLoi = err;
        if (k != null && may != null) {
          long t = may.getCurrentPosition() * 1000L - pd.lechPhuUs;
          List<Cue> cuesNow = new ArrayList<>();
          for (List<Cue> x : k.luc(t)) cuesNow.addAll(x);
          phuDe.datPhu(cuesNow);
        }
        if (caiDat != null) caiDat.pdDoi();
      });
    }).start();
  }

  private void capNhatPhuDePhuDuPhong(long posMs) {
    if (!dat.pdSong() || pd.khoPhu == null || may == null) return;
    if (!may.getTrackSelectionParameters().disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)) return;
    long t = posMs * 1000L - pd.lechPhuUs;
    List<Cue> c = new ArrayList<>();
    for (List<Cue> x : pd.khoPhu.luc(t)) c.addAll(x);
    phuDe.datPhu(c);
  }

  // ---------- Phụ đề .ass nguyên bản ----------

  /** Gọi ngoài luồng chính. Hiện ngay bằng phông đang có, rồi tải phông thiếu và hiện lại cho đúng. */
  private void dungAss(String s, List<byte[]> kem, int luot) {
    AssDoc d = new AssDoc(s);
    List<byte[]> san = new ArrayList<>();
    for (int r : new int[] {R.font.chu, R.font.chu_dam}) try (java.io.InputStream in = getResources().openRawResource(r)) { san.add(in.readAllBytes()); } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    KhoPhong kho = new KhoPhong(new java.io.File(getFilesDir(), "phong"), san, Bang.phongRieng(this));
    KhoPhong.Bo b = kho.tim(d, kem, false);
    hienAss(d, b, luot);
    if (!b.thieu || !dat.taiPhong() || luot != loiLuot) return;
    long t = SystemClock.elapsedRealtime();
    KhoPhong.Bo b2 = kho.tim(d, kem, true);
    Log.i(LOG, "ass: tim phong tren mang " + (SystemClock.elapsedRealtime() - t) + " ms, thay " + b2.doi);
    hienAss(d, b2, luot);
  }

  private void hienAss(AssDoc d, KhoPhong.Bo b, int luot) {
    byte[] x = d.viet(b.doi);
    tay.post(() -> {
      if (luot != loiLuot || isDestroyed()) return;
      ass.dat(x, b.phong, Math.round(hinhW), Math.round(hinhH));
      phuDe.datNhuong(true);
    });
  }

  /** Đổi cài đặt phụ đề, hoặc vừa biết thêm phông đính kèm. */
  void loiLai() { loiKhoa = null; timLoi(may.getCurrentTracks()); }

  @Override public void onCues(CueGroup g) {
    KhoLoi<List<Cue>> k = pd.kho;
    if (k == null) { phuDe.dat(g.cues); return; }
    // Đối chiếu với phụ đề đọc từ chính video: lệch vài lần tức là lấy nhầm luồng, quay về cách thường.
    StringBuilder b = new StringBuilder();
    for (List<Cue> x : k.luc(g.presentationTimeUs + 20_000)) for (Cue c : x) b.append(gon(c)).append('\n');
    boolean coChu = false, khop = false;
    for (Cue c : g.cues) if (!gon(c).isEmpty()) { coChu = true; khop |= b.indexOf(gon(c)) >= 0; }
    if (!coChu) return;
    loiLech = khop ? 0 : loiLech + 1;
    if (loiLech >= 3) { Log.w(LOG, "phu de khong khop, bo kho loi"); loiLuot++; pd.kho = null; ass.bo(); phuDe.datNhuong(false); phuDe.dat(g.cues); }
  }

  private static String gon(Cue c) { return c.text == null ? "" : c.text.toString().replaceAll("\\s+", ""); }

  // ---------- Phụ đề: đọc trọn một lần để tua vào giữa câu không bị mất ----------

  private String loiKhoa;
  private int loiLech, loiLuot;

  private void boLoi() {
    loiKhoa = null;
    loiLuot++;
    loiLech = 0;
    pd.kho = null;
    pd.ra = c -> tay.post(() -> { if (pd.kho != null) phuDe.dat(c); });
    pd.nhip = t -> ass.luc(t, khungGiay);
    ass.bo();
    phuDe.datNhuong(false);
    phuDe.dat(List.of());
  }

  /** Phụ đề rời: đọc trọn một lần, để lúc kéo tua chữ vẫn chạy theo hình. */
  private void loiRoi(Muc m, String nhom) {
    String khoa = m.khoa() + "/roi/" + nhom;
    if (khoa.equals(loiKhoa)) return;
    boLoi();
    loiKhoa = khoa;
    int luot = loiLuot, so;
    try { so = Integer.parseInt(nhom.substring(0, nhom.indexOf(':'))) - 1; } catch (RuntimeException e) { return; }
    if (so < 0 || so >= m.moiPhuDe().size()) return;
    MediaItem.SubtitleConfiguration x = m.moiPhuDe().get(so);
    boolean goc = MimeTypes.TEXT_SSA.equals(x.mimeType) && dat.assGoc();
    Context app = getApplicationContext();
    new Thread(() -> {
      try {
        byte[] b = TrichLoi.docRoi(app, x.uri);
        KhoLoi<List<Cue>> k = TrichLoi.doc(b, x.mimeType);
        tay.post(() -> {
          if (luot != loiLuot || k == null) return;
          Log.i(LOG, "da co tron phu de roi: " + k.so() + " cau");
          pd.kho = k;
        });
        if (goc) dungAss(AssDoc.chu(b), List.of(), luot);
      } catch (java.io.IOException | RuntimeException e) { Log.w(LOG, "chua lay duoc phu de roi: " + e.getClass().getSimpleName()); }
    }).start();
  }

  private void timLoi(Tracks t) {
    Muc m = dang();
    if (m == null) return;
    int thu = -1, dem = 0;
    Format f = null;
    for (Tracks.Group g : t.getGroups()) {
      if (g.getType() != C.TRACK_TYPE_TEXT) continue;
      // Khi có tệp phụ đề rời, Media3 đánh "0:" cho luồng nằm trong video, "1:" cho tệp rời đầu tiên.
      if (!m.moiPhuDe().isEmpty() && !g.getMediaTrackGroup().id.startsWith("0:")) {
        if (g.isTrackSelected(0)) { loiRoi(m, g.getMediaTrackGroup().id); return; }
        continue;
      }
      if (g.isTrackSelected(0)) { thu = dem; f = g.getTrackFormat(0); }
      dem++;
    }
    String goc = f == null ? "" : String.valueOf(f.codecs != null ? f.codecs : f.sampleMimeType);
    boolean laAss = goc.contains("ssa"), chu = laAss || goc.contains("subrip");
    // MP4 có mục lục riêng cho phụ đề nên không bị lỗi này.
    if (!chu || !String.valueOf(f.containerMimeType).contains("matroska")) { if (loiKhoa != null) boLoi(); return; }
    String khoa = m.khoa() + "/" + f.id;
    if (khoa.equals(loiKhoa)) return;
    boLoi();
    loiKhoa = khoa;
    int luot = loiLuot, so;
    try { so = Integer.parseInt(f.id.substring(f.id.indexOf(':') + 1)); } catch (RuntimeException e) { return; }
    boolean mang = String.valueOf(m.uri.getScheme()).startsWith("http");
    if (mang && m.id == null) return;
    // Số luồng trong MKV thường là số thứ tự + 1; nếu máy chủ không có số đó thì lấy theo thứ tự phụ đề.
    int chiSo = m.pdTrong == null || m.pdTrong.contains(so - 1) || thu >= m.pdTrong.size() ? so - 1 : m.pdTrong.get(thu);
    Context app = getApplicationContext();
    new Thread(() -> {
      try {
        KhoLoi<List<Cue>> kk;
        String nguyen = null;
        List<byte[]> kem = List.of();
        if (mang) {
          byte[] b = TrichLoi.tai(TrichLoi.diaChi(m.uri, m.id, chiSo, laAss));
          kk = TrichLoi.doc(b, laAss);
          if (laAss && dat.assGoc()) nguyen = AssDoc.chu(b);
        } else if (laAss && dat.assGoc()) {
          TrichLoi.Nguyen n = TrichLoi.assTuTep(app, m.uri, so, () -> luot != loiLuot || isDestroyed());
          if (n == null) return;
          nguyen = n.ass;
          kem = n.phong;
          kk = TrichLoi.doc(nguyen.getBytes(java.nio.charset.StandardCharsets.UTF_8), true);
        } else kk = TrichLoi.tuTep(app, m.uri, so, () -> luot != loiLuot || isDestroyed());
        KhoLoi<List<Cue>> k = kk;
        tay.post(() -> {
          if (luot != loiLuot || k == null) return;
          Log.i(LOG, "da co tron phu de: " + k.so() + " cau");
          pd.kho = k;
        });
        if (nguyen != null) dungAss(nguyen, mang ? TrichLoi.phongKem(m.uri, m.id, m.dinhKem) : kem, luot);
      } catch (java.io.IOException | RuntimeException e) { Log.w(LOG, "chua lay duoc tron phu de: " + e.getClass().getSimpleName()); }
    }).start();
  }

  // ---------- Thiếu bộ giải mã tiếng ----------

  private String tiengThieu;

  private void xemTieng(Tracks t) {
    String thieu = null;
    boolean co = false;
    for (Tracks.Group g : t.getGroups()) if (g.getType() == C.TRACK_TYPE_AUDIO) {
      if (g.isSupported()) co = true; else thieu = Bang.codec(g.getTrackFormat(0));
    }
    if (co || thieu == null) { tiengThieu = null; return; }
    if (thieu.equals(tiengThieu)) return;
    tiengThieu = thieu;
    baoThe("Không có tiếng", "Máy này thiếu bộ giải mã " + thieu);
    anThe(5000);
  }

  // ---------- Lặp đoạn A-B, hẹn giờ ----------

  void datAB(long a, long b) {
    abA = a;
    abB = b;
    if (abTin != null) { abTin.cancel(); abTin = null; }
    hienMoc();
    if (a < 0 || b <= a) return;
    abTin = may.createMessage((loai, x) -> { if (!dangTua) may.seekTo(abA); })
        .setLooper(Looper.getMainLooper()).setPosition(b).setDeleteAfterDelivery(false).send();
    may.seekTo(a);
  }

  private final Runnable tatMay = () -> { may.pause(); hetGio = 0; };

  void henTat(int phut) {
    tay.removeCallbacks(tatMay);
    hetGio = phut == 0 ? 0 : SystemClock.elapsedRealtime() + phut * 60_000L;
    if (phut > 0) tay.postDelayed(tatMay, phut * 60_000L);
  }

  int conPhut() { return hetGio == 0 ? 0 : (int) Math.max(1, (hetGio - SystemClock.elapsedRealtime() + 59_999) / 60_000); }

  /** Trả kết quả theo kiểu MX Player để Jellyfin lưu vị trí và mở video kế tiếp. */
  @Override public void finish() {
    if (may != null && !isFinishing()) {
      roiVideo(true);
      // Tua đã tự phát cả danh sách thì báo "người dùng dừng", để Jellyfin không phát lại video kế một lần nữa.
      // Android cấm trả đường dẫn file:// sang app khác (văng app), nên trường hợp đó chỉ trả vị trí.
      android.net.Uri u = getIntent().getData();
      if (u != null && "file".equals(u.getScheme())) u = null;
      if (nho != null) setResult(RESULT_OK, new Intent("com.mxtech.intent.result.VIEW", u)
          .putExtra("position", (int) nhoMs).putExtra("duration", (int) nhoDai)
          .putExtra("end_by", xong && !nhanHang && dang() == nho ? "playback_completion" : "user"));
      may.pause();
    }
    super.finish();
  }

  @Override public void onBackPressed() {
    if (suaPd != null) boSuaPhuDe();
    else if (sua != null) boSua();
    else if (bang.getVisibility() == View.VISIBLE) { if (!caiDat.lui()) dongBang(); }
    else if (khoa) datKhoa(false);
    else finish();
  }

  // ---------- Kéo để tua: chính xác từng khung, hình chạy theo tay ----------

  private void batTua() {
    if (dangTua) return;
    tay.removeCallbacks(doTha);
    dangTua = true;
    tuaTu = tuaToi = keoMs = may.getCurrentPosition();
    demKeo.batDau(SystemClock.elapsedRealtime());
    hienMs = guiMs = tuaTu;
    choHinh = false;
    may.setScrubbingModeEnabled(true);
  }

  private final MocKhoa mocKhoa = new MocKhoa();
  private final DiemKeo diemKeo = new DiemKeo();
  /** hienMs: khung đang hiện, guiMs: khung vừa yêu cầu. */
  private long hienMs, guiMs, tuaGui, keoMs;
  private boolean choHinh;
  /** Mạng chậm, hình mãi chưa tới: không đứng chờ, đi tiếp tới chỗ ngón tay. */
  private final Runnable keoTre = () -> { if (dangTua && choHinh) { choHinh = false; hienMs = guiMs; guiKeo(); } };

  private DiemKeo.Khoa khoaKeo() {
    Muc m = dang();
    androidx.media3.extractor.SeekMap s = m == null ? null : mocKhoa.cua(m.uri);
    return s == null ? null : new DiemKeo.Khoa() {
      private long tron(long us) { return (us + 999) / 1000; } // làm tròn lên, kẻo rơi vào khung ngay trước khung khoá
      @Override public long truoc(long ms) { return tron(s.getSeekPoints(ms * 1000).first.timeUs); }
      @Override public long sau(long ms) { return tron(s.getSeekPoints(ms * 1000).second.timeUs); }
    };
  }

  private void guiKeo() {
    if (hienMs == tuaToi) return;
    // Ngón tay nhích chưa tới một khung: khung cần hiện chính là khung đang thấy, không giải mã lại từ khung khoá.
    if (nhat.dungKhung(tuaToi, khungGiay)) { hienMs = guiMs = tuaToi; return; }
    guiMs = diemKeo.tiep(hienMs, tuaToi, khoaKeo());
    choHinh = true;
    tuaLuc = tuaGui = SystemClock.elapsedRealtime();
    may.seekTo(guiMs);
    tay.removeCallbacks(keoTre);
    tay.postDelayed(keoTre, 1200);
  }

  /** Hình vừa yêu cầu đã hiện: đi tiếp nếu ngón tay còn ở xa. */
  private void hinhToi() {
    long luc = SystemClock.elapsedRealtime();
    demKeo.hinh(luc);
    if (!choHinh) return;
    choHinh = false;
    diemKeo.daToi(hienMs, guiMs, luc - tuaGui, khoaKeo());
    hienMs = guiMs;
    guiKeo();
  }

  private void tuaDen(long ms) {
    long dai = may.getDuration();
    if (dai == C.TIME_UNSET) return;
    ms = Math.max(0, Math.min(dai - 50, ms));
    keoMs = ms; // thanh đi sát ngón tay, kể cả khi chưa đủ một khung để đổi hình
    thanh.invalidate();
    if (Math.abs(ms - tuaToi) < 1000 / khungGiay * .5f) return;
    tuaToi = ms;
    if (may.getVideoFormat() == null) may.seekTo(ms); // chỉ có tiếng: không có hình để chờ
    else {
      if (choHinh && diemKeo.nenBo(hienMs, guiMs, ms, SystemClock.elapsedRealtime() - tuaGui, khoaKeo())) {
        may.setScrubbingModeEnabled(false); // Media3 chỉ bỏ lệnh đang chờ khi ra khỏi chế độ kéo
        may.setScrubbingModeEnabled(true);
        choHinh = false;
      }
      if (!choHinh) guiKeo();
    }
    long lech = ms - tuaTu;
    baoThe(gio(ms), (lech < 0 ? "−" : "+") + giay(Math.abs(lech)));
    capNhatThoiGian(ms);
    capNhatPhuDePhuDuPhong(ms);
  }

  private void hetTua() {
    if (!dangTua) return;
    nhat.danhDau();
    tay.postDelayed(doTha, 1500);
    dangTua = false;
    tay.removeCallbacks(keoTre);
    if (may.getVideoFormat() != null && guiMs != tuaToi) {
      // Hình chỉ còn cách ngón tay một chút: phát tiếp từ khung đang thấy, đừng đổi sang khung khác. Còn xa thì mới đi nốt.
      if (dat.muot() && Math.abs(tuaToi - guiMs) <= keoGiay() * 6) tuaToi = guiMs;
      else { tuaLuc = SystemClock.elapsedRealtime(); may.seekTo(tuaToi); }
    }
    Log.i(LOG, "keo: " + demKeo);
    if (Math.abs(tuaToi - tuaTu) > 2000) veMs = tuaTu;
    may.setScrubbingModeEnabled(false);
    capNhatPhien();
    anThe(250);
    henAn();
  }

  /** Mức của lần kéo đang diễn ra, tính một lần lúc đặt tay. */
  private float mucKeo;

  float keoChung() { return dat.keoChung(may.getDuration(), dang() == null ? null : dang().khoa()); }

  float keoGiay() {
    int g = dang() == null ? 0 : dat.keoCua(dang().khoa());
    return g > 0 ? g : keoChung();
  }

  /** Đặt đúng bằng mức chung thì bỏ mức riêng. */
  void datKeo(float giay) {
    long dai = may.getDuration();
    if (!dat.keoRieng() || dang() == null) { dat.datKeo(giay, dai); return; }
    int g = Math.round(giay);
    dat.datKeoCua(dang().khoa(), g == Math.round(keoChung()) ? 0 : g, dai);
  }

  @Override public void keoBatDau() { mucKeo = keoGiay(); batTua(); }
  @Override public void keo(float p) { tuaDen(tuaTu + (long) (p * mucKeo * 1000)); }
  @Override public void keoXong() { hetTua(); }

  void nhay(long ms) {
    long dai = may.getDuration(), t = Math.max(0, may.getCurrentPosition() + ms);
    Log.i(LOG, "nhay " + (t - ms) + " -> " + t);
    tuaLuc = SystemClock.elapsedRealtime();
    // Nhảy tới gần: bật chế độ kéo đúng một nhịp để giải mã tiếp từ khung đang hiện, không quay về khung khoá.
    boolean tiep = ms > 0 && !dangTua && may.getVideoFormat() != null;
    if (tiep) may.setScrubbingModeEnabled(true);
    may.seekTo(dai == C.TIME_UNSET ? t : Math.min(t, dai - 50));
    if (tiep) may.setScrubbingModeEnabled(false);
  }

  private void buoc(int k) {
    may.pause();
    nhay(Math.round(k * 1000 / khungGiay + (k > 0 ? .5f : -.5f)));
  }

  // ---------- Giữ để tăng tốc ----------

  @Override public void giuBatDau() {
    if (!may.getPlayWhenReady()) may.play();
    dangGiu = true;
    hienDieuKhien(false);
    datGiu(dat.giuTocDo());
    nhat.danhDau();
  }

  private void datGiu(float m) {
    giuMuc = m;
    sink.tieng = dat.giuTieng();
    sink.giu = true;
    may.setPlaybackParameters(new PlaybackParameters(m));
    // Chỉ nhắc vài lần đầu, sau đó để màn hình gọn.
    int n = dat.so("nhacGiu", 0);
    boolean le = bc.the == BoCuc.THE_TRAI || bc.the == BoCuc.THE_PHAI;
    baoThe("×" + Truot.viet(m), n < 4 && !le && dat.giuTruot() ? "Trượt ngang để đổi" : "");
  }

  @Override public void giuTruot(float dp) {
    if (!dat.giuTruot()) return;
    float m = Math.round(dat.giuTocDo() * 4 + (int) (dp / 18)) / 4f;
    if ((int) (dp / 18) == 0) m = dat.giuTocDo();
    m = Math.max(Dat.TOC_MIN, Math.min(Dat.TOC_MAX, m));
    if (dangGiu && m != giuMuc) datGiu(m);
  }

  @Override public void giuXong() {
    if (!dangGiu) return;
    soGiu = nhat.tinh(giuMuc);
    Log.i(LOG, "giu: " + java.util.Arrays.toString(soGiu) + ", bo qua " + nhat.boQua + ", rot " + rotKhung);
    nhat.danhDau();
    tay.removeCallbacks(doThaGiu);
    tay.postDelayed(doThaGiu, 700);
    dangGiu = false;
    if (dat.so("nhacGiu", 0) < 4) dat.datSo("nhacGiu", dat.so("nhacGiu", 0) + 1);
    sink.giu = false;
    may.setPlaybackParameters(new PlaybackParameters(tocDo));
    anThe(0);
  }

  // ---------- Sáng / âm lượng / chạm / phóng ----------

  @Override public void docBatDau(boolean trai) {
    if (!dat.vuotDoc()) return;
    docMoi = true;
    float s = getWindow().getAttributes().screenBrightness;
    docDau = trai ? (s >= 0 ? s : sangMay()) : am.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) amMax;
  }

  /** Độ sáng máy đang dùng, để thanh trượt không bắt đầu từ một mức đoán bừa. */
  private float sangMay() {
    int v = android.provider.Settings.System.getInt(getContentResolver(), android.provider.Settings.System.SCREEN_BRIGHTNESS, 128);
    return Math.max(0, Math.min(1, v / 255f));
  }

  @Override public void doc(boolean trai, float p) {
    if (!dat.vuotDoc()) return;
    float v = Math.max(0, Math.min(1, docDau + p * 1.3f));
    if (trai) {
      WindowManager.LayoutParams a = getWindow().getAttributes();
      a.screenBrightness = Math.max(.01f, v);
      getWindow().setAttributes(a);
    } else am.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(v * amMax), 0);
    ThanhDoc t = trai ? tSang : tAm;
    t.dat(v, trai ? R.drawable.i_sang : v == 0 ? R.drawable.i_mute : R.drawable.i_vol);
    if (docMoi) { // chỉ một lần mỗi lượt vuốt: gọi lại theo từng nhịp tay thì thanh kẹt ở độ mờ 0
      docMoi = false;
      hienDieuKhien(false);
      lopNut.animate().cancel();
      lopNut.setAlpha(0); // nhường chỗ cho thanh trượt
      the.animate().cancel();
      the.setAlpha(0);
      t.setVisibility(View.VISIBLE);
      kinh();
      t.animate().cancel();
      t.animate().alpha(1).setStartDelay(0).setDuration(90).withEndAction(null);
    }
  }

  @Override public void docXong() {
    for (ThanhDoc t : new ThanhDoc[] {tSang, tAm})
      t.animate().alpha(0).setStartDelay(500).setDuration(180).withEndAction(() -> t.setVisibility(View.GONE));
    if (bc.luon) lopNut.animate().alpha(1).setStartDelay(600).setDuration(180);
  }

  @Override public void cham() {
    if (bang.getVisibility() == View.VISIBLE) { dongBang(); return; }
    if (khoa) {
      nutMoKhoa.setVisibility(View.VISIBLE);
      kinh();
      tay.removeCallbacks(anMoKhoa);
      tay.postDelayed(anMoKhoa, 2500);
      return;
    }
    hienDieuKhien(!hien);
  }

  private final Runnable anMoKhoa = () -> nutMoKhoa.setVisibility(View.GONE);

  @Override public boolean chamDoi(int vung) {
    hienDieuKhien(false);
    if (vung == 0) { phatDung(); return false; }
    tuaNut(vung);
    return true;
  }

  private long tuaNutLuc, tuaNutTong;

  /** Tua một nấc. Bấm liên tiếp thì thẻ báo cộng dồn. */
  private void tuaNut(int chieu) {
    long n = SystemClock.elapsedRealtime();
    int s = dat.chamDoi() * chieu;
    boolean noi = n - tuaNutLuc < 900 && Long.signum(tuaNutTong) == chieu;
    tuaNutTong = noi ? tuaNutTong + s : s;
    tuaNutLuc = n;
    if (!noi) veMs = may.getCurrentPosition();
    nhay(s * 1000L);
    String dau = (tuaNutTong < 0 ? "−" : "+") + Math.abs(tuaNutTong) + "s";
    baoThe(bc.gon ? dau : gio(Math.max(0, may.getCurrentPosition())), dau);
    anThe(550);
    henAn();
  }

  void phatDung() { if (may.getPlayWhenReady()) may.pause(); else may.play(); }

  @Override public void phong(float k) {
    phong = Math.max(1, Math.min(4, phong * k));
    canHinh();
    baoThe(Math.round(phong * 100) + "%", "Phóng to");
  }

  @Override public void phongXong() { if (phong < 1.05f) phong = 1; canHinh(); anThe(300); }

  private void canHinh() { goc.requestLayout(); }

  /** Phần khuyết của màn hình, nhìn theo chiều của giao diện. */
  private android.graphics.Insets catGd() {
    switch (lop.goc()) {
      case 1: return android.graphics.Insets.of(cat.top, cat.right, cat.bottom, cat.left);
      case 2: return android.graphics.Insets.of(cat.right, cat.bottom, cat.left, cat.top);
      case 3: return android.graphics.Insets.of(cat.bottom, cat.left, cat.top, cat.right);
      default: return cat;
    }
  }

  private List<android.graphics.Rect> catVungGd() {
    int g = lop.goc(), w = goc.getWidth(), h = goc.getHeight();
    if (g == 0) return catVung;
    List<android.graphics.Rect> r = new ArrayList<>();
    for (android.graphics.Rect c : catVung) r.add(g == 1 ? new android.graphics.Rect(c.top, w - c.right, c.bottom, w - c.left)
        : g == 2 ? new android.graphics.Rect(w - c.right, h - c.bottom, w - c.left, h - c.top)
        : new android.graphics.Rect(h - c.bottom, c.left, h - c.top, c.right));
    return r;
  }

  /** Tính lại hình và mọi vị trí theo kích thước hiện tại. Chạy ngay trong lượt đo, nên xoay máy không để lại vị trí cũ. */
  private void tinhBoTri(int w, int h) {
    if (w == 0 || h == 0 || the == null) return;
    float[] k = BoTri.hinh(w, h, tile, kieuHinh, TY_LE[kieuHinh], phong, hinhW, hinhH);
    FrameLayout.LayoutParams l = (FrameLayout.LayoutParams) hinh.getLayoutParams();
    l.width = Math.round(k[0]);
    l.height = Math.round(k[1]);
    // Hình phóng to quá màn hình thì phụ đề .ass thu về vừa khung, để lời thoại không bị cắt.
    float[] ka = k[0] > w + 1 || k[1] > h + 1 ? BoTri.hinh(w, h, tile, 0, 0, 1, 0, 0) : k;
    FrameLayout.LayoutParams la = (FrameLayout.LayoutParams) ass.getLayoutParams();
    la.width = Math.round(ka[0]);
    la.height = Math.round(ka[1]);
    // Cầm dọc: bảng cài đặt nằm dưới thì đẩy hình lên giữa phần còn trống.
    int g = lop.goc();
    if (g % 2 == 1) { int t = w; w = h; h = t; k = new float[] {k[1], k[0]}; } // từ đây tính theo chiều của giao diện
    android.graphics.Insets cat = catGd();
    int[] che = caiDat == null ? new int[2] : caiDat.che(w, h);
    l.bottomMargin = g != 0 ? 0 : Math.round(Math.max(0, Math.min(che[1] / 2f, (h - k[1]) / 2 - cat.top)));
    la.bottomMargin = l.bottomMargin;
    bt.w = w / d; bt.h = h / d;
    bt.trai = cat.left / d; bt.tren = cat.top / d; bt.phai = cat.right / d; bt.duoi = cat.bottom / d;
    bt.le = Math.max(0, (w - k[0]) / 2 / d);
    bt.leDoc = Math.max(0, (h - k[1]) / 2 / d);
    bt.nut = bc.nut; bt.the = bc.the; bt.coNut = bc.coNut;
    float[][] c = bc.cho[w > h ? 1 : 0];
    bt.choLui = c[0]; bt.choToi = c[1]; bt.choThe = c[2];
    bt.hien = hien;
    bt.tablet = Math.min(w, h) / d >= 600;
    bt.khoi = Khoi.coKhung();
    bt.duoiThanh = dat.bat("nutDuoi", false);
    bt.xoayGd = dat.nutXoayGd();
    bt.tin = dat.bat("hienGio", true) || dat.bat("hienPin", true);
    doThe();
    bt.tinh();
    // Hàng nút nhanh: thu nhẹ cho vừa bề ngang; quá nhiều nút thì trượt ngang.
    float[] on = bt.o.get("nhanh");
    int maxNut = bt.tablet ? 52 : 43;
    int rn = hangNhanh.getChildCount() == 0 ? 0 : dp(Math.max(37, Math.min(maxNut, (on[2] - on[0]) / hangNhanh.getChildCount() - .05f)));
    for (int i = 0; i < hangNhanh.getChildCount(); i++) hangNhanh.getChildAt(i).getLayoutParams().width = rn;
    hangNhanh.forceLayout();
    boolean noi = bc.nut >= BoCuc.NUT_TRAI;
    for (NutTua n : new NutTua[] {nLui, nToi}) {
      float[] o = bt.o.get(n == nLui ? "lui" : "toi");
      n.boNen(!Khoi.coKhung() && noi && o != null && (o[2] <= bt.le + 1 || o[0] >= bt.w - bt.le - 1 || o[1] >= bt.h - bt.leDoc - 1));
    }
    capNhatLoaTruNut(w, h);
    float nangDuoi = che[1] > 0 ? che[1] + dp(6) : hien ? Math.round((bt.h - bt.dinhDuoi + 6) * d) : 0;
    float nangTren = hien ? Math.round((bt.dayTren + 8) * d) : Math.max(cat.top, dp(8));
    phuDe.datNang(nangDuoi, che[0], nangTren);
  }

  /** Chặn thao tác vuốt quay lại của hệ thống ngay chỗ đặt nút tua sát mép. */
  private void capNhatLoaTruNut(int w, int h) {
    if (lopNut == null || bc.nut < BoCuc.NUT_TRAI || w <= 0 || h <= 0 || lop.goc() % 2 == 1) {
      if (lopNut != null) lopNut.setSystemGestureExclusionRects(List.of());
      return;
    }
    int edgeW = dp(44), maxH = dp(200), pad = dp(8);
    List<android.graphics.Rect> rects = new ArrayList<>();
    int leftH = 0, rightH = 0;
    for (String ten : new String[] {"lui", "toi"}) {
      float[] o = bt.o.get(ten);
      if (o == null) continue;
      int l = Math.round(o[0] * d), t = Math.round(o[1] * d);
      int r = Math.round(o[2] * d), b = Math.round(o[3] * d);
      int rt = Math.max(0, t - pad), rb = Math.min(h, b + pad);
      if (l < edgeW && leftH < maxH) {
        int rh = Math.min(rb - rt, maxH - leftH);
        if (rh > 0) { rects.add(new android.graphics.Rect(0, rt, Math.min(w, Math.max(edgeW, r)), rt + rh)); leftH += rh; }
      } else if (r > w - edgeW && rightH < maxH) {
        int rh = Math.min(rb - rt, maxH - rightH);
        if (rh > 0) { rects.add(new android.graphics.Rect(Math.max(0, Math.min(w - edgeW, l)), rt, w, rt + rh)); rightH += rh; }
      }
    }
    lopNut.setSystemGestureExclusionRects(rects);
  }

  /** Thẻ báo ôm sát chữ. Ở lề đen thì thu chữ cho vừa lề và bỏ nền, không lấn vào hình. */
  private void doThe() {
    boolean le = (bc.the == BoCuc.THE_TRAI || bc.the == BoCuc.THE_PHAI) && bt.leDung(bc.the == BoCuc.THE_TRAI) >= 48;
    boolean tran = le || bc.gon;
    boolean khoi = Khoi.coKhung();
    int ng = tran ? 0 : dp(khoi ? 14 : 9), doc = tran ? 0 : dp(khoi ? 8 : 6);
    the.setPadding(ng, doc, ng, doc);
    if (tran) the.setBackground(null);
    else if (!khoi) the.setBackground(Ve.nen(Ve.mo(Ve.NEN, 0xB3), dp(10)));
    else if (!(the.getBackground() instanceof Khoi.Nen)) the.setBackground(new Khoi.Nen(the, dp(18), false));
    float toiDa = bt.theToiDa() * d - 2 * ng;
    vua(chuTo, bc.coThe, toiDa);
    vua(chuNho, Math.max(9, bc.coThe * .74f), toiDa);
    the.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
    bt.theW = the.getMeasuredWidth() / d;
    bt.theH = the.getMeasuredHeight() / d;
  }

  private void vua(TextView t, float co, float toiDa) {
    float px = co * getResources().getDisplayMetrics().scaledDensity;
    android.text.TextPaint p = new android.text.TextPaint(t.getPaint());
    p.setTextSize(px);
    // Câu dài thì xuống dòng trước, rồi mới thu nhỏ cho vừa từ dài nhất.
    boolean dai = t == chuNho && p.measureText(t.getText().toString()) > toiDa;
    t.setMaxLines(dai ? 3 : 1);
    t.setMaxWidth(Math.round(toiDa) + 1);
    float r = 0;
    for (String x : dai ? t.getText().toString().split(" ") : new String[] {t.getText().toString()}) r = Math.max(r, p.measureText(x));
    if (r > toiDa) px = Math.max(8 * d, px * toiDa / r);
    if (Math.abs(t.getTextSize() - px) > .5f) t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px);
  }

  // ---------- Nhịp cập nhật ----------

  private final Runnable nhip = new Runnable() {
    @Override public void run() {
      if (!dangTua && may != null) {
        long pos = may.getCurrentPosition();
        if (hien) { capNhatThoiGian(pos); tin.capNhat(false); }
        capNhatPhuDePhuDuPhong(pos);
      }
      kinh();
      if (!chamGan) xinTanSo();
      long n = SystemClock.elapsedRealtime();
      if (may.isPlaying() && n - baoLuc > 10_000 && dang() != nho) {
        baoLuc = n;
        jelly.bao("/Progress", dang(), may.getCurrentPosition(), false);
      }
      tay.postDelayed(this, 250);
    }
  };

  /** Chạm vào thời gian: đổi giữa đã xem và còn lại. */
  private boolean conLai;

  private void capNhatThoiGian(long ms) {
    long dai = Math.max(0, may.getDuration());
    thanh.dat(ms, may.getBufferedPosition(), dai);
    String het = " / " + gio(dai), t = (conLai ? "−" + gio(Math.max(0, dai - ms)) : gio(ms)) + het;
    if (t.contentEquals(chuTai.getText())) return;
    android.text.SpannableString s = new android.text.SpannableString(t);
    s.setSpan(new android.text.style.ForegroundColorSpan(Ve.MO), t.length() - het.length(), t.length(), 0);
    chuTai.setText(s);
  }

  private static String gio(long ms) {
    long s = ms / 1000;
    return s >= 3600 ? String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
        : String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
  }
  private static String giay(long ms) {
    return ms < 60_000 ? String.format(Locale.ROOT, "%.1fs", ms / 1000f) : gio(ms);
  }

  // ---------- Giao diện ----------

  int dp(float v) { return Math.round(v * d); }

  static GradientDrawable nen(int mau, float r) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(mau);
    g.setCornerRadius(r);
    return g;
  }

  private ImageView nut(int icon, float co, String mota, View.OnClickListener l) {
    return Ve.nut(this, icon, co, mota, x -> { l.onClick(x); henAn(); });
  }

  private void dungGiaoDien() {
    goc = new FrameLayout(this) {
      @Override protected void onMeasure(int w, int h) {
        tinhBoTri(MeasureSpec.getSize(w), MeasureSpec.getSize(h));
        super.onMeasure(w, h);
      }
    };
    goc.setBackgroundColor(Color.BLACK);
    hinh = new SurfaceView(this);
    goc.addView(hinh, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));

    ass = new AssView(this);
    goc.addView(ass, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
    lop = new LopXoay(this);
    goc.addView(lop, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));

    phuDe = new PhuDeView(this, dat);
    lop.addView(phuDe, new FrameLayout.LayoutParams(-1, -1));

    cuChi = new CuChi(this);
    cuChi.nghe = this;
    lop.addView(cuChi, new FrameLayout.LayoutParams(-1, -1));

    android.widget.ProgressBar q = new android.widget.ProgressBar(this);
    q.setIndeterminateTintList(ColorStateList.valueOf(Ve.CHU));
    q.setAlpha(0);
    quay = q;
    lop.addView(q, new FrameLayout.LayoutParams(dp(60), dp(60), Gravity.CENTER));

    dungDieuKhien();
    lopNut = new Khung(this, bt);
    lop.addView(lopNut, new FrameLayout.LayoutParams(-1, -1));

    lopThe = new Khung(this, bt);
    the = new LinearLayout(this);
    the.setOrientation(LinearLayout.VERTICAL);
    the.setGravity(Gravity.CENTER);
    the.setAlpha(0);
    chuTo = Ve.so(this, 15, Ve.CHU);
    chuNho = Ve.chu(this, "", 11, Ve.MO, 1);
    chuTo.setGravity(Gravity.CENTER);
    chuNho.setGravity(Gravity.CENTER);
    for (TextView t : new TextView[] {chuTo, chuNho}) t.setShadowLayer(dp(3), 0, dp(1), 0xCC000000);
    the.addView(chuTo, new LinearLayout.LayoutParams(-2, -2));
    LinearLayout.LayoutParams pn = new LinearLayout.LayoutParams(-2, -2);
    pn.topMargin = dp(2);
    the.addView(chuNho, pn);
    lopThe.them("the", the);
    tSang = new ThanhDoc(this);
    tAm = new ThanhDoc(this);
    for (ThanhDoc t : new ThanhDoc[] {tSang, tAm}) { t.setAlpha(0); t.setVisibility(View.GONE); lopThe.them(t == tSang ? "sang" : "am", t); }
    nutMoKhoa = Ve.nut(this, R.drawable.i_lock1, 24, "Mở khoá", v -> datKhoa(false));
    nutMoKhoa.setVisibility(View.GONE);
    lopThe.them("khoa", nutMoKhoa);
    lop.addView(lopThe, new FrameLayout.LayoutParams(-1, -1));

    loi = Ve.chu(this, "", 15, Ve.CHU, 1);
    loi.setGravity(Gravity.CENTER);
    loi.setLineSpacing(0, 1.3f);
    loi.setPadding(dp(24), dp(18), dp(24), dp(18));
    loi.setVisibility(View.GONE);
    loi.setMaxWidth(dp(420));
    loi.setOnClickListener(v -> { loi.setVisibility(View.GONE); may.prepare(); });
    FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
    pl.setMargins(dp(20), 0, dp(20), 0);
    lop.addView(loi, pl);

    bang = new FrameLayout(this);
    bang.setVisibility(View.GONE);
    bang.setOnClickListener(v -> dongBang());
    lop.addView(bang, new FrameLayout.LayoutParams(-1, -1));

    goc.setOnApplyWindowInsetsListener((v, in) -> {
      cat = in.getInsets(WindowInsets.Type.displayCutout());
      android.view.DisplayCutout dc = in.getDisplayCutout();
      catVung = dc == null ? List.of() : dc.getBoundingRects();
      goc.requestLayout();
      return in;
    });
    datBoCuc();
    datNen();
    setContentView(goc);
  }

  private void dungDieuKhien() {
    dieuKhien = new Khung(this, bt);
    dieuKhien.man = true;
    dieuKhien.setAlpha(0);
    dieuKhien.setVisibility(View.GONE);

    dieuKhien.them("back", nut(R.drawable.i_back, 24, "Quay lại", v -> finish()));
    LinearLayout ten = new LinearLayout(this);
    ten.setOrientation(LinearLayout.VERTICAL);
    ten.setGravity(Gravity.CENTER_VERTICAL);
    chuTen = Ve.chu(this, "", 15, Ve.CHU, 2);
    chuTen.setSingleLine();
    chuTen.setEllipsize(android.text.TextUtils.TruncateAt.END);
    chuDem = Ve.chu(this, "", 11.5f, Ve.MO, 1);
    chuDem.setPadding(0, dp(2), 0, 0);
    ten.addView(chuTen);
    ten.addView(chuDem);
    dieuKhien.them("ten", ten);
    tin = new TinView(this, dat);
    dieuKhien.them("tin", tin);
    dieuKhien.them("ds", nut(R.drawable.i_ds, 24, "Danh sách phát", v -> moBang(Bang.DANH_SACH)));
    dieuKhien.them("cc", nut(R.drawable.i_cc, 24, "Tiếng và phụ đề", v -> moBang(Bang.LUONG)));
    dieuKhien.them("tune", nut(R.drawable.i_tune, 24, "Cài đặt", v -> moBang(Bang.PHAT)));

    nutPhat = nut(R.drawable.i_pause, 34, "Phát hoặc dừng", v -> phatDung());
    nTruoc = nut(R.drawable.i_prev, 26, "Video trước", v -> truoc());
    nKe = nut(R.drawable.i_next, 26, "Video kế tiếp", v -> sau());
    khungLui = nut(R.drawable.i_trai, 26, "Lùi một khung hình", v -> buoc(-1));
    khungToi = nut(R.drawable.i_phai, 26, "Tới một khung hình", v -> buoc(1));
    nLui = new NutTua(this, false);
    nToi = new NutTua(this, true);
    dieuKhien.them("phat", nutPhat);
    dieuKhien.them("truoc", nTruoc);
    dieuKhien.them("ke", nKe);
    dieuKhien.them("khungLui", khungLui);
    dieuKhien.them("khungToi", khungToi);

    dieuKhien.them("khoa", nut(R.drawable.i_mokhoa, 23, "Khoá màn hình", v -> datKhoa(true)));
    chuTocDo = Ve.so(this, 15, Ve.CHU);
    chuTocDo.setText("×1");
    chuTocDo.setGravity(Gravity.CENTER);
    chuTocDo.setContentDescription("Tốc độ phát");
    chuTocDo.setBackground(Ve.bam(0, dp(22)));
    chuTocDo.setOnClickListener(v -> moBang(Bang.PHAT));
    chuTocDo.setOnLongClickListener(v -> { // giữ: về ×1, giữ lần nữa: lại mức vừa dùng
      float cu = tocDo;
      datTocDo(tocDo != 1 ? 1 : dat.le("tocCu", 1.5f));
      if (cu != 1) dat.datLe("tocCu", cu);
      return true;
    });
    dieuKhien.them("toc", chuTocDo);
    // Hàng nút nhanh, chọn được trong cài đặt.
    android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
    hs.setHorizontalScrollBarEnabled(false);
    hs.setHorizontalFadingEdgeEnabled(true);
    hs.setFadingEdgeLength(dp(20));
    hs.setOutlineProvider(android.view.ViewOutlineProvider.BOUNDS);
    hs.setClipToOutline(true); // không vẽ tràn sang ổ khoá
    hangNhanh = new LinearLayout(this);
    hs.addView(hangNhanh);
    dieuKhien.them("nhanh", hs);
    nutHinh = nut(R.drawable.i_fit, 23, "Tỷ lệ hình", v -> datHinh(kieuHinh >= 2 ? 0 : kieuHinh + 1));
    nutHinh.setOnLongClickListener(v -> { moBang(Bang.PHAT); return true; });
    dieuKhien.them("hinh", nutHinh);
    dungNutXoay();

    chuTai = Ve.so(this, 13, Ve.CHU);
    chuTai.setSingleLine();
    chuTai.setGravity(Gravity.CENTER_VERTICAL);
    chuTai.setOnClickListener(v -> { conLai = !conLai; capNhatThoiGian(may.getCurrentPosition()); henAn(); });
    LinearLayout oGio = new LinearLayout(this); // viên thời gian ôm sát chữ
    oGio.setGravity(Gravity.CENTER_VERTICAL);
    oGio.addView(chuTai, new LinearLayout.LayoutParams(-2, -1));
    thanh = new ThanhTua(this, dat);
    thanh.nghe = new ThanhTua.Nghe() {
      @Override public void batDau() { tay.removeCallbacks(anDi); batTua(); }
      @Override public void toi(long ms) { tuaDen(ms); }
      @Override public void xong() { hetTua(); }
    };
    thanh.nguon = new ThanhTua.Nguon() {
      @Override public long ms() { return dangTua ? keoMs : may == null ? -1 : may.getCurrentPosition(); }
      @Override public float tocDo() { return dangTua || may == null || !may.isPlaying() ? 0 : may.getPlaybackParameters().speed; }
      @Override public boolean keo() { return dangTua; }
    };
    dieuKhien.them("tai", oGio);
    dieuKhien.them("thanh", thanh);
    lop.addView(dieuKhien, new FrameLayout.LayoutParams(-1, -1));
  }

  /** Nền của các nút, theo kiểu khối đang chọn. */
  private void datNen() {
    khoiDang = Khoi.kieu;
    boolean k = Khoi.coKhung();
    // Kiểu YouTube: viên mờ thấp, vùng bấm vẫn cao cả hàng.
    chuTai.setBackground(k ? Ve.bam(0, dp(20)) : new android.graphics.drawable.InsetDrawable(Ve.bam(Ve.mo(Ve.NEN, 0x66), dp(13)), 0, dp(5), 0, dp(5)));
    chuTai.setPadding(dp(k ? 14 : 8), 0, dp(k ? 14 : 8), 0); // sau khi đặt nền, vì nền có lề sẽ ghi đè lề của chữ
    nutMoKhoa.setBackground(k ? Khoi.bam(nutMoKhoa, dp(22)) : Ve.bam(Ve.mo(Ve.NEN, 0xB3), dp(22)));
    loi.setBackground(k ? new Khoi.Nen(loi, dp(18), true) : Ve.nen(Ve.mo(Ve.MAT, 0xF2), dp(18)));
    the.setBackground(null);
    datNutPhat();
  }

  /** Nút phát ở giữa hình có nền tròn mờ để nhìn rõ; xuống dưới thanh tua thì không cần. */
  void datNutPhat() {
    boolean duoi = dat.bat("nutDuoi", false), k = Khoi.coKhung();
    // Vùng bấm rộng hơn hình tròn nhìn thấy, để dễ trúng.
    nutPhat.setBackground(duoi ? Ve.bam(0, dp(20)) : new android.graphics.drawable.InsetDrawable(k ? Khoi.bam(nutPhat, dp(40)) : Ve.bam(Ve.mo(Ve.NEN, 0x73), dp(40)), dp(k ? 9 : 12)));
    for (View v : new View[] {nTruoc, nKe}) v.setBackground(duoi ? Ve.bam(0, dp(20)) : new android.graphics.drawable.InsetDrawable(k ? Khoi.bam(v, dp(30)) : Ve.bam(Ve.mo(Ve.NEN, 0x59), dp(40)), dp(k ? 6 : 8)));
    goc.requestLayout();
  }

  /** Giờ và pin trên thanh trên. */
  void datTin() {
    tin.setVisibility(dat.bat("hienGio", true) || dat.bat("hienPin", true) ? View.VISIBLE : View.GONE);
    tin.capNhat(true);
    goc.requestLayout();
  }

  boolean dangGhim() { return bc.luon && bc.nut >= BoCuc.NUT_TRAI; }

  /** Ghim: hai nút tua ở lại trên màn hình khi các nút khác đã ẩn. Bỏ ghim thì về chỗ cũ. */
  void datGhim(boolean g) {
    if (g) {
      if (bc.nut < BoCuc.NUT_TRAI) { dat.datSo("nutTruocGhim", bc.nut); bc.nut = dat.so("nutGhim", BoCuc.NUT_TRAI); }
      bc.luon = true;
    } else {
      dat.datSo("nutGhim", bc.nut);
      bc.luon = false;
      if (dat.p.contains("nutTruocGhim")) { bc.nut = dat.so("nutTruocGhim", BoCuc.NUT_GIUA); dat.p.edit().remove("nutTruocGhim").apply(); }
    }
    luuBoCuc();
    mauNhanh();
  }

  // ---------- Nút nhanh ----------

  void datHinh(int k) {
    kieuHinh = k;
    phong = 1;
    canHinh();
    baoThe(TEN_HINH[k], new String[] {"Hiện đủ hình", "Cắt bớt mép hình", "Đầy màn hình, hình bị méo"}[Math.min(k, 2)]);
    if (k > 2) chuNho.setVisibility(View.GONE);
    lopThe.requestLayout();
    anThe(800);
  }

  void dungNhanh() {
    hangNhanh.removeAllViews();
    nhanh.clear();
    for (String k : dat.nhanh()) {
      int icon = k.equals("ghim") ? R.drawable.i_ghim : k.equals("tieng") ? R.drawable.i_vol : k.equals("anh") ? R.drawable.i_cam : k.equals("xoayhinh") ? R.drawable.i_xoayhinh : k.equals("nen") ? R.drawable.i_nen
          : k.equals("ve") ? R.drawable.i_ve : k.equals("dau") ? R.drawable.i_dau : k.equals("pip") ? R.drawable.i_pip
          : k.equals("lap") ? R.drawable.i_lap : k.equals("tron") ? R.drawable.i_tron : 0;
      String ten = k;
      for (String[] n : Dat.NHANH) if (n[0].equals(k)) ten = n[1];
      View v;
      if (icon != 0) v = nut(icon, 23, ten, x -> bamNhanh(k));
      else {
        TextView t = Ve.chu(this, "A-B", 13, Ve.CHU, 2);
        t.setGravity(Gravity.CENTER);
        t.setContentDescription(ten);
        t.setBackground(Ve.bam(0, dp(22)));
        t.setOnClickListener(x -> { bamNhanh(k); henAn(); });
        v = t;
      }
      if (k.equals("ab") || k.equals("dau")) v.setOnLongClickListener(x -> { moBang(Bang.DOAN); return true; });
      if (k.equals("xoayhinh")) v.setOnLongClickListener(x -> { moBang(Bang.PHAT); return true; });
      nhanh.put(k, v);
      hangNhanh.addView(v, new LinearLayout.LayoutParams(dp(43), dp(44)));
    }
    mauNhanh();
  }

  /** Vừa đổi màu chủ đạo hay kiểu khối: các thanh tự lấy màu mới khi vẽ lại, chỉ cần tô lại nút và nền. */
  void doiMau() {
    datNen();
    mauNhanh();
    datBoCuc();
    thanh.doc();
    if (caiDat != null) caiDat.nenBang();
    mauXoay();
    veLai(goc);
  }

  private static void veLai(View v) {
    v.invalidate();
    if (v instanceof ViewGroup) for (int k = 0; k < ((ViewGroup) v).getChildCount(); k++) veLai(((ViewGroup) v).getChildAt(k));
  }

  /** Tô màu các nút đang bật. */
  void mauNhanh() {
    for (Map.Entry<String, View> e : nhanh.entrySet()) {
      String k = e.getKey();
      boolean bat = k.equals("ghim") && dangGhim() || k.equals("tieng") && tatTieng || k.equals("nen") && dat.nen() || k.equals("lap") && dat.lap() > 0
          || k.equals("tron") && hd.tron || k.equals("ab") && abA >= 0 || k.equals("xoayhinh") && nhat.xoay != 0;
      int mau = bat ? Ve.NHAN : Ve.CHU;
      if (e.getValue() instanceof ImageView) {
        ImageView v = (ImageView) e.getValue();
        if (k.equals("tieng")) v.setImageResource(tatTieng ? R.drawable.i_mute : R.drawable.i_vol);
        if (k.equals("ghim")) v.setImageResource(bat ? R.drawable.i_ghim1 : R.drawable.i_ghim);
        if (k.equals("nen")) v.setImageResource(bat ? R.drawable.i_nen1 : R.drawable.i_nen);
        if (k.equals("lap")) v.setImageResource(dat.lap() == 1 ? R.drawable.i_lap1 : R.drawable.i_lap);
        v.setImageTintList(ColorStateList.valueOf(mau));
      } else {
        TextView t = (TextView) e.getValue();
        t.setText(abA < 0 ? "A-B" : abB > abA ? "A-B" : "A…");
        t.setTextColor(mau);
      }
      e.getValue().setSelected(bat);
    }
  }

  private void bamNhanh(String k) {
    String to = null, nhoChu = "";
    switch (k) {
      case "ghim": datGhim(!dangGhim()); to = dangGhim() ? "Đã ghim nút tua" : "Bỏ ghim nút tua"; break;
      case "tieng": tatTieng = !tatTieng; may.setVolume(tatTieng ? 0 : 1); to = tatTieng ? "Tắt tiếng" : "Bật tiếng"; break;
      case "anh": chup(); break;
      case "xoayhinh": datXoayHinh((nhat.xoay + 90) % 360); to = nhat.xoay == 0 ? "Hình như gốc" : "Xoay hình " + nhat.xoay + "°"; break;
      case "ab":
        long v = may.getCurrentPosition();
        if (abA < 0) { datAB(v, -1); to = "A " + gio(v); nhoChu = "Bấm lần nữa ở cuối đoạn"; }
        else if (abB <= abA && v > abA + 200) { long a = abA; datAB(a, v); to = "Lặp A-B"; nhoChu = gio(a) + " đến " + gio(v); }
        else { datAB(-1, -1); to = "Bỏ lặp A-B"; }
        break;
      case "nen": dat.datBat("nen", !dat.nen()); to = dat.nen() ? "Bật phát ở nền" : "Tắt phát ở nền";
        nhoChu = dat.nen() ? "Tiếng chạy tiếp khi rời app hoặc tắt màn hình" : ""; break;
      case "lap": datLap((dat.lap() + (ds.size() > 1 ? 2 : 1)) % (ds.size() > 1 ? 3 : 2));
        to = new String[] {"Không lặp", "Lặp video này", "Lặp danh sách"}[dat.lap()]; break;
      case "tron": datTron(!hd.tron); to = hd.tron ? "Phát trộn" : "Phát theo thứ tự"; break;
      case "ve":
        if (veMs < 0) to = "Chưa tua lần nào";
        else { long cu = may.getCurrentPosition(); may.seekTo(veMs); to = gio(veMs); nhoChu = "Về chỗ trước khi tua"; veMs = cu; }
        break;
      case "dau": to = "Dấu trang " + gio(themDau()); break;
      case "pip": thuNho(); break;
    }
    mauNhanh();
    if (to != null) { baoThe(to, nhoChu); anThe(900); }
  }

  void datLap(int k) {
    dat.datSo("lapKieu", k);
    may.setRepeatMode(k == 1 ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF);
    hienTen();
    mauNhanh();
  }

  void datTron(boolean t) { dat.datBat("tron", t); hd.datTron(t); hienTen(); mauNhanh(); }

  // ---------- Dấu trang, chụp ảnh ----------

  long[] dsDau() {
    String[] a = dat.p.getString("dt" + dang().khoa(), "").split(",");
    long[] r = new long[a[0].isEmpty() ? 0 : a.length];
    for (int k = 0; k < r.length; k++) r[k] = Long.parseLong(a[k]);
    return r;
  }

  void luuDau(java.util.TreeSet<Long> t) {
    StringBuilder b = new StringBuilder();
    for (long x : t) b.append(b.length() > 0 ? "," : "").append(x);
    String k = "dt" + dang().khoa();
    if (t.isEmpty()) dat.p.edit().remove(k).apply(); else dat.p.edit().putString(k, b.toString()).apply();
    hienMoc();
  }

  private long themDau() {
    long v = may.getCurrentPosition();
    java.util.TreeSet<Long> t = new java.util.TreeSet<>();
    for (long x : dsDau()) t.add(x);
    t.add(v);
    luuDau(t);
    return v;
  }

  void toiDau(long ms) { veMs = may.getCurrentPosition(); may.seekTo(ms); }

  private void hienMoc() { if (dang() != null) thanh.datMoc(abA, abB, dsDau()); mauNhanh(); }

  /** Chụp đúng khung hình đang hiện, ở độ phân giải gốc của video, không dính nút hay phụ đề. */
  private void chup() {
    if (hinhW == 0 || !hinh.getHolder().getSurface().isValid()) return;
    android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(hinhW, hinhH, android.graphics.Bitmap.Config.ARGB_8888);
    int noi = dat.so("noiAnh", 0);
    boolean rieng = noi == 2 || noi == 0 && dang().id != null;
    Context app = getApplicationContext();
    android.view.PixelCopy.request(hinh, b, kq -> {
      if (kq != android.view.PixelCopy.SUCCESS) { Log.w(LOG, "chup loi " + kq); baoThe("Không chụp được", ""); anThe(1200); return; }
      new Thread(() -> {
        boolean duoc = true;
        try { Anh.luu(app, b, rieng); } catch (java.io.IOException e) { duoc = false; Log.w(LOG, "luu anh loi", e); }
        boolean dc = duoc;
        tay.post(() -> { baoThe(dc ? "Đã chụp" : "Không lưu được ảnh", dc ? rieng ? "Giữ riêng trong Lướt" : "Trong thư viện ảnh" : ""); anThe(1200); });
      }).start();
    }, tay);
  }

  private void datKhoa(boolean k) {
    khoa = cuChi.khoa = k;
    lopNut.setVisibility(k ? View.GONE : View.VISIBLE);
    nutMoKhoa.setVisibility(View.GONE);
    hienDieuKhien(!k);
    if (k) cham();
  }

  private final Runnable anDi = () -> hienDieuKhien(false);

  private void henAn() {
    tay.removeCallbacks(anDi);
    if (hien && may != null && may.getPlayWhenReady() && !dangTua) tay.postDelayed(anDi, 3000);
  }

  private void hienDieuKhien(boolean h) {
    // Vài lần đầu nút xoay lắc nhẹ mời vuốt, vuốt quen rồi thì thôi.
    if (h && !hien && nutGd != null) { int n = dat.so("vuotGd", 0); nutGd.goiY(n == 0 ? 3 : n < 4 ? 1 : 0); }
    hien = h;
    if (h) {
      if (dieuKhien.getVisibility() != View.VISIBLE) thanh.datNgay();
      dieuKhien.setVisibility(View.VISIBLE);
      if (may != null) capNhatThoiGian(may.getCurrentPosition());
    }
    dieuKhien.animate().cancel();
    dieuKhien.animate().alpha(h ? 1 : 0).setDuration(h ? 120 : 180)
        .withEndAction(h ? null : () -> dieuKhien.setVisibility(View.GONE));
    if (h) tin.capNhat(false);
    lopNut.animate().cancel();
    lopNut.animate().alpha(h || bc.luon ? 1 : 0).setStartDelay(0).setDuration(150);
    for (int k = 0; k < lopNut.getChildCount(); k++) lopNut.getChildAt(k).setEnabled(h || bc.luon);
    goc.requestLayout();
    henAn();
    kinh();
  }

  private void baoThe(String to, String nho) {
    chuTo.setText(to);
    chuNho.setText(nho);
    chuNho.setVisibility(bc.gon || nho.isEmpty() ? View.GONE : View.VISIBLE);
    lopThe.requestLayout();
    the.animate().cancel();
    the.setAlpha(1);
    kinh();
  }

  private void anThe(long cho) { the.animate().alpha(0).setStartDelay(cho).setDuration(160); }

  // ---------- Bố cục: thẻ báo và nút tua ----------

  private int huong() { return lop.getWidth() > lop.getHeight() ? 1 : 0; }

  /** Áp dụng bố cục đang chọn lên màn hình. */
  void datBoCuc() {
    if (lopNut == null || lopThe == null) return;
    boolean noi = bc.nut >= BoCuc.NUT_TRAI;
    NutTua[] n = {nLui, nToi};
    for (int k = 0; k < 2; k++) {
      NutTua v = n[k];
      if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v);
      int chieu = k == 0 ? -1 : 1;
      v.dat(dat.chamDoi(), noi ? bc.moNut : bc.nut == BoCuc.NUT_GIUA && !dat.bat("nutDuoi", false) ? 35 : 0, () -> tuaNut(chieu));
      if (bc.nut != BoCuc.NUT_AN) (noi ? lopNut : dieuKhien).them(k == 0 ? "lui" : "toi", v);
      v.setEnabled(!noi || hien || bc.luon);
    }
    lopNut.animate().cancel();
    lopNut.setAlpha(hien || bc.luon ? 1 : 0);
    if (bc.gon) chuNho.setVisibility(View.GONE);
    goc.requestLayout();
  }

  void luuBoCuc() {
    datBoCuc();
    mauNhanh();
    if (dat.bat("nhoBoCuc", true)) dat.p.edit().putString("bocuc", bc.viet()).apply();
  }

  /** Cho xem thử thẻ báo khi đang chỉnh. */
  void thuThe() { baoThe(bc.gon ? "+12.5s" : gio(3_753_000), "+12.5s"); anThe(1500); }

  void moSua() {
    dongBang();
    hienDieuKhien(false);
    int hg = huong();
    float[][] tam = new float[3][];
    String[] ten = {"lui", "toi", "the"};
    for (int k = 0; k < 3; k++) {
      boolean daTuDat = (k < 2 ? bc.nut == BoCuc.NUT_TU_DAT : bc.the == BoCuc.THE_TU_DAT) && bc.cho[hg][k][0] >= 0;
      if (daTuDat) {
        tam[k] = bc.cho[hg][k].clone();
      } else {
        float[] o = bt.o.get(ten[k]);
        tam[k] = o == null ? new float[] {k == 0 ? .1f : .9f, .5f} : new float[] {(o[0] + o[2]) / 2 / bt.w, (o[1] + o[3]) / 2 / bt.h};
      }
    }
    lopNut.setVisibility(View.GONE);
    phuDe.setVisibility(View.GONE);
    ass.setVisibility(View.GONE);
    sua = new SuaBoCuc(this, bc, tam, dat.chamDoi(), catVungGd(), (cho, doiNut, doiThe) -> {
      if (doiNut) {
        bc.nut = BoCuc.NUT_TU_DAT;
        bc.cho[hg][0] = cho[0];
        bc.cho[hg][1] = cho[1];
        dat.datSo("nutGhim", BoCuc.NUT_TU_DAT);
        dat.p.edit().remove("nutTruocGhim").apply();
      }
      if (doiThe) { bc.the = BoCuc.THE_TU_DAT; bc.cho[hg][2] = cho[2]; }
      boSua();
      luuBoCuc();
      moBang(Bang.NUT);
    }, this::boSua);
    lop.addView(sua, new FrameLayout.LayoutParams(-1, -1));
  }

  private void boSua() {
    if (sua != null) lop.removeView(sua);
    sua = null;
    phuDe.setVisibility(View.VISIBLE);
    ass.setVisibility(View.VISIBLE);
    lopNut.setVisibility(khoa ? View.GONE : View.VISIBLE);
    hienDieuKhien(true);
  }

  void moSuaPhuDe() {
    dongBang();
    hienDieuKhien(false);
    lopNut.setVisibility(View.GONE);
    phuDe.setVisibility(View.GONE);
    ass.setVisibility(View.GONE);
    suaPd = new SuaPhuDe(this, dat, (x1, y1, x2, y2) -> {
      dat.datLe("pdTuX1", x1);
      dat.datLe("pdTuY1", y1);
      dat.datLe("pdTuX2", x2);
      dat.datLe("pdTuY2", y2);
      dat.datSo("pdSongBoCuc", Dat.SONG_TU_CHON);
      boSuaPhuDe();
      phuDe.invalidate();
      moBang(Bang.KIEU_PD);
    }, this::boSuaPhuDe);
    lop.addView(suaPd, new FrameLayout.LayoutParams(-1, -1));
  }

  private void boSuaPhuDe() {
    if (suaPd != null) lop.removeView(suaPd);
    suaPd = null;
    phuDe.setVisibility(View.VISIBLE);
    ass.setVisibility(View.VISIBLE);
    lopNut.setVisibility(khoa ? View.GONE : View.VISIBLE);
    hienDieuKhien(true);
  }

  // ---------- Bảng cài đặt ----------

  void moBang(int muc) {
    hienDieuKhien(false);
    if (caiDat == null) caiDat = new Bang(this, this);
    caiDat.mo(muc);
    kinh();
  }

  void dongBang() { if (caiDat != null) caiDat.dong(); }

  void datMuot(boolean b) { dat.datBat("muot", b); if (sink != null) sink.muot = b; }

  void datTocDo(float v) {
    tocDo = v;
    may.setPlaybackParameters(new PlaybackParameters(v));
    chuTocDo.setText("×" + Truot.viet(v));
    capNhatPhien();
  }

  static String gioChu(long ms) { return gio(ms); }
}
