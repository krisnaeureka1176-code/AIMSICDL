package tech.cakra.monitor;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

final class Pair {
 static String[] parse(String text){
  String[] parts=text.split("[|]",-1);
  if(parts.length!=3||!parts[0].equals("CAKRA122")||!parts[2].matches("[A-Za-z0-9_-]{22}"))return null;
  if(!parts[1].isEmpty()){
   String[] octets=parts[1].split("[.]",-1);
   if(octets.length!=4)return null;
   for(String s:octets)if(!s.matches("[0-9]{1,3}")||Integer.parseInt(s)>255)return null;
  }
  return parts;
 }
 static String[] read(byte[] frame,int w,int h)throws ReaderException{
  LuminanceSource src=new PlanarYUVLuminanceSource(frame,w,h,0,0,w,h,false);
  return parse(new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(src))).getText());
 }
}
