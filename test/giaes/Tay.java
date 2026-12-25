import android.os.SystemClock;import android.view.*;import java.lang.reflect.*;
/** Tay x0 y dx ms [dx ms ...] : cham, nhich nhanh 90px qua nguong, roi keo deu; cac doan noi nhau. */
public class Tay{
 static Object g;static Method m;static long d;
 static void gui(int a,float x,float y)throws Exception{MotionEvent e=MotionEvent.obtain(d,SystemClock.uptimeMillis(),a,x,y,1f,1f,0,1f,1f,0,0);e.setSource(InputDevice.SOURCE_TOUCHSCREEN);m.invoke(g,e,0);e.recycle();}
 public static void main(String[] s)throws Exception{Class<?> c=Class.forName("android.hardware.input.InputManagerGlobal");g=c.getMethod("getInstance").invoke(null);m=c.getMethod("injectInputEvent",InputEvent.class,int.class);
  float x=Float.parseFloat(s[0]),y=Float.parseFloat(s[1]);d=SystemClock.uptimeMillis();gui(0,x,y);
  if(!"giu".equals(System.getenv("KIEU"))){float h=Float.parseFloat(s[2])<0?-1:1;for(int i=0;i<6;i++){Thread.sleep(8);x+=h*15;gui(2,x,y);}}
  for(int k=2;k+1<s.length;k+=2){float dx=Float.parseFloat(s[k]);long t=Long.parseLong(s[k+1]),b=SystemClock.uptimeMillis(),n;float x0=x;while((n=SystemClock.uptimeMillis()-b)<t){Thread.sleep(8);x=x0+dx*Math.min(1f,n/(float)t);if(dx!=0)gui(2,x,y);}x=x0+dx;}
  gui(1,x,y);System.exit(0);}
}
