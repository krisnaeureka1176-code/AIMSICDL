package tech.cakra.monitor;
import javax.crypto.spec.*;
import android.app.*;
import android.os.*;
import android.widget.*;
import android.telephony.*;
import android.net.*;
import java.net.*;
import java.util.*;
import javax.crypto.*;
import android.content.Intent;
public class Monitor extends Service {
 static volatile boolean active;
 static volatile String view="Siap",status="";
 Handler h=new Handler(Looper.getMainLooper());
 volatile String host;String pin,id,prev="";boolean discover;
 boolean gps;
 long last;
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int start){
 if(i==null||active)return START_NOT_STICKY;
 host=i.getStringExtra("ip");pin=i.getStringExtra("pin");gps=i.getBooleanExtra("gps",false);
 id=getSharedPreferences("app",0).getString("id",UUID.randomUUID().toString().substring(0,8));
 getSharedPreferences("app",0).edit().putString("id",id).apply();
 NotificationManager nm=getSystemService(NotificationManager.class);
 nm.createNotificationChannel(new NotificationChannel("monitor","CAKRA",NotificationManager.IMPORTANCE_LOW));
 PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Sensor.class),PendingIntent.FLAG_IMMUTABLE);
 startForeground(17,new Notification.Builder(this,"monitor").setSmallIcon(android.R.drawable.ic_menu_compass).setContentTitle("CAKRA • "+id).setContentText("Pemantauan aktif • ketuk untuk menghentikan di aplikasi").setContentIntent(open).setOngoing(true).build());
 active=true;view="Menunggu laporan modem…";status=pin.isEmpty()?"Standalone":"Mencari PC…";
 if(gps)try{getSystemService(android.location.LocationManager.class).requestLocationUpdates("gps",5000,0,listener);}catch(Exception e){status="GPS tidak tersedia";}
 tick();return START_NOT_STICKY;
 }
 public void onDestroy(){active=false;h.removeCallbacksAndMessages(null);getSystemService(android.location.LocationManager.class).removeUpdates(listener);super.onDestroy();}
 Map<String,ArrayList<Integer>> history=new HashMap<>();
 int learn(String rat,int x){
 if(x>=0||x< -160)return -1;
 ArrayList<Integer> a=history.computeIfAbsent(rat,z->new ArrayList<>());
 int count=0;for(int y:a)if(Math.abs(x-y)<=12)count++;
 int state=a.size()<30?-1:count<5?1:0;
 a.add(x);if(a.size()>120)a.remove(0);return state;
 }
 String num(int n){return n==Integer.MAX_VALUE?"NA":String.valueOf(n);}
 android.location.Location fix;
 android.location.LocationListener listener=new android.location.LocationListener(){
 public void onLocationChanged(android.location.Location l){if(active)fix=l;}
 public void onProviderDisabled(String p){fix=null;}
 public void onProviderEnabled(String p){}
 public void onStatusChanged(String p,int status,Bundle b){}
 };
 String point(){
 if(!gps||fix==null||SystemClock.elapsedRealtime()-fix.getElapsedRealtimeNanos()/1000000>30000)return "NA|NA";
 return String.format(Locale.US,"%.5f|%.5f",fix.getLatitude(),fix.getLongitude());
 }
 void tick(){
 if(!active)return;
 h.postDelayed(this::tick,10000);
 try{getSystemService(TelephonyManager.class).requestCellInfoUpdate(getMainExecutor(),new TelephonyManager.CellInfoCallback(){
 public void onCellInfo(List<CellInfo> list){
 if(!active)return;
 list=new ArrayList<>(list);list.sort((a,b)->Integer.compare(b instanceof CellInfoNr?1:0,a instanceof CellInfoNr?1:0));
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
 String metrics="NA|NA|NA";
 if(c instanceof CellInfoNr){
 CellSignalStrengthNr n=(CellSignalStrengthNr)((CellInfoNr)c).getCellSignalStrength();
 metrics=num(n.getSsRsrp())+"|"+num(n.getSsRsrq())+"|"+num(n.getSsSinr());
 }else if(c instanceof CellInfoLte){
 CellSignalStrengthLte l=((CellInfoLte)c).getCellSignalStrength();
 metrics=num(l.getRsrp())+"|"+num(l.getRsrq())+"|"+num(l.getRssnr());
 }
 boolean down=(prev.equals("LTE")||prev.equals("NR"))&&rat.equals("GSM")&&now-last<90000;
 int state=learn(rat,db);
 view=id+"    "+rat+"    "+power+" dBm\nRSRP / RSRQ / SNR    "+metrics.replace("|"," / ")+"\n"+(down?"P2 • Transisi ke GSM":state==1?"P2 • Perubahan daya":state<0?"Belajar / data terbatas":"Stabil")+"\n"+new Date();
 if(down||state==1)try{getSystemService(Vibrator.class).vibrate(VibrationEffect.createOneShot(350,-1));android.media.RingtoneManager.getRingtone(Monitor.this,android.media.RingtoneManager.getDefaultUri(2)).play();}catch(Exception ignored){}
 prev=rat;last=now;
 if(!pin.isEmpty())send(rat+"|"+power+"|"+(down?1:0)+"|"+id+"|"+point()+"|"+(SystemClock.elapsedRealtime()-now)+"|"+metrics+"|"+state+"|"+System.currentTimeMillis());
 return;
 }
 if(SystemClock.elapsedRealtime()-last>60000)view="Data belum tersedia atau kedaluwarsa. Periksa lokasi dan SIM.";
 }});}catch(Exception e){view=e.toString();}
 }
 void send(String msg){
 new Thread(()->{
 try(DatagramSocket s=new DatagramSocket()){
 ConnectivityManager cm=getSystemService(ConnectivityManager.class);boolean ok=false;
 for(Network n:cm.getAllNetworks()){NetworkCapabilities cap=cm.getNetworkCapabilities(n);if(cap!=null&&cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)){n.bindSocket(s);ok=true;break;}}
 if(!ok)throw new Exception("Wi-Fi belum tersambung");
 s.setSoTimeout(2000);String ip=discover?"":host;
 if(ip.isEmpty()){
 s.setBroadcast(true);byte[] q="CAKRA12?".getBytes();
 s.send(new DatagramPacket(q,q.length,InetAddress.getByName("255.255.255.255"),41761));
 DatagramPacket reply=new DatagramPacket(new byte[32],32);s.receive(reply);
 if(!new String(reply.getData(),0,reply.getLength()).equals("CAKRA12!"))throw new Exception("Respons salah");
 ip=reply.getAddress().getHostAddress();
 }
 byte[] nonce=new byte[12];new java.security.SecureRandom().nextBytes(nonce);
 Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
 cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(android.util.Base64.decode(pin,11),"AES"),new GCMParameterSpec(128,nonce));
 byte[] enc=cipher.doFinal(msg.getBytes());
 byte[] data=java.nio.ByteBuffer.allocate(12+enc.length).put(nonce).put(enc).array();
 s.connect(InetAddress.getByName(ip),41761);
 s.send(new DatagramPacket(data,data.length));
 DatagramPacket ack=new DatagramPacket(new byte[32],32);s.receive(ack);
 Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(android.util.Base64.decode(pin,11),"HmacSHA256"));
 if(ack.getLength()!=32||!java.security.MessageDigest.isEqual(mac.doFinal(data),ack.getData()))throw new Exception("ACK salah");
 host=ip;discover=false;status="Terkirim ke "+ip;
 }catch(Exception e){discover=!discover;status="Mencoba ulang • tanpa konfirmasi PC • cek Wi-Fi, kode dan jam. "+e.getMessage();}
 }).start();
 }
}
