package dev.n3on.tua;
public class ThuTanSo { 
 static int sai;
 static void ss(String t, float a, float b){ if (Math.abs(a-b)>.02f*Math.max(1,b)/ (b>1?20:1)) {sai++; System.out.println("SAI "+t+" "+a+" vs "+b);} }
 static float[] do_(double fps, boolean mkv, int rot, boolean vfr){ NhatHinh n=new NhatHinh(); java.util.Random r=new java.util.Random(1); double t=0; for(int i=0;i<160;i++){ if(rot>0&&i%rot==0) {t+=1e6/fps;} long us=(long)t; if(mkv) us=Math.round(t/1000)*1000; n.vao(us); t+=vfr? 1e6/fps*(.5+r.nextDouble()) : 1e6/fps;} return n.doKhung(); }
 public static void main(String[] a){
  float[] hz={60,90,120,144}; ss("24",TanSo.hop(hz,24),120); ss("23.976",TanSo.hop(hz,23.976f),120); ss("30",TanSo.hop(hz,29.97f),60); ss("60",TanSo.hop(hz,59.94f),60); ss("25",TanSo.hop(hz,25),0); ss("24tren24",TanSo.hop(new float[]{24,48,60,120},23.976f),24); ss("48",TanSo.hop(new float[]{48,60,120},24),48);
  double[] f={24000/1001.,24,25,30000/1001.,30,50,60000/1001.,60};
  for(double x:f) for(boolean m:new boolean[]{false,true}) for(int rot:new int[]{0,30}) { float[] k=do_(x,m,rot,false); if(k==null||k[1]!=1||Math.abs(k[0]-x)>.004){sai++;System.out.println("SAI "+x+" mkv "+m+" rot "+rot+" -> "+(k==null?"null":k[0]+","+k[1]));} }
  float[] v=do_(30,false,0,true); if(v[1]!=0){sai++;System.out.println("SAI vfr");}
  NhatHinh n=new NhatHinh(); double t=0; float cao=0; for(int[] d:new int[][]{{24,120},{60,120},{30,200}}) for(int i=0;i<d[1];i++){ n.vao((long)t); t+=1e6/d[0]; float[] k=n.doKhung(); if(k!=null) cao=Math.max(cao,k[2]); }
  ss("24-60-30",cao,60);
  n=new NhatHinh(); java.util.Random r=new java.util.Random(3); t=0; cao=0; for(int i=0;i<400;i++){ n.vao((long)t); t+=1e6/30+(r.nextDouble()-.5)*12000; float[] k=n.doKhung(); if(k!=null) cao=Math.max(cao,k[2]); }
  if(cao<29.9f||cao>48.1f){sai++;System.out.println("SAI lac "+cao);} else System.out.println("30 fps lac 6 ms -> "+cao);
  // Thứ tự giải mã I P B B B (kim tự tháp), đoạn 24 rồi 60 rồi 30
  n=new NhatHinh(); cao=0; java.util.ArrayList<Long> ds=new java.util.ArrayList<>(); t=0; for(int[] d:new int[][]{{24,160},{60,160},{30,240}}) for(int i=0;i<d[1];i++){ ds.add((long)t); t+=1e6/d[0]; }
  for(int i=0;i+8<=ds.size();i+=8) for(int j:new int[]{7,3,1,0,2,5,4,6}) { n.vao(ds.get(i+j)); float[] k=n.doKhung(); if(k!=null) cao=Math.max(cao,k[2]); }
  ss("24-60-30 co khung B",cao,60); ss("cuoi 30",n.doKhung()[0],30);
  n.videoMoi(); if(n.doKhung()!=null){sai++;System.out.println("SAI video moi con khung cu");}
  System.out.println("ThuTanSo sai "+sai); } }
