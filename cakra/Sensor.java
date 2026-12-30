package tech.cakra.monitor;
import android.app.*;
import android.os.*;
import android.widget.*;
import android.telephony.*;
import android.net.*;
import java.net.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;
public class Sensor extends Activity {
 Handler h=new Handler(Looper.getMainLooper());
 EditText ip,key;
 TextView display,link;
 boolean active;
 String prev="";
 long last;
 TextView label(String s,int size){
 TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xff69e3cc);t.setPadding(0,20,0,20);return t;}
 public void onCreate(Bundle b){
 super.onCreate(b);
 LinearLayout p=new LinearLayout(this);p.setOrientation(1);p.setPadding(40,50,40,40);p.setBackgroundColor(0xff102030);
 ScrollView sc=new ScrollView(this);sc.addView(p);setContentView(sc);
 p.addView(label("CAKRA   /   SENSOR    1.1",22));
 p.addView(ip=new EditText(this));ip.setHint("IPv4 PC • kosong untuk lokal");
 p.addView(key=new EditText(this));key.setHint("Kode sesi Windows");key.setInputType(129);
 gps=new CheckBox(this);gps.setText("Bagikan GPS ke PC melalui LAN tanpa enkripsi (opsional)");p.addView(gps);
 Button start=new Button(this);start.setText("Mulai / hentikan");p.addView(start);
 p.addView(display=label("Aktifkan lokasi dan izinkan lokasi presisi. Pemantauan berhenti saat aplikasi ditinggalkan.",17));
 p.addView(link=label("Wi-Fi lokal • UDP 41761",14));
 start.setOnClickListener(v->{
 if(active){stop();return;}
 if(checkSelfPermission("android.permission.ACCESS_FINE_LOCATION")!=0){
 requestPermissions(new String[]{"android.permission.ACCESS_COARSE_LOCATION","android.permission.ACCESS_FINE_LOCATION"},1);return;}
 if(gps.isChecked())try{
 getSystemService(android.location.LocationManager.class).requestLocationUpdates("gps",5000,0,listener);
 }catch(Exception e){link.setText("GPS gagal");return;}
 gps.setEnabled(false);active=true;prev="";last=0;getWindow().addFlags(128);tick();
 });
 }
 CheckBox gps;
 android.location.Location fix;
 android.location.LocationListener listener=new android.location.LocationListener(){
 public void onLocationChanged(android.location.Location l){if(active)fix=l;}
 public void onProviderDisabled(String p){fix=null;}
 public void onProviderEnabled(String p){}
 public void onStatusChanged(String p,int status,Bundle b){}
 };
 String point(){
 if(!gps.isChecked()||fix==null||SystemClock.elapsedRealtime()-fix.getElapsedRealtimeNanos()/1000000>30000)return "NA|NA";
 return String.format(Locale.US,"%.5f|%.5f",fix.getLatitude(),fix.getLongitude());
 }
 void stop(){active=false;
 if(gps!=null){gps.setEnabled(true);fix=null;getSystemService(android.location.LocationManager.class).removeUpdates(listener);}h.removeCallbacksAndMessages(null);getWindow().clearFlags(128);link.setText("Berhenti");}
 protected void onPause(){super.onPause();stop();}
 void tick(){
 if(!active)return;
 h.postDelayed(this::tick,10000);
 display.setText("Menunggu data sel terbaru…");
 try{getSystemService(TelephonyManager.class).requestCellInfoUpdate(getMainExecutor(),new TelephonyManager.CellInfoCallback(){
 public void onCellInfo(List<CellInfo> list){
 if(!active)return;
 for(CellInfo c:list)if(c.isRegistered()){
 long now=c.getTimeStamp()/1000000;
 if(now<=last||SystemClock.elapsedRealtime()-now>60000)continue;
 String rat=c instanceof CellInfoLte?"LTE":c instanceof CellInfoNr?"NR":c instanceof CellInfoGsm?"GSM":c instanceof CellInfoWcdma?"UMTS":"OTHER";
 int db=Build.VERSION.SDK_INT>=30?c.getCellSignalStrength().getDbm():
 c instanceof CellInfoLte?((CellInfoLte)c).getCellSignalStrength().getDbm():
 c instanceof CellInfoGsm?((CellInfoGsm)c).getCellSignalStrength().getDbm():
 c instanceof CellInfoNr?((CellInfoNr)c).getCellSignalStrength().getDbm():
 c instanceof CellInfoWcdma?((CellInfoWcdma)c).getCellSignalStrength().getDbm():0;
 String power=db>=-160&&db<0?""+db:"NA";
 boolean warn=(prev.equals("LTE")||prev.equals("NR"))&&rat.equals("GSM")&&now-last<90000;
 display.setText(rat+"    "+power+" dBm\n"+(warn?"Periksa perpindahan ke 2G":"Sampel diterima")+"\n"+new Date());
 if(warn)try{android.media.RingtoneManager.getRingtone(Sensor.this,android.media.RingtoneManager.getDefaultUri(2)).play();}catch(Exception ignored){}
 prev=rat;last=now;
 send(rat+"|"+power+"|"+(warn?1:0)+"|"+UUID.randomUUID()+"|"+point()+"|"+(SystemClock.elapsedRealtime()-now));return;
 }
 display.setText("Belum ada sampel baru. Periksa lokasi dan SIM.");
 }});}catch(Exception e){display.setText(e.toString());}
 }
 void send(String msg){
 String host=ip.getText().toString().trim(),pin=key.getText().toString().trim();
 if(host.isEmpty()){link.setText("Lokal");return;}
 new Thread(()->{
 try(DatagramSocket s=new DatagramSocket()){
 if(!host.matches("[0-9.]+")||pin.length()!=12)throw new Exception("Periksa IPv4 dan kode 12 digit");
 ConnectivityManager cm=getSystemService(ConnectivityManager.class);boolean ok=false;
 for(Network n:cm.getAllNetworks()){NetworkCapabilities cap=cm.getNetworkCapabilities(n);if(cap!=null&&cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)){n.bindSocket(s);ok=true;break;}}
 if(!ok)throw new Exception("Wi-Fi belum tersambung");
 Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(pin.getBytes(),"HmacSHA256"));
 byte[] data=(msg+"|"+android.util.Base64.encodeToString(mac.doFinal(msg.getBytes()),2)).getBytes();
 s.send(new DatagramPacket(data,data.length,InetAddress.getByName(host),41761));
 h.post(()->{if(active)link.setText("Dikirim • cek penerimaan di PC");});
 }catch(Exception e){h.post(()->{if(active)link.setText(e.getMessage());});}
 }).start();
 }
}
