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
 Text="CAKRA IMSI-Catcher Detector 1.1   /   Command Centre";ClientSize=new Size(850,610);
 BackColor=Color.FromArgb(14,30,46);Font=new Font("Segoe UI",11);
 byte[] b=new byte[8];using(var rng=RandomNumberGenerator.Create())rng.GetBytes(b);
 pin=(BitConverter.ToUInt64(b,0)%1000000000000UL).ToString("D12");
 Line("CAKRA     /     COMMAND CENTRE     1.1",18,19);
 string ips="";foreach(var a in Dns.GetHostAddresses(Dns.GetHostName()))if(a.AddressFamily==AddressFamily.InterNetwork)ips+=a+"  ";
 Line("Kode sesi   "+pin+"      IPv4   "+ips,69,12);
 phone=Line("Android   /   menunggu UDP 41761",111,14);
 var timer=new System.Windows.Forms.Timer{Interval=1000};timer.Tick+=(s,e)=>{if((DateTime.Now-seen).TotalSeconds>60){alert.Text="Tidak ada laporan baru";phone.Text="Android   /   belum ada data dalam 60 detik terakhir";}};timer.Start();
 for(int i=0;i<4;i++)rows[i]=Line("RTL "+i+"   /   membuka USB",164+39*i,12);
 SetupMap();
 log.SetBounds(395,365,430,215);log.HorizontalScrollbar=true;log.BackColor=Color.FromArgb(23,46,64);log.ForeColor=Color.White;Controls.Add(log);
 Shown+=(s,e)=>{Worker(Listen);for(int i=0;i<4;i++){int j=i;Worker(()=>Radio(j));}};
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
 static string Sign(string key,string s){using(var m=new HMACSHA256(Encoding.ASCII.GetBytes(key)))return Convert.ToBase64String(m.ComputeHash(Encoding.ASCII.GetBytes(s)));}
 void Listen(){
 var ids=new HashSet<string>();
 using(var udp=new UdpClient(41761)){
 IPEndPoint ep=new IPEndPoint(IPAddress.Any,0);
 while(true){
 byte[] data=udp.Receive(ref ep);if(data.Length>160)continue;
 string s=Encoding.ASCII.GetString(data);string[] v=s.Split('|');
 if(v.Length!=8||Sign(pin,s.Substring(0,s.LastIndexOf('|')))!=v[7]||!ids.Add(v[3]))continue;
 string ip=ep.Address.ToString();
 Post(()=>Report(ip,v));
 }}}
 [STAThread]static int Main(string[] args){
 if(args.Length>0&&args[0]=="--driver"){try{rtlsdr_get_device_count();return 0;}catch{return 2;}}
 if(args.Length>0&&args[0]=="--test")return Verify()&&Power(new byte[]{0,255})==0&&Power(new byte[]{127,128})< -40&&Sign("a","hi")!=Sign("b","hi")?0:1;
 Application.EnableVisualStyles();Application.Run(new Centre());return 0;}
}
