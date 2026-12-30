package tech.cakra.monitor;
import javax.imageio.ImageIO;
import java.io.File;
class PairTest {
 public static void main(String[] args)throws Exception{
  java.awt.image.BufferedImage img=ImageIO.read(new File("sample.png"));
  int w=img.getWidth(),h=img.getHeight();
  byte[] y=new byte[w*h];
  for(int i=0;i<y.length;i++)y[i]=(byte)img.getRGB(i%w,i/w);
  String[] pair=Pair.read(y,w,h);
  if(!pair[1].equals("192.168.1.123")||!pair[2].equals("abcdefghijklmnopqrstuw"))throw new AssertionError();
  if(Pair.parse("CAKRA122||abcdefghijklmnopqrstuw")==null||Pair.parse("CAKRA122|999.0.0.1|abcdefghijklmnopqrstuw")!=null||Pair.parse("CAKRA122||123456")!=null||Pair.parse("bad")!=null)throw new AssertionError();
 }
}
