using System.Net;
using System.Net.Http.Headers;
using System.Security.Cryptography;
using System.Security.Cryptography.X509Certificates;
using Nexvary.Share;

static void Check(bool ok,string test){
    if(!ok)throw new InvalidOperationException(test);
    Console.WriteLine("PASS "+test);
}
static HttpClient Client(string[] fields){
    var anchor=X509CertificateLoader.LoadCertificate(Convert.FromBase64String(fields[6]));
    var handler=new SocketsHttpHandler{UseProxy=false,AllowAutoRedirect=false};
    handler.SslOptions.CertificateChainPolicy=new X509ChainPolicy{
        TrustMode=X509ChainTrustMode.CustomRootTrust,
        RevocationMode=X509RevocationMode.NoCheck,
        CustomTrustStore={anchor}
    };
    var c=new HttpClient(handler){BaseAddress=new Uri($"https://{fields[1]}:{fields[2]}/")};
    c.DefaultRequestHeaders.Authorization=new AuthenticationHeaderValue("Bearer",fields[5]);
    return c;
}
var dir=Directory.CreateTempSubdirectory("nxv-");
try{
    var source=Path.Combine(dir.FullName,"source.bin");
    var payload=RandomNumberGenerator.GetBytes(1024*1024+17);
    await File.WriteAllBytesAsync(source,payload);
    Check(!Exchange.Local(IPAddress.Parse("192.0.2.1")),"non-private address rejected");
    if(args.Length==2 && args[0]=="fixture"){
        string outFile=Path.Combine(dir.FullName,"copy.bin");
        foreach(bool direction in new[]{true,false}){
            await using var server=await Exchange.Open(IPAddress.Loopback,direction?source:outFile,direction,_=>Task.FromResult(true));
            await File.WriteAllTextAsync(args[1]+".new",server.Pair);
            File.Move(args[1]+".new",args[1],true);
            using var timeout=new CancellationTokenSource(TimeSpan.FromSeconds(40));
            while(!File.Exists(args[1]+".ok"))await Task.Delay(50,timeout.Token);
            File.Delete(args[1]+".ok");
        }
        Check(Enumerable.SequenceEqual(payload,await File.ReadAllBytesAsync(outFile)),"Java to Windows engine round trip");
        return;
    }
    await using(var s=await Exchange.Open(IPAddress.Loopback,source,true,_=>Task.FromResult(true))){
        var fields=s.Pair.Split('|');
        using var c=Client(fields);
        c.DefaultRequestHeaders.Authorization=null;
        Check((await c.GetAsync("item")).StatusCode==HttpStatusCode.Unauthorized,"pairing required");
        c.DefaultRequestHeaders.Authorization=new AuthenticationHeaderValue("Bearer",fields[5]);
        Check(Enumerable.SequenceEqual(payload,await c.GetByteArrayAsync("item")),"download bytes");
        Check((await c.GetAsync("item")).StatusCode==HttpStatusCode.Gone,"one use");
    }
    foreach(string state in new[]{"decline","wrongDigest","success","conflict"}){
        var target=Path.Combine(dir.FullName,state+".bin");
        await using var s=await Exchange.Open(IPAddress.Loopback,target,false,_=>Task.FromResult(state!="decline"));
        if(state=="conflict")await File.WriteAllTextAsync(target,"prior");
        using var c=Client(s.Pair.Split('|'));
        c.DefaultRequestHeaders.Add("X-Content-SHA256",state=="wrongDigest"?new string('0',64):Convert.ToHexString(SHA256.HashData(payload)));
        using var response=await c.PostAsync("item",new ByteArrayContent(payload));
        if(state=="success")Check(response.StatusCode==HttpStatusCode.Created&&Enumerable.SequenceEqual(payload,await File.ReadAllBytesAsync(target)),state);
        else if(state=="conflict")Check(!response.IsSuccessStatusCode&&await File.ReadAllTextAsync(target)=="prior",state);
        else Check(!response.IsSuccessStatusCode&&!File.Exists(target),state);
    }
    Check(!dir.EnumerateFiles("*.part").Any(),"no abandoned stage");
}finally{dir.Delete(true);}
