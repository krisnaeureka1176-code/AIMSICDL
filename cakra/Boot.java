package tech.cakra.monitor;
import android.content.*;
import android.security.keystore.*;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import android.util.Base64;

public class Boot extends BroadcastReceiver {
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("pair",0);}
 static SecretKey key()throws Exception{
  KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
  if(store.containsAlias("cakraPair"))return (SecretKey)store.getKey("cakraPair",null);
  KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
  g.init(new KeyGenParameterSpec.Builder("cakraPair",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());
  return g.generateKey();
 }
 static void save(Context c,String pin,String ip,boolean restart)throws Exception{
  Cipher a=Cipher.getInstance("AES/GCM/NoPadding");a.init(Cipher.ENCRYPT_MODE,key());
  byte[] body=a.doFinal(pin.getBytes("US-ASCII"));
  if(!prefs(c).edit().putString("iv",Base64.encodeToString(a.getIV(),2)).putString("body",Base64.encodeToString(body,2)).putString("ip",ip).putBoolean("restart",restart).putBoolean("running",true).commit())throw new Exception();
 }
 static String load(Context c)throws Exception{
  SharedPreferences p=prefs(c);if(!p.contains("body"))return "";
  Cipher a=Cipher.getInstance("AES/GCM/NoPadding");
  a.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(p.getString("iv",""),2)));
  return new String(a.doFinal(Base64.decode(p.getString("body",""),2)),"US-ASCII");
 }
 public void onReceive(Context c,Intent i){
  if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()))return;
  SharedPreferences p=prefs(c);
  if(!p.getBoolean("restart",false)||!p.getBoolean("running",false)||c.checkSelfPermission("android.permission.ACCESS_BACKGROUND_LOCATION")!=0||c.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION")!=0)return;
  try{
   String pin=load(c);
   if(!pin.isEmpty())c.startForegroundService(new Intent(c,Monitor.class).putExtra("pin",pin).putExtra("ip",p.getString("ip","")).putExtra("gps",false));
  }catch(Exception ignored){}
 }
}
