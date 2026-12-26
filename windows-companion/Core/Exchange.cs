using Microsoft.Extensions.Hosting;
using System.Net;
using System.Security.Cryptography;
using System.Security.Cryptography.X509Certificates;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Http;
using Microsoft.Extensions.Logging;

namespace Nexvary.Share;

// One explicit local file or one new destination. No client-controlled path or directory listing.
public sealed class Exchange : IAsyncDisposable
{
    public const long MaxSize = 512L << 20;
    readonly WebApplication server;
    readonly X509Certificate2 certificate;
    readonly CancellationTokenSource stop = new();
    readonly byte[] token = RandomNumberGenerator.GetBytes(32);
    readonly string path;
    readonly bool send;
    readonly DateTimeOffset expires = DateTimeOffset.UtcNow.AddMinutes(5);
    readonly Func<long,Task<bool>> approve;
    int used;
    public string Pair {get;private set;}="";
    public long Bytes => Interlocked.Read(ref progress);
    long progress;
    public string State {get;private set;}="waiting";
    public static bool Local(IPAddress ip){
        byte[] a=ip.GetAddressBytes();
        return a.Length==4 && (a[0]==10 || a[0]==172 && a[1]>=16 && a[1]<=31
            || a[0]==192 && a[1]==168 || IPAddress.IsLoopback(ip));
    }
    Exchange(IPAddress ip,string localPath,bool sending,Func<long,Task<bool>> accept){
        if(!Local(ip))throw new ArgumentException("Choose a private IPv4 address");
        path=Path.GetFullPath(localPath);
        send=sending;
        approve=accept;
        if(!send && File.Exists(path))throw new IOException("Destination already exists");
        using var key=ECDsa.Create(ECCurve.NamedCurves.nistP256);
        var req=new CertificateRequest("CN=NEXVARY Share",key,HashAlgorithmName.SHA256);
        var san=new SubjectAlternativeNameBuilder();
        san.AddIpAddress(ip);
        req.CertificateExtensions.Add(san.Build());
        req.CertificateExtensions.Add(new X509BasicConstraintsExtension(false,false,0,true));
        req.CertificateExtensions.Add(new X509KeyUsageExtension(X509KeyUsageFlags.DigitalSignature,true));
        req.CertificateExtensions.Add(new X509EnhancedKeyUsageExtension(new OidCollection{new Oid("1.3.6.1.5.5.7.3.1")},false));
        var issued=req.CreateSelfSigned(DateTimeOffset.UtcNow.AddMinutes(-1),expires.AddMinutes(25));
        // Schannel needs an OS-backed key handle. Import only this generated session
        // identity into the current user's provider, without PersistKeySet.
        if(OperatingSystem.IsWindows()){
            using(issued){
                string passphrase=Convert.ToHexString(RandomNumberGenerator.GetBytes(32));
                byte[] pfx=issued.Export(X509ContentType.Pfx,passphrase);
                try{
                    certificate=X509CertificateLoader.LoadPkcs12(pfx,passphrase,X509KeyStorageFlags.UserKeySet);
                }finally{CryptographicOperations.ZeroMemory(pfx);}
            }
        }else certificate=issued;
        var builder=WebApplication.CreateSlimBuilder();
        builder.Logging.ClearProviders();
        builder.WebHost.ConfigureKestrel(k=>{
            k.AddServerHeader=false;
            k.Limits.MaxRequestBodySize=MaxSize;
            k.Limits.MaxConcurrentConnections=4;
            k.Listen(ip,0,s=>s.UseHttps(certificate));
        });
        server=builder.Build();
        server.MapMethods("/item",new[]{send?"GET":"POST"},Handle);
    }
    public static async Task<Exchange> Open(IPAddress ip,string path,bool send,Func<long,Task<bool>> accept){
        Exchange e=new(ip,path,send,accept);
        try{
            long length=0;
            string digest="-";
            if(send){
                await using var input=File.OpenRead(e.path);
                length=input.Length;
                if(length>MaxSize)throw new IOException("File too large");
                digest=Convert.ToHexString(await SHA256.HashDataAsync(input));
            }
            await e.server.StartAsync();
            int port=new Uri(e.server.Urls.Single()).Port;
            e.Pair=string.Join('|',"NX1",ip.ToString(),port.ToString(),e.expires.ToUnixTimeSeconds().ToString(),
                send?"GET":"POST",Convert.ToHexString(e.token),Convert.ToBase64String(e.certificate.RawData),
                length.ToString(),digest);
            e.stop.CancelAfter(TimeSpan.FromMinutes(30));
            return e;
        }catch{await e.DisposeAsync();throw;}
    }
    async Task Handle(HttpContext ctx){
        ctx.Response.Headers.CacheControl="no-store";
        string auth=ctx.Request.Headers.Authorization.ToString();
        string expected="Bearer "+Convert.ToHexString(token);
        if(!CryptographicOperations.FixedTimeEquals(System.Text.Encoding.ASCII.GetBytes(auth),
                System.Text.Encoding.ASCII.GetBytes(expected))){
            ctx.Response.StatusCode=401;return;
        }
        if(DateTimeOffset.UtcNow>=expires||stop.IsCancellationRequested||Interlocked.Exchange(ref used,1)!=0){
            ctx.Response.StatusCode=410;return;
        }
        using var linked=CancellationTokenSource.CreateLinkedTokenSource(stop.Token,ctx.RequestAborted);
        CancellationToken ct=linked.Token;
        string? stage=null;
        try{
            long size=send?new FileInfo(path).Length:ctx.Request.ContentLength??-1;
            if(size<0||size>MaxSize)throw new IOException();
            string digest=send?Pair.Split('|')[8]:ctx.Request.Headers["X-Content-SHA256"].ToString();
            if(digest.Length!=64||!digest.All(Uri.IsHexDigit))throw new IOException();
            State="confirm";
            if(!await approve(size).WaitAsync(ct)){State="declined";ctx.Response.StatusCode=403;return;}
            State="moving";
            if(send){
                await using var source=File.OpenRead(path);
                if(source.Length!=long.Parse(Pair.Split('|')[7])||
                   !Convert.ToHexString(await SHA256.HashDataAsync(source,ct)).Equals(digest))throw new IOException();
                source.Position=0;
                ctx.Response.ContentLength=size;
                ctx.Response.ContentType="application/octet-stream";
                await Copy(source,ctx.Response.Body,size,ct);
                State="sent";
            }else{
                string temp=path+"."+Guid.NewGuid().ToString("N")+".part";
                await using(var file=new FileStream(temp,FileMode.CreateNew,FileAccess.ReadWrite,FileShare.None,65536,true)){
                    stage=temp;
                    await Copy(ctx.Request.Body,file,size,ct);
                    await file.FlushAsync(ct);
                    file.Position=0;
                    if(!CryptographicOperations.FixedTimeEquals(await SHA256.HashDataAsync(file,ct),Convert.FromHexString(digest)))
                        throw new IOException("Integrity check failed");
                }
                ct.ThrowIfCancellationRequested();
                File.Move(temp,path,false);
                stage=null;
                State="received";
                ctx.Response.StatusCode=201;
            }
        }catch{
            State="failed";
            if(!ctx.Response.HasStarted)ctx.Response.StatusCode=400;else ctx.Abort();
        }finally{
            if(stage!=null)try{File.Delete(stage);}catch{State="partial";}
        }
    }
    async Task Copy(Stream input,Stream output,long expected,CancellationToken ct){
        byte[] buffer=new byte[65536];
        int count;
        long total=0;
        while((count=await input.ReadAsync(buffer,ct))!=0){
            total+=count;
            if(total>expected)throw new IOException();
            await output.WriteAsync(buffer.AsMemory(0,count),ct);
            Interlocked.Exchange(ref progress,total);
        }
        if(total!=expected)throw new EndOfStreamException();
    }
    public async ValueTask DisposeAsync(){
        stop.Cancel();
        await server.StopAsync(TimeSpan.FromSeconds(3));
        await server.DisposeAsync();
        certificate.Dispose();
        CryptographicOperations.ZeroMemory(token);
        Pair="";
        stop.Dispose();
    }
}
