package dev.n3on.tua;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

/** Trang cài đặt đầy đủ, mở từ trang chính của Tua hoặc từ thông tin ứng dụng của Android. */
public final class CaiDatActivity extends Activity {
  static final String MUC = "muc";
  private Bang bang;
  private LinearLayout khung;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    Dat dat = new Dat(this);
    Ve.datMau(this, dat);
    Khoi.doc(dat);
    getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Ve.NEN));
    bang = new Bang(this, null);
    FrameLayout goc = new FrameLayout(this);
    goc.setFitsSystemWindows(true);
    khung = new LinearLayout(this);
    khung.setOrientation(LinearLayout.VERTICAL);
    // Màn hình rộng thì giữ cột vừa tầm mắt.
    android.util.DisplayMetrics m = getResources().getDisplayMetrics();
    goc.addView(khung, new FrameLayout.LayoutParams(Math.min(m.widthPixels, Math.round(640 * m.density)), -1, Gravity.CENTER_HORIZONTAL));
    setContentView(goc);
    bang.moTrang(khung, b != null ? b.getInt(MUC, Bang.PHAT) : getIntent().getIntExtra(MUC, Bang.PHAT));
  }

  @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt(MUC, bang.muc()); }
  /** Quay lại sau khi duyệt mã trong Jellyfin: vẽ lại trạng thái. */
  @Override protected void onRestart() { super.onRestart(); if (bang.muc() == Bang.JELLY) bang.moTrang(khung, Bang.JELLY); }
  @Override protected void onActivityResult(int q, int r, android.content.Intent i) {
    super.onActivityResult(q, r, i);
    if (q == Bang.CHON_BO && r == RESULT_OK) bang.boPhongToi(i);
    if (q == Bang.CHON_PHONG) bang.phongToi(r == RESULT_OK && i != null ? i.getData() : null);
  }
  @Override public void onBackPressed() { if (!bang.lui()) super.onBackPressed(); }
}
