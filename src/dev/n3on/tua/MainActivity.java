package dev.n3on.tua;

import android.app.Activity;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.Intent;
import android.database.Cursor;
import android.icu.text.RuleBasedCollator;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/** Trang chính: mở video hoặc cả thư mục, cài đặt, nối Jellyfin. */
public final class MainActivity extends Activity {
  private float d;
  private LinearLayout l;

  private int dp(float v) { return Math.round(v * d); }

  private TextView chu(String s, float sp, int mau, int dam, int tren) {
    TextView t = Ve.chu(this, s, sp, mau, dam);
    t.setLineSpacing(0, 1.25f);
    t.setPadding(0, dp(tren), 0, 0);
    l.addView(t);
    return t;
  }

  /** Ô lớn để mở video. */
  private void o(LinearLayout cha, int icon, String s, boolean chinh, Runnable r) {
    LinearLayout h = new LinearLayout(this);
    h.setOrientation(LinearLayout.VERTICAL);
    h.setPadding(dp(18), dp(18), dp(18), dp(18));
    h.setBackground(Ve.bam(chinh ? Ve.NHAN : Ve.MAT, 22 * d));
    h.addView(Ve.hinh(this, icon, chinh ? Ve.MUC : Ve.NHAN), new LinearLayout.LayoutParams(dp(30), dp(30)));
    h.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
    h.addView(Ve.chu(this, s, 17, chinh ? Ve.MUC : Ve.CHU, 2));
    h.setOnClickListener(v -> r.run());
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(128), 1);
    if (cha.getChildCount() > 0) p.leftMargin = dp(12);
    cha.addView(h, p);
  }

  private void dong(int icon, String s, String phu, Runnable r) {
    LinearLayout h = new LinearLayout(this);
    h.setGravity(Gravity.CENTER_VERTICAL);
    h.setPadding(dp(12), dp(14), dp(8), dp(14));
    h.setBackground(Ve.bam(0, 16 * d));
    h.addView(Ve.hinh(this, icon, r == null ? Ve.MO : Ve.NHAN), new LinearLayout.LayoutParams(dp(24), dp(24)));
    LinearLayout t = new LinearLayout(this);
    t.setOrientation(LinearLayout.VERTICAL);
    t.setPadding(dp(16), 0, dp(8), 0);
    t.addView(Ve.chu(this, s, 15.5f, Ve.CHU, 1));
    if (phu != null) {
      TextView g = Ve.chu(this, phu, 13, Ve.MO, 0);
      g.setLineSpacing(0, 1.2f);
      g.setPadding(0, dp(4), 0, 0);
      t.addView(g);
    }
    h.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    if (r != null) {
      h.addView(Ve.hinh(this, R.drawable.i_phai, Ve.MO), new LinearLayout.LayoutParams(dp(20), dp(20)));
      h.setOnClickListener(v -> r.run());
    }
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(-dp(12), 0, -dp(12), 0);
    l.addView(h, p);
  }

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    d = getResources().getDisplayMetrics().density;
    ScrollView s = new ScrollView(this);
    s.setFillViewport(true);
    s.setVerticalScrollBarEnabled(false);
    s.setFitsSystemWindows(true);
    l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    int le = Math.max((int) (24 * d), (getResources().getDisplayMetrics().widthPixels - (int) (560 * d)) / 2), p = (int) (28 * d);
    l.setPadding(le, p, le, p);
    s.addView(l);
    setContentView(s);
  }

  @Override protected void onResume() { super.onResume(); ve(); }

  private void ve() {
    Ve.datMau(this, new Dat(this));
    getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Ve.NEN));
    l.removeAllViews();
    LinearLayout h = new LinearLayout(this);
    h.setGravity(Gravity.CENTER_VERTICAL);
    LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(dp(40), dp(34));
    pl.rightMargin = dp(12);
    h.addView(Ve.hinh(this, R.drawable.i_logo, Ve.NHAN), pl);
    h.addView(Ve.chu(this, getString(R.string.app), 36, Ve.CHU, 2), new LinearLayout.LayoutParams(0, -2, 1));
    h.addView(Ve.nut(this, R.drawable.i_caidat, 25, "Cài đặt", v -> startActivity(new Intent(this, CaiDatActivity.class))), new LinearLayout.LayoutParams(dp(48), dp(48)));
    l.addView(h);
    chu("Kéo tới đâu, hình tới đó.", 15, Ve.MO, 0, 6);
    LinearLayout o = new LinearLayout(this);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(28), 0, dp(18));
    l.addView(o, p);
    o(o, R.drawable.i_video, "Mở video", true, () -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE).setType("video/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), 1));
    o(o, R.drawable.i_thumuc, "Mở thư mục", false, () -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), 2));

    if (PhatActivity.hienTai != null) dong(R.drawable.i_phat, "Trở lại video đang phát", null, () -> startActivity(new Intent(this, VeActivity.class)));
    Jelly j = new Jelly(this);
    dong(R.drawable.i_may, "Jellyfin", j.daNoi() ? "Đã nối với tài khoản " + j.ten() : "Nối một lần để nhận cả danh sách phát",
        () -> startActivity(new Intent(this, CaiDatActivity.class).putExtra(CaiDatActivity.MUC, Bang.JELLY)));
    dong(R.drawable.i_anh, "Ảnh riêng", "Chụp từ video, chỉ xem trong Lướt", () -> startActivity(new Intent(this, AnhActivity.class)));

    chu("Thao tác khi xem", 17, Ve.CHU, 2, 30);
    dong(R.drawable.i_keo, "Kéo ngang để tua", "Hình chạy theo ngón tay, dừng đúng khung", null);
    dong(R.drawable.i_nhanh, "Giữ để tăng tốc", "Đang giữ thì trượt ngang để đổi mức", null);
    dong(R.drawable.i_cham, "Chạm đôi", "Hai bên để tua, ở giữa để dừng", null);
    dong(R.drawable.i_sang, "Vuốt dọc", "Bên trái là độ sáng, bên phải là âm lượng", null);
  }

  @Override protected void onActivityResult(int q, int r, Intent i) {
    super.onActivityResult(q, r, i);
    if (r != RESULT_OK || i == null) return;
    List<Uri> ds = new ArrayList<>();
    ClipData cd = i.getClipData();
    if (cd != null) for (int k = 0; k < cd.getItemCount(); k++) ds.add(cd.getItemAt(k).getUri());
    else if (i.getData() != null) ds.add(i.getData());
    if (ds.isEmpty()) return;
    new Thread(() -> {
      List<Muc> m = q == 2 ? thuMuc(ds.get(0)) : new ArrayList<>();
      if (q == 1) for (Uri u : ds) {
        Muc x = new Muc(u, null);
        CungThuMuc.docTep(this, x);
        if (x.ten == null) x.ten = String.valueOf(u.getLastPathSegment());
        m.add(x);
      }
      RuleBasedCollator so = CungThuMuc.thuTu();
      m.sort((x, y) -> so.compare(x.ten, y.ten));
      runOnUiThread(() -> phat(m));
    }).start();
  }

  private void phat(List<Muc> m) {
    if (m.isEmpty()) { Toast.makeText(this, "Thư mục này không có video", Toast.LENGTH_SHORT).show(); return; }
    PhatActivity.dsCho = m;
    startActivity(new Intent(Intent.ACTION_VIEW, m.get(0).uri, this, PhatActivity.class)
        .putExtra("dsCho", true).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
  }

  private List<Muc> thuMuc(Uri cay) {
    List<Muc> m = new ArrayList<>();
    ContentResolver r = getContentResolver();
    Uri con = DocumentsContract.buildChildDocumentsUriUsingTree(cay, DocumentsContract.getTreeDocumentId(cay));
    try (Cursor c = r.query(con, new String[] {DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE}, null, null, null)) {
      while (c != null && c.moveToNext()) if (String.valueOf(c.getString(2)).startsWith("video/")) {
        Muc x = new Muc(DocumentsContract.buildDocumentUriUsingTree(cay, c.getString(0)), c.getString(1));
        x.datTep(x.ten, c.getLong(3));
        m.add(x);
      }
    } catch (RuntimeException e) { android.util.Log.w("Tua", "thu muc: " + e.getClass().getSimpleName()); }
    return m;
  }
}
