using System;
using System.IO;
using System.Text;
using System.Net;
using System.Net.Sockets;
using System.Drawing;
using System.Windows.Forms;
using System.Security.Cryptography;
using System.Runtime.InteropServices;
using System.Collections.Generic;
using System.Threading;
partial class Centre:Form {
 const string dll="rtlsdr.dll";
 [DllImport(dll)] static extern uint rtlsdr_get_device_count();
 [DllImport(dll)] static extern int rtlsdr_open(out IntPtr dev,uint index);
 [DllImport(dll)] static extern int rtlsdr_close(IntPtr dev);
 [DllImport(dll)] static extern int rtlsdr_set_center_freq(IntPtr dev,uint freq);
 [DllImport(dll)] static extern int rtlsdr_set_sample_rate(IntPtr dev,uint rate);
 [DllImport(dll)] static extern int rtlsdr_reset_buffer(IntPtr dev);
 [DllImport(dll)] static extern int rtlsdr_read_sync(IntPtr dev,byte[] data,int size,out int n);
 Label[] rows=new Label[4]; ListBox log=new ListBox(); Label phone;
 string pin; DateTime seen=DateTime.MinValue;
 Label Line(string s,int y,int size){
 Label l=new Label{Text=s,Top=y,Left=25,Width=800,Height=38,Font=new Font("Segoe UI",size),ForeColor=Color.Turquoise};Controls.Add(l);return l;}
 void Worker(Action a){new Thread(()=>{try{a();}catch(Exception e){Post(()=>Record(e.Message));}}){IsBackground=true}.Start();}
 void Post(Action a){if(IsHandleCreated&&!IsDisposed)BeginInvoke(a);}
 void Record(string s){
 string line=DateTime.Now.ToString("HH:mm:ss")+"    "+s;log.Items.Insert(0,line);if(log.Items.Count>500)log.Items.RemoveAt(500);}
 Centre(){
 Text="CAKRA IMSI-Catcher Detector 1.2   /   Command Centre";ClientSize=new Size(850,794);
 BackColor=Color.FromArgb(14,30,46);Font=new Font("Segoe UI",11);
 session=RandomNumberGenerator.GetBytes(16);
 pin=Convert.ToBase64String(session).TrimEnd('=').Replace('+','-').Replace('/','_');
 Line("CAKRA     /     COMMAND CENTRE     1.2",18,19);
 string ips="";foreach(var a in Dns.GetHostAddresses(Dns.GetHostName()))if(a.AddressFamily==AddressFamily.InterNetwork)ips+=a+"  ";
 TextBox code=new TextBox{ReadOnly=true,Text=pin,Left=25,Top=68,Width=285,Font=new Font("Consolas",14)};
 Controls.Add(code);Line("IPv4   "+ips,70,11).Left=323;
 Button hybrid=new Button{Text="Aktifkan Hybrid",Left=631,Top=18,Width=190,Height=38,ForeColor=Color.White};
 Controls.Add(hybrid);hybrid.BringToFront();
 hybrid.Click+=(s,e)=>{hybrid.Enabled=false;hybrid.Text="Hybrid aktif";for(int i=0;i<4;i++){int j=i;Worker(()=>Radio(j));}};
 fleet.SetBounds(25,593,800,175);fleet.View=View.Details;fleet.FullRowSelect=true;
 foreach(string title in new[]{"ID HP","Jaringan","dBm","RSRP","RSRQ","SNR","Status","Terakhir"})fleet.Columns.Add(title,title=="Status"?138:90);
 Controls.Add(fleet);
 phone=Line("Distributed   /   menunggu UDP 41761",111,14);
 var timer=new System.Windows.Forms.Timer{Interval=1000};timer.Tick+=(s,e)=>{Expire();if((DateTime.Now-seen).TotalSeconds>60){alert.Text="Tidak ada laporan baru";phone.Text="Android   /   belum ada data dalam 60 detik terakhir";}};timer.Start();
 for(int i=0;i<4;i++)rows[i]=Line("RTL "+i+"   /   opsional • Distributed",164+39*i,12);
 SetupMap();
 log.SetBounds(395,365,430,215);log.HorizontalScrollbar=true;log.BackColor=Color.FromArgb(23,46,64);log.ForeColor=Color.White;Controls.Add(log);
 Shown+=(s,e)=>{Worker(Listen);};
 }
 static double Power(byte[] b){
 double sum=0;foreach(byte v in b){double x=(v-127.5)/127.5;sum+=x*x;}return 10*Math.Log10(sum/b.Length);}
 void Radio(int i){
 IntPtr d=IntPtr.Zero;uint f=936000000u+(uint)i*2000000u;
 string path=Path.Combine(AppDomain.CurrentDomain.BaseDirectory,"MHz.txt");
 try{
 if(File.Exists(path))f=checked(uint.Parse(File.ReadAllLines(path)[i])*1000000u);
 if(rtlsdr_open(out d,(uint)i)!=0){d=IntPtr.Zero;throw new Exception("USB tidak tersedia / periksa WinUSB");}
 if(rtlsdr_set_sample_rate(d,1024000)!=0||rtlsdr_set_center_freq(d,f)!=0||rtlsdr_reset_buffer(d)!=0)throw new Exception("Konfigurasi gagal");
 byte[] buf=new byte[32768];DateTime next=DateTime.MinValue;
 while(true){int n;if(rtlsdr_read_sync(d,buf,buf.Length,out n)!=0||n!=buf.Length)throw new Exception("Baca USB gagal");
 if(DateTime.UtcNow<next)continue;next=DateTime.UtcNow.AddSeconds(1);
 string msg="RTL "+i+"      "+f/1000000+" MHz      "+Power(buf).ToString("F1")+" dBFS      "+DateTime.Now.ToString("HH:mm:ss");
 double value=Power(buf);DateTime when=DateTime.UtcNow;Post(()=>{rf[i].Read(value,when);rows[i].Text=msg+(rf[i].state<0?"   Belajar":rf[i].state==1?"   Anomali":"   Stabil");});}
 }catch(Exception e){string err="RTL "+i+"   /   "+e.Message;Post(()=>rows[i].Text=err);}
 finally{if(d!=IntPtr.Zero)rtlsdr_close(d);}
 }
 byte[] session;
 static string[] Decode(byte[] data,byte[] key){
 if(data.Length<29||data.Length>400)return null;
 var plain=new byte[data.Length-28];
 try{using(var aes=new AesGcm(key,16))aes.Decrypt(data.AsSpan(0,12),data.AsSpan(12,plain.Length),data.AsSpan(data.Length-16),plain);}
 catch(CryptographicException){return null;}
 string[] v=Encoding.ASCII.GetString(plain).Split('|');
 long ts;int age;
 if(v.Length!=12||v[3].Length!=8||!long.TryParse(v[11],out ts)||Math.Abs((double)DateTimeOffset.UtcNow.ToUnixTimeMilliseconds()-ts)>120000||!int.TryParse(v[6],out age)||age<0||age>60000)return null;
 return v;
 }
 static bool Protocol(){
 var key=RandomNumberGenerator.GetBytes(16);
 byte[] raw=Encoding.ASCII.GetBytes("LTE|-95|0|abcde123|NA|NA|100|-95|-10|9|0|"+DateTimeOffset.UtcNow.ToUnixTimeMilliseconds());
 byte[] data=new byte[raw.Length+28];RandomNumberGenerator.Fill(data.AsSpan(0,12));
 using(var aes=new AesGcm(key,16))aes.Encrypt(data.AsSpan(0,12),raw,data.AsSpan(12,raw.Length),data.AsSpan(data.Length-16));
 if(Decode(data,key)?[3]!="abcde123")return false;
 data[20]^=1;return Decode(data,key)==null;
 }
 void Listen(){
 var ids=new HashSet<string>();var queue=new Queue<string>();
 using(var udp=new UdpClient(41761)){
 IPEndPoint ep=new IPEndPoint(IPAddress.Any,0);
 while(true)try{
 byte[] data=udp.Receive(ref ep);
 if(data.Length==8&&Encoding.ASCII.GetString(data)=="CAKRA12?"){udp.Send(Encoding.ASCII.GetBytes("CAKRA12!"),8,ep);continue;}
 var v=Decode(data,session);if(v==null)continue;
 string token=Convert.ToHexString(data,0,12);if(!ids.Add(token))continue;
 queue.Enqueue(token);if(queue.Count>8192)ids.Remove(queue.Dequeue());
 Post(()=>Report(v[3],v));udp.Send(data.AsSpan(data.Length-16).ToArray(),16,ep);
 }catch(SocketException ex){Post(()=>Record(ex.Message));}
 }}
 [STAThread]static int Main(string[] args){
 if(args.Length>0&&args[0]=="--driver"){try{rtlsdr_get_device_count();return 0;}catch{return 2;}}
 if(args.Length>0&&args[0]=="--test")return Verify()&&Power(new byte[]{0,255})==0&&Power(new byte[]{127,128})< -40&&Protocol()?0:1;
 Application.EnableVisualStyles();Application.Run(new Centre());return 0;}
}
