package tech.cakra.monitor;
import android.app.Activity;
import android.content.Intent;
import android.hardware.Camera;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

public class Scan extends Activity implements SurfaceHolder.Callback {
 Camera camera;
 SurfaceView surface;
 TextView hint;
 boolean resumed,done;
 public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  LinearLayout p=new LinearLayout(this);p.setOrientation(1);
  hint=new TextView(this);hint.setPadding(25,32,25,32);hint.setTextSize(18);
  hint.setText("Arahkan kamera ke QR CAKRA pada PC Anda. Pastikan seluruh kotak terlihat.");
  p.addView(hint);surface=new SurfaceView(this);surface.getHolder().addCallback(this);
  p.addView(surface,new LinearLayout.LayoutParams(-1,0,1));
  Button cancel=new Button(this);cancel.setText("Batal");cancel.setOnClickListener(v->finish());p.addView(cancel);setContentView(p);
 }
 protected void onResume(){super.onResume();resumed=true;open();}
 protected void onPause(){resumed=false;closeCamera();super.onPause();}
 public void surfaceCreated(SurfaceHolder holder){open();}
 public void surfaceChanged(SurfaceHolder h,int format,int w,int height){}
 public void surfaceDestroyed(SurfaceHolder holder){closeCamera();}
 void closeCamera(){
  if(camera!=null){Camera c=camera;camera=null;try{c.setPreviewCallback(null);c.stopPreview();}finally{c.release();}}
 }
 void open(){
  if(!resumed||camera!=null||!surface.getHolder().getSurface().isValid())return;
  try{
   camera=Camera.open();Camera.Parameters p=camera.getParameters();
   Camera.Size best=null;
   for(Camera.Size s:p.getSupportedPreviewSizes())if(s.width<=1280&&(best==null||s.width>best.width))best=s;
   if(best!=null)p.setPreviewSize(best.width,best.height);
   if(p.getSupportedFocusModes().contains("continuous-picture"))p.setFocusMode("continuous-picture");
   p.setPreviewFormat(android.graphics.ImageFormat.NV21);
   camera.setParameters(p);camera.setDisplayOrientation(90);camera.setPreviewDisplay(surface.getHolder());
   Camera.Size size=camera.getParameters().getPreviewSize();
   camera.startPreview();
   camera.setOneShotPreviewCallback(new Camera.PreviewCallback(){
    public void onPreviewFrame(byte[] data,Camera c){
     if(c!=camera||done)return;
     try{
      String[] result=Pair.read(data,size.width,size.height);
      if(result!=null){
       done=true;
       setResult(RESULT_OK,new Intent().putExtra("ip",result[1]).putExtra("key",result[2]));finish();return;
      }
      hint.setText("QR tidak dikenali. Gunakan QR dari Command Centre CAKRA V1.2.1.");
     }catch(Exception ignored){}
     surface.postDelayed(()->{if(c==camera&&!done)c.setOneShotPreviewCallback(this);},180);
    }
   });
  }catch(Exception e){Toast.makeText(this,"Kamera tidak tersedia. Coba lagi atau gunakan kode manual.",1).show();finish();}
 }
}
