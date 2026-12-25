package dev.n3on.tua;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Các ảnh giữ riêng trong Tua. */
public final class AnhActivity extends Activity {
  private final List<File> ds = new ArrayList<>();
  private final BaseAdapter bo = new BaseAdapter() {
    @Override public int getCount() { return ds.size(); }
    @Override public Object getItem(int i) { return ds.get(i); }
    @Override public long getItemId(int i) { return i; }
    @Override public View getView(int i, View v, ViewGroup p) {
      ImageView a = v instanceof ImageView ? (ImageView) v : new ImageView(AnhActivity.this);
      a.setScaleType(ImageView.ScaleType.CENTER_CROP);
      a.setLayoutParams(new GridView.LayoutParams(-1, (int) (100 * d)));
      BitmapFactory.Options o = new BitmapFactory.Options();
      o.inSampleSize = 4;
      a.setImageBitmap(BitmapFactory.decodeFile(ds.get(i).getPath(), o));
      a.setContentDescription("Ảnh " + (i + 1));
      return a;
    }
  };
  private float d;
  private FrameLayout goc;
  private View to;
  private TextView trong;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false);
    Ve.datMau(this, new Dat(this));
    getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Ve.NEN));
    d = getResources().getDisplayMetrics().density;
    goc = new FrameLayout(this);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setFitsSystemWindows(true);
    TextView t = Truot.chu(this, "Ảnh riêng trong Lướt", 22, Color.WHITE, true);
    t.setPadding((int) (16 * d), (int) (16 * d), 0, (int) (12 * d));
    l.addView(t);
    trong = Truot.chu(this, "Chưa có ảnh nào", 15, 0x99FFFFFF, false);
    trong.setPadding((int) (16 * d), 0, 0, 0);
    l.addView(trong);
    GridView g = new GridView(this);
    g.setNumColumns(GridView.AUTO_FIT);
    g.setColumnWidth((int) (150 * d));
    g.setHorizontalSpacing((int) (3 * d));
    g.setVerticalSpacing((int) (3 * d));
    g.setAdapter(bo);
    g.setOnItemClickListener((p, v, i, id) -> xem(ds.get(i)));
    l.addView(g, new LinearLayout.LayoutParams(-1, 0, 1));
    goc.addView(l);
    setContentView(goc);
    doc();
  }

  private void doc() {
    File[] f = Anh.thuMuc(this).listFiles();
    ds.clear();
    if (f != null) { Arrays.sort(f, (x, y) -> y.getName().compareTo(x.getName())); ds.addAll(Arrays.asList(f)); }
    trong.setVisibility(ds.isEmpty() ? View.VISIBLE : View.GONE);
    bo.notifyDataSetChanged();
  }

  private void xem(File f) {
    FrameLayout k = new FrameLayout(this);
    k.setBackgroundColor(Color.BLACK);
    k.setClickable(true);
    ImageView a = new ImageView(this);
    a.setImageBitmap(BitmapFactory.decodeFile(f.getPath()));
    a.setOnClickListener(v -> dong());
    k.addView(a, new FrameLayout.LayoutParams(-1, -1));
    LinearLayout h = new LinearLayout(this);
    h.setGravity(Gravity.CENTER);
    h.addView(vien("Chép ra thư viện ảnh", () -> {
      try { Anh.dua(this, f); Toast.makeText(this, "Đã chép ra thư viện ảnh", Toast.LENGTH_SHORT).show(); }
      catch (java.io.IOException e) { Toast.makeText(this, "Không chép được", Toast.LENGTH_SHORT).show(); }
    }));
    h.addView(vien("Xoá", () -> new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Xoá ảnh này?")
        .setMessage("Không khôi phục lại được.").setPositiveButton("Xoá", (x, w) -> { if (f.delete()) { dong(); doc(); } })
        .setNegativeButton("Huỷ", null).show()));
    FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
    p.bottomMargin = (int) (40 * d);
    k.addView(h, p);
    to = k;
    goc.addView(k, new FrameLayout.LayoutParams(-1, -1));
  }

  private TextView vien(String s, Runnable r) {
    TextView t = Truot.chu(this, s, 14, Color.WHITE, true);
    t.setGravity(Gravity.CENTER);
    t.setPadding((int) (18 * d), 0, (int) (18 * d), 0);
    t.setBackground(Ve.bam(Ve.MAT2, 14 * d));
    t.setOnClickListener(v -> r.run());
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, (int) (42 * d));
    p.setMargins((int) (6 * d), 0, (int) (6 * d), 0);
    t.setLayoutParams(p);
    return t;
  }

  private void dong() { if (to != null) goc.removeView(to); to = null; }
  @Override public void onBackPressed() { if (to != null) dong(); else super.onBackPressed(); }
}
