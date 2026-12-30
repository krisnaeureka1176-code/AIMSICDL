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
 Button scan,start;
 CheckBox restart;
 boolean joining;
 void toast(String s){Toast.makeText(this,s,1).show();}
 void paired(String secret,String host){
 joining=false;start.setEnabled(true);
 if(secret==null){toast("Pairing gagal. Periksa PIN, Wi-Fi dan dialog PC.");return;}
 key.setText(secret);ip.setText(host);start.performClick();
 }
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
 label("CAKRA   /   4G + 5G    1.2.3",23);
 lan=new CheckBox(this);lan.setText("Hubungkan ke PC • Distributed / Hybrid");p.addView(lan);
 scan=new Button(this);scan.setText("Pindai QR Command Centre");p.addView(scan);
 scan.setOnClickListener(v->{
 if(checkSelfPermission("android.permission.CAMERA")==0)openScan();
 else requestPermissions(new String[]{"android.permission.CAMERA"},6);
 });
 ip=new EditText(this);key=new EditText(this);
 ip.setHint("IPv4 PC • kosong untuk otomatis");key.setHint("PIN 6 digit atau pindai QR");key.setInputType(129);key.setSaveEnabled(false);key.setSelectAllOnFocus(true);
 p.addView(ip);p.addView(key);
 CheckBox gps=new CheckBox(this);gps.setText("Bagikan GPS ke PC selama sesi");p.addView(gps);
 restart=new CheckBox(this);restart.setText("Sambungkan otomatis setelah HP menyala • perlu izin lokasi sepanjang waktu. Berbagi GPS tidak dilanjutkan.");p.addView(restart);
 Button forget=new Button(this);forget.setText("Lupakan pasangan");p.addView(forget);
 forget.setOnClickListener(v->{Boot.prefs(this).edit().clear().commit();key.setText("");ip.setText("");lan.setChecked(false);restart.setChecked(false);toast("Pasangan dihapus dari HP");});
 try{String saved=Boot.load(this);if(!saved.isEmpty()){lan.setChecked(true);key.setText(saved);ip.setText(Boot.prefs(this).getString("ip",""));restart.setChecked(Boot.prefs(this).getBoolean("restart",false));}}catch(Exception ex){toast("Pasangkan ulang perangkat");}
 start=new Button(this);p.addView(start);
 TextView display=label("",18),link=label("",15);
 label("Tanpa PC, analisis berjalan di HP. Aktifkan lokasi presisi. Pemantauan tetap aktif setelah layar mati sampai Anda menekan Hentikan atau sistem menghentikan layanan.",14);
 Intent in=new Intent(this,Monitor.class);
 start.setOnClickListener(v->{
 if(Monitor.active){Boot.prefs(this).edit().putBoolean("running",false).commit();stopService(in);return;}
 if(checkSelfPermission("android.permission.ACCESS_FINE_LOCATION")!=0){
 requestPermissions(new String[]{"android.permission.ACCESS_COARSE_LOCATION","android.permission.ACCESS_FINE_LOCATION"},1);return;}
 String pin=lan.isChecked()?key.getText().toString().trim():"",host=ip.getText().toString().trim();
 if(lan.isChecked()){
 if(restart.isChecked()&&checkSelfPermission("android.permission.ACCESS_BACKGROUND_LOCATION")!=0){
 new AlertDialog.Builder(this).setTitle("Mulai otomatis setelah restart").setMessage("Android memerlukan izin lokasi sepanjang waktu untuk memulai pemantauan sel setelah boot. Pilih Izin > Lokasi > Izinkan sepanjang waktu, lalu kembali dan tekan Mulai. GPS tetap nonaktif setelah boot.").setPositiveButton("Pengaturan",(d,w)->startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())))).setNegativeButton("Batal",null).show();return;}
 if(!host.matches("[0-9.]*")){toast("Periksa IPv4");return;}
 if(pin.matches("[0-9]{6}")){joining=true;start.setEnabled(false);Pin.join(this,host,pin);return;}
 if(!pin.matches("[A-Za-z0-9_-]{22}")){toast("Pindai QR atau masukkan PIN 6 digit");return;}
 try{Boot.save(this,pin,host,restart.isChecked());}catch(Exception ex){toast("Penyimpanan kunci gagal");return;}
 }else Boot.prefs(this).edit().putBoolean("running",false).commit();
 startForegroundService(in.putExtra("pin",pin).putExtra("ip",host).putExtra("gps",lan.isChecked()&&gps.isChecked()));
 });
 h.post(new Runnable(){public void run(){
 boolean a=Monitor.active;
 scan.setVisibility(a||joining?8:0);start.setText(a?"Hentikan":joining?"Menghubungkan…":"Mulai");lan.setEnabled(!a&&!joining);
 forget.setVisibility(!a&&!joining&&Boot.prefs(Sensor.this).contains("body")?0:8);
 for(android.view.View v:new android.view.View[]{ip,key,gps,restart})v.setVisibility(lan.isChecked()&&!a&&!joining?0:8);
 display.setText(a?Monitor.view:"Siap • tekan Mulai");link.setText(a?Monitor.status:"");h.postDelayed(this,500);
 }});
 if(b==null&&!Monitor.active&&lan.isChecked()&&Boot.prefs(this).getBoolean("running",false)&&checkSelfPermission("android.permission.ACCESS_FINE_LOCATION")==0&&(!restart.isChecked()||checkSelfPermission("android.permission.ACCESS_BACKGROUND_LOCATION")==0))start.performClick();
 if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
 }
 protected void onDestroy(){h.removeCallbacksAndMessages(null);super.onDestroy();}
}
