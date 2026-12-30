package tech.cakra.monitor;
import android.app.AlertDialog;
import android.net.*;
import java.net.*;
import java.io.*;
import java.security.*;
import java.security.cert.*;
import java.util.concurrent.*;
import javax.net.ssl.*;

final class Pin {
 static void join(Sensor a,String host,String digits){
  new Thread(()->{
   try{
    ConnectivityManager cm=a.getSystemService(ConnectivityManager.class);Network wifi=null;
    for(Network n:cm.getAllNetworks()){NetworkCapabilities cap=cm.getNetworkCapabilities(n);if(cap!=null&&cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)){wifi=n;break;}}
    if(wifi==null)throw new IOException();
    String ip=host;
    if(ip.isEmpty())try(DatagramSocket d=new DatagramSocket()){
     wifi.bindSocket(d);d.setBroadcast(true);d.setSoTimeout(3000);
     d.send(new DatagramPacket("CAKRA12?".getBytes(),8,InetAddress.getByName("255.255.255.255"),41761));
     DatagramPacket r=new DatagramPacket(new byte[16],16);d.receive(r);
     if(!"CAKRA12!".equals(new String(r.getData(),0,r.getLength())))throw new IOException();
     ip=r.getAddress().getHostAddress();
    }
    SSLContext context=SSLContext.getInstance("TLSv1.2");
    context.init(null,new TrustManager[]{new X509TrustManager(){
     public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
     public void checkClientTrusted(X509Certificate[] chain,String alg)throws CertificateException{throw new CertificateException();}
     public void checkServerTrusted(X509Certificate[] chain,String alg)throws CertificateException{
      try{
       if(chain.length!=1)throw new CertificateException();
       chain[0].verify(chain[0].getPublicKey());
       byte[] digest=MessageDigest.getInstance("SHA-256").digest(chain[0].getEncoded());
       StringBuilder id=new StringBuilder();for(int i=0;i<6;i++)id.append(String.format("%02X",digest[i]&255));
       ArrayBlockingQueue<Boolean> decision=new ArrayBlockingQueue<>(1);
       a.runOnUiThread(()->{
        if(a.isDestroyed()||a.isFinishing()){decision.offer(false);return;}
        new AlertDialog.Builder(a).setTitle("ID PC  "+id).setMessage("Cocokkan dengan ID di bawah QR pada PC. Setujui hanya jika sama persis.").setPositiveButton("Sama",(d,w)->decision.offer(true)).setNegativeButton("Batal",(d,w)->decision.offer(false)).setOnCancelListener(d->decision.offer(false)).show();
       });
       if(!Boolean.TRUE.equals(decision.poll(24,TimeUnit.SECONDS)))throw new CertificateException();
      }catch(Exception ex){throw new CertificateException(ex);}
     }
    }},null);
    try(Socket raw=wifi.getSocketFactory().createSocket()){
     raw.connect(new InetSocketAddress(ip,41762),4000);
     try(SSLSocket s=(SSLSocket)context.getSocketFactory().createSocket(raw,ip,41762,true)){
      s.setSoTimeout(8000);s.startHandshake();
      s.getOutputStream().write(digits.getBytes("US-ASCII"));s.getOutputStream().flush();
      String result=new BufferedReader(new InputStreamReader(s.getInputStream())).readLine();
      if(result==null||!result.matches("[A-Za-z0-9_-]{22}"))throw new IOException();
      String target=ip;
      a.runOnUiThread(()->a.paired(result,target));return;
     }
    }
   }catch(Exception ex){a.runOnUiThread(()->a.paired(null,""));}
  }).start();
 }
}
