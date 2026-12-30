using System;
using System.Drawing;
using System.Windows.Forms;
using System.Collections.Generic;
using System.Globalization;

partial class Centre {
 // Distance to fifth neighbour in the last 120 observations.
 class Model {
  Queue<double> samples=new Queue<double>();
  public int Learn(double x,double floor){
   int state=-1;
   if(samples.Count>=30){
    var distances=new List<double>();
    foreach(double y in samples)distances.Add(Math.Abs(y-x));
    distances.Sort();
    state=distances[4]>floor?1:0;
   }
   samples.Enqueue(x);if(samples.Count>120)samples.Dequeue();
   return state;
  }
 }
 class Channel {
  Model model=new Model();
  public DateTime last;
  public DateTime anomaly;
  public int state=-1;
  public void Read(double x,DateTime t){
   if((t-last).TotalSeconds>5){model=new Model();anomaly=DateTime.MinValue;}
   last=t;state=model.Learn(x,5);
   if(state==1)anomaly=t;
  }
  public bool Ready(DateTime t){return state>=0&&(t-last).TotalSeconds<=4;}
 }
 Channel[] rf={new Channel(),new Channel(),new Channel(),new Channel()};
 ListView fleet=new ListView();
 Dictionary<string,DateTime> updated=new Dictionary<string,DateTime>();
 Dictionary<string,DateTime> alarms=new Dictionary<string,DateTime>();
 void Expire(){
 foreach(ListViewItem row in fleet.Items)if((DateTime.UtcNow-updated[row.Name]).TotalSeconds>60){row.SubItems[6].Text="Offline";row.ForeColor=Color.Gray;}
 }
 static bool Peer(Dictionary<string,DateTime> events,string id,DateTime t){
 foreach(var pair in events)if(pair.Key!=id&&(t-pair.Value).TotalSeconds<=15)return true;
 return false;
 }
 Label alert;
 DateTime bell;
 static int Level(bool down,bool cell,int hits){
  return (down||cell)&&hits>=2?1:down||cell||hits>=2?2:hits==1?3:0;
 }
 static bool Verify(){
  Channel c=new Channel();DateTime t=DateTime.UtcNow;
  var events=new Dictionary<string,DateTime>{{"A",t}};
  if(!Peer(events,"B",t)||Peer(events,"A",t)||Peer(events,"B",t.AddSeconds(16)))return false;
  for(int i=0;i<31;i++)c.Read(-30+i%2,t.AddSeconds(i-31));
  if(c.state!=0)return false;
  c.Read(-12,t);
  return c.state==1&&c.Ready(t)&&!c.Ready(t.AddSeconds(6))&&Level(true,false,2)==1&&Level(false,false,2)==2&&Level(false,false,0)==0;
 }
 void Report(string ip,string[] v){
  int age,db;if(!int.TryParse(v[6],out age)||age<0||age>60000)return;
  var now=DateTime.UtcNow;int ready=0,hits=0;
  string channels="";
  foreach(Channel ch in rf){
   if(!ch.Ready(now)){channels+="-";continue;}
   ready++;
   if(age<=15000&&(now-ch.anomaly).TotalSeconds<=15){hits++;channels+="!";}else channels+=".";
  }
  int cell=v[10]=="1"?1:v[10]=="0"?0:-1;
  bool abnormal=v[2]=="1"||cell==1;
  bool peer=age<=15000&&abnormal&&Peer(alarms,ip,now);
  if(abnormal&&age<=15000)alarms[ip]=now;
  int level=peer?1:Level(v[2]=="1",cell==1,hits);
  string reason=(v[2]=="1"?"2G ":"")+(cell==1?"sinyal HP ":"")+(age>15000?"sampel lama ": "RF "+channels);
  string status=level==0?(cell<0||age>15000?"DATA TERBATAS":"STABIL"):"P"+level;
  if(peer)reason+=" • multi-HP";
  updated[ip]=now;
  if(!fleet.Items.ContainsKey(ip))fleet.Items.Add(new ListViewItem(new[]{ip,"","","","","","",""}){Name=ip});
  var row=fleet.Items[ip];row.ForeColor=level==1?Color.Firebrick:level==2?Color.DarkOrange:Color.DarkSlateGray;
  var values=new[]{ip,v[0],v[1],v[7],v[8],v[9],status,DateTime.Now.ToString("HH:mm:ss")};
  for(int k=1;k<8;k++)row.SubItems[k].Text=values[k];
  seen=DateTime.Now;
  phone.Text=ip+"    "+v[0]+"    "+v[1]+" dBm    |    RTL siap "+ready+"/4";
  alert.Text=status+"     "+reason;
  alert.ForeColor=Shade(level);
  Record(status+"   "+ip+"   "+v[0]+"   "+v[1]+"   "+reason);
  if((level==1||level==2)&&(now-bell).TotalSeconds>=30){System.Media.SystemSounds.Exclamation.Play();bell=now;}
  double lat,lon;
  if(double.TryParse(v[4],NumberStyles.Float,CultureInfo.InvariantCulture,out lat)&&double.TryParse(v[5],NumberStyles.Float,CultureInfo.InvariantCulture,out lon)&&Math.Abs(lat)<=90&&Math.Abs(lon)<=180){
   points.Add(new Fix{lat=lat,lon=lon,level=level});if(points.Count>500)points.RemoveAt(0);
   map.Invalidate();
  }
 }
 static Color Shade(int n){return n==1?Color.Salmon:n==2?Color.Gold:n==3?Color.LightSkyBlue:Color.Turquoise;}
 class Fix{public double lat,lon;public int level;}
 List<Fix> points=new List<Fix>();Panel map=new Panel();
 void SetupMap(){
  alert=Line("Menunggu sensor • kalibrasi 30 sampel",315,14);
  map.SetBounds(25,365,360,215);map.BackColor=Color.FromArgb(22,45,61);Controls.Add(map);
  map.Paint+=(o,e)=>{
   Graphics g=e.Graphics;
   for(int i=0;i<360;i+=30)g.DrawLine(Pens.DarkSlateGray,i,0,i,215);
   for(int i=0;i<215;i+=30)g.DrawLine(Pens.DarkSlateGray,0,i,360,i);
   g.DrawString("GPS HP   /   Utara ↑",Font,Brushes.White,8,4);
   if(points.Count==0){g.DrawString("Menunggu izin dan posisi GPS",Font,Brushes.Silver,18,99);return;}
   Fix a=points[points.Count-1];double dx=111320*Math.Cos(a.lat*Math.PI/180),scale=1;
   foreach(Fix f in points)scale=Math.Max(scale,Math.Max(Math.Abs(f.lon-a.lon)*dx/165,Math.Abs(f.lat-a.lat)*111320/70));
   foreach(Fix f in points)using(var b=new SolidBrush(Shade(f.level)))g.FillEllipse(b,176+(float)((f.lon-a.lon)*dx/scale),103-(float)((f.lat-a.lat)*111320/scale),8,8);
   g.DrawEllipse(Pens.White,173,100,14,14);
   g.DrawString(a.lat+"  "+a.lon+"   "+Math.Round(30*scale)+" m/kotak",Font,Brushes.White,5,188);
  };
 }
}
