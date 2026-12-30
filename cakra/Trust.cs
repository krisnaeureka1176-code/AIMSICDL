using System;
using System.IO;
using System.Net;
using System.Net.Sockets;
using System.Net.Security;
using System.Security.Authentication;
using System.Security.Cryptography;
using System.Security.Cryptography.X509Certificates;
using System.Text;
using System.Windows.Forms;
using System.Threading;
partial class Centre {
 static readonly string vault=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"CAKRA","pair.bin");
 static byte[] LoadSecret(string file,bool rotate=false){
  Directory.CreateDirectory(Path.GetDirectoryName(file));
  if(rotate||!File.Exists(file)){
   string temp=file+Guid.NewGuid().ToString("N");
   File.WriteAllBytes(temp,ProtectedData.Protect(RandomNumberGenerator.GetBytes(16),null,DataProtectionScope.CurrentUser));
   File.Move(temp,file,rotate);
  }
  byte[] k=ProtectedData.Unprotect(File.ReadAllBytes(file),null,DataProtectionScope.CurrentUser);
  if(k.Length!=16)throw new InvalidDataException();
  return k;
 }
 class Ticket {
  public readonly string digits=RandomNumberGenerator.GetInt32(1000000).ToString("D6");
  public DateTime until=DateTime.UtcNow.AddMinutes(2);
  public int left=5;
  public bool Valid{get{return left>0&&DateTime.UtcNow<until;}}
  public bool Check(string candidate){
   if(!Valid)return false;
   left--;
   if(candidate!=digits)return false;
   left=0;return true;
  }
 }
 static X509Certificate2 MakeCertificate(){
  using var rsa=RSA.Create(2048);
  var req=new CertificateRequest("CN=CAKRA",rsa,HashAlgorithmName.SHA256,RSASignaturePadding.Pkcs1);
  using var tmp=req.CreateSelfSigned(DateTimeOffset.UtcNow.AddHours(-1),DateTimeOffset.UtcNow.AddDays(1));
  return X509CertificateLoader.LoadPkcs12(tmp.Export(X509ContentType.Pfx),"",X509KeyStorageFlags.DefaultKeySet);
 }
 static bool TestTls(){
  using var cert=MakeCertificate();
  using var server=new TcpListener(IPAddress.Loopback,0);server.Start();
  var ticket=new Ticket();
  var task=System.Threading.Tasks.Task.Run(()=>{
   using var socket=server.AcceptTcpClient();socket.ReceiveTimeout=7000;
   using var tls=new SslStream(socket.GetStream());tls.AuthenticateAsServer(cert,false,SslProtocols.Tls12,false);
   byte[] digits=new byte[6];tls.ReadExactly(digits);
   tls.WriteByte(ticket.Check(Encoding.ASCII.GetString(digits))?(byte)1:(byte)0);
  });
  using var client=new TcpClient();client.Connect((IPEndPoint)server.LocalEndpoint);client.ReceiveTimeout=7000;
  using var stream=new SslStream(client.GetStream(),false,(s,c,ch,e)=>c!=null&&c.Equals(cert));
  stream.AuthenticateAsClient("CAKRA");stream.Write(Encoding.ASCII.GetBytes(ticket.digits));stream.Flush();
  return stream.ReadByte()==1&&task.Wait(8000)&&!ticket.Valid;
 }
 static bool CheckPersistence(){
  var path=Path.Combine(Path.GetTempPath(),Guid.NewGuid().ToString("N")+".bin");
  try{
   if(!TestTls())return false;
   var a=LoadSecret(path);var t=new Ticket();
   if(!CryptographicOperations.FixedTimeEquals(a,LoadSecret(path))||CryptographicOperations.FixedTimeEquals(a,LoadSecret(path,true)))return false;
   if(t.digits.Length!=6||!t.Check(t.digits)||t.Check(t.digits))return false;
   t=new Ticket();for(int i=0;i<5;i++)t.Check("wrong");
   if(t.Check(t.digits))return false;
   t=new Ticket{until=DateTime.UtcNow.AddSeconds(-1)};return !t.Check(t.digits);
  }finally{File.Delete(path);}
 }
 void OpenTicket(Form dialog,Label info){
  var ticket=new Ticket();
  var server=new TcpListener(IPAddress.Any,41762);
  try{server.Start(4);}catch(Exception ex){info.Text="PIN tidak tersedia: "+ex.Message;return;}
  var cert=MakeCertificate();
  string fingerprint=Convert.ToHexString(SHA256.HashData(cert.RawData)).Substring(0,12);
  var timer=new System.Windows.Forms.Timer{Interval=500};
  void UpdateLabel(){lock(ticket)info.Text=ticket.Valid?"PIN  "+ticket.digits+"     •     ID PC  "+fingerprint+"\n"+(int)(ticket.until-DateTime.UtcNow).TotalSeconds+" detik    •    "+ticket.left+" kesempatan":"PIN ditutup. Buka ulang dialog untuk PIN baru.";}
  UpdateLabel();timer.Tick+=(s,e)=>UpdateLabel();timer.Start();
  dialog.FormClosed+=(s,e)=>{timer.Dispose();lock(ticket)ticket.left=0;server.Stop();};
  Worker(()=>{
   try{
    while(true){
     lock(ticket)if(!ticket.Valid)break;
     if(!server.Pending()){Thread.Sleep(150);continue;}
     using var client=server.AcceptTcpClient();
     client.ReceiveTimeout=30000;client.SendTimeout=5000;
     try{
      using var tls=new SslStream(client.GetStream());
      tls.AuthenticateAsServer(cert,false,SslProtocols.Tls12,false);
      byte[] input=new byte[6];tls.ReadExactly(input);
      string reply;
      lock(ticket)reply=ticket.Check(Encoding.ASCII.GetString(input))?pin:"NO";
      tls.Write(Encoding.ASCII.GetBytes(reply+"\n"));tls.Flush();
     }catch(Exception ex)when(ex is IOException||ex is AuthenticationException||ex is SocketException){}
    }
   }catch(Exception ex)when(ex is InvalidOperationException||ex is SocketException){}
   finally{server.Stop();cert.Dispose();}
  });
 }
}
