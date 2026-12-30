package tech.cakra.monitor;
import android.app.*;
import android.os.*;
import android.widget.*;
import android.content.Intent;
public class Sensor extends Activity {
 Handler h=new Handler(Looper.getMainLooper());
 LinearLayout p;
 EditText ip,key;
 CheckBox lan;
 Button scan;
 void openScan(){startActivityForResult(new Intent(this,Scan.class),7);}
 public void onRequestPermissionsResult(int request,String[] names,int[] results){
  super.onRequestPermissionsResult(request,names,results);
  if(request==6){
   if(results.length>0&&results[0]==0)openScan();
   else Toast.makeText(this,"Untuk memindai, izinkan kamera atau gunakan kode manual.",1).show();
  }
 }
 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request==7&&result==RESULT_OK&&data!=null){
   lan.setChecked(true);ip.setText(data.getStringExtra("ip"));key.setText(data.getStringExtra("key"));
   Toast.makeText(this,"QR terbaca. Periksa alamat PC lalu tekan Mulai.",1).show();
  }
 }
 TextView label(String s,int size){
 TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xff69e3cc);t.setPadding(0,24,0,24);p.addView(t);return t;}
 public void onCreate(Bundle b){
 super.onCreate(b);p=new LinearLayout(this);p.setOrientation(1);p.setPadding(36,45,36,36);p.setBackgroundColor(0xff102030);
 ScrollView sc=new ScrollView(this);sc.addView(p);setContentView(sc);
 label("CAKRA   /   4G + 5G    1.2.1",23);
 lan=new CheckBox(this);lan.setText("Hubungkan ke PC • Distributed / Hybrid");p.addView(lan);
 scan=new Button(this);scan.setText("Pindai QR Command Centre");p.addView(scan);
 scan.setOnClickListener(v->{
 if(checkSelfPermission("android.permission.CAMERA")==0)openScan();
 else requestPermissions(new String[]{"android.permission.CAMERA"},6);
 });
 ip=new EditText(this);key=new EditText(this);
 ip.setHint("IPv4 PC • kosong untuk otomatis");key.setHint("Kode sesi • otomatis dari QR");key.setInputType(129);
 p.addView(ip);p.addView(key);
 CheckBox gps=new CheckBox(this);gps.setText("Bagikan GPS ke PC selama sesi");p.addView(gps);
 Button start=new Button(this);p.addView(start);
 TextView display=label("",18),link=label("",15);
 label("Tanpa PC, analisis berjalan di HP. Aktifkan lokasi presisi. Pemantauan tetap aktif setelah layar mati sampai Anda menekan Hentikan atau sistem menghentikan layanan.",14);
 Intent in=new Intent(this,Monitor.class);
 start.setOnClickListener(v->{
 if(Monitor.active){stopService(in);return;}
 if(checkSelfPermission("android.permission.ACCESS_FINE_LOCATION")!=0){
 requestPermissions(new String[]{"android.permission.ACCESS_COARSE_LOCATION","android.permission.ACCESS_FINE_LOCATION"},1);return;}
 String pin=lan.isChecked()?key.getText().toString().trim():"",host=ip.getText().toString().trim();
 if(lan.isChecked()&&(!pin.matches("[A-Za-z0-9_-]{22}")||!host.matches("[0-9.]*"))){Toast.makeText(this,"Periksa kode sesi dan IPv4",1).show();return;}
 startForegroundService(in.putExtra("pin",pin).putExtra("ip",host).putExtra("gps",lan.isChecked()&&gps.isChecked()));
 });
 h.post(new Runnable(){public void run(){
 boolean a=Monitor.active;
 scan.setVisibility(a?8:0);start.setText(a?"Hentikan":"Mulai");lan.setEnabled(!a);
 for(android.view.View v:new android.view.View[]{ip,key,gps})v.setVisibility(lan.isChecked()&&!a?0:8);
 display.setText(a?Monitor.view:"Siap • tekan Mulai");link.setText(a?Monitor.status:"");h.postDelayed(this,500);
 }});
 if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
 }
 protected void onDestroy(){h.removeCallbacksAndMessages(null);super.onDestroy();}
}
