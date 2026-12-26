package com.nexvary.share;

import java.io.*;
import java.net.*;
import java.security.*;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.*;
import javax.net.ssl.*;

/** Trust only the exact short-lived certificate from a personally verified QR.
 * HTTPS still checks the numeric host against the certificate SAN. */
public final class Pair {
    private static final long MAX=512L<<20;
    public final String host;
    public final boolean download;
    public final long size;
    private final long expiry;
    private final String token,expected;
    private final URL url;
    private final SSLSocketFactory factory;
    private volatile HttpsURLConnection active;
    public volatile long progress;
    private volatile boolean cancelled;

    public Pair(String code)throws Exception{
        if(code.length()>4096)throw new IOException();
        String[] f=code.trim().split("[|]",-1);
        if(f.length!=9||!"NX1".equals(f[0])||!f[1].matches("[0-9]{1,3}([.][0-9]{1,3}){3}"))throw new IOException();
        host=f[1];
        InetAddress address=InetAddress.getByName(host);
        if(!address.getHostAddress().equals(host)||!(address.isSiteLocalAddress()||address.isLoopbackAddress()))throw new IOException();
        int port=Integer.parseInt(f[2]);
        if(port<1024||port>65535)throw new IOException();
        url=new URL("https",host,port,"/item");
        expiry=Long.parseLong(f[3]);
        long seconds=expiry-System.currentTimeMillis()/1000;
        if(seconds<0||seconds>360||!f[4].matches("GET|POST")||!f[5].matches("[0-9A-F]{64}"))throw new IOException();
        token=f[5];
        download=f[4].equals("GET");
        size=Long.parseLong(f[7]);
        expected=f[8];
        if(size<0 || size>MAX || (download?!expected.matches("[0-9A-F]{64}"):!expected.equals("-")))throw new IOException();
        byte[] der=Base64.getDecoder().decode(f[6]);
        X509Certificate cert=(X509Certificate)CertificateFactory.getInstance("X.509")
                .generateCertificate(new ByteArrayInputStream(der));
        cert.checkValidity();
        cert.verify(cert.getPublicKey());
        if(!Arrays.equals(der,cert.getEncoded())||cert.getBasicConstraints()>=0||
                cert.getNotAfter().getTime()>System.currentTimeMillis()+40*60_000L)throw new IOException();
        KeyStore anchors=KeyStore.getInstance(KeyStore.getDefaultType());
        anchors.load(null,null);
        anchors.setCertificateEntry("peer",cert);
        TrustManagerFactory trust=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        trust.init(anchors);
        SSLContext tls=SSLContext.getInstance("TLS");
        tls.init(null,trust.getTrustManagers(),null);
        factory=tls.getSocketFactory();
    }
    private HttpsURLConnection open()throws IOException{
        if(cancelled||System.currentTimeMillis()/1000>=expiry)throw new IOException();
        HttpsURLConnection c=(HttpsURLConnection)url.openConnection(Proxy.NO_PROXY);
        active=c;
        c.setSSLSocketFactory(factory);
        c.setConnectTimeout(10000);
        c.setReadTimeout(120000);
        c.setUseCaches(false);
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("Authorization","Bearer "+token);
        c.setRequestProperty("Accept-Encoding","identity");
        return c;
    }
    public void cancel(){
        cancelled=true;
        HttpsURLConnection c=active;
        if(c!=null)c.disconnect();
    }
    public String copy(InputStream input,OutputStream output,long required)throws Exception{
        MessageDigest hash=MessageDigest.getInstance("SHA-256");
        byte[] buf=new byte[65536];
        progress=0;
        int n;
        while((n=input.read(buf))!=-1){
            if(cancelled||Thread.currentThread().isInterrupted()||n==0||progress+n>MAX||
                    required>=0&&progress+n>required)throw new IOException();
            hash.update(buf,0,n);
            if(output!=null)output.write(buf,0,n);
            progress+=n;
        }
        if(cancelled||required>=0&&progress!=required)throw new IOException();
        StringBuilder value=new StringBuilder();
        for(byte b:hash.digest())value.append(String.format(Locale.ROOT,"%02X",b&255));
        return value.toString();
    }
    public void receive(OutputStream output)throws Exception{
        if(!download)throw new IOException();
        HttpsURLConnection c=open();
        try{
            if(c.getResponseCode()!=200 || c.getContentLengthLong()!=size)throw new IOException();
            try(InputStream input=c.getInputStream()){
                if(!expected.equals(copy(input,output,size)))throw new IOException();
            }
        }finally{c.disconnect();active=null;}
    }
    public void verify(InputStream input)throws Exception{
        if(!expected.equals(copy(input,null,size)))throw new IOException();
    }
    public void send(InputStream input,long length,String digest)throws Exception{
        if(download||length<0||length>MAX||!digest.matches("[0-9A-F]{64}"))throw new IOException();
        HttpsURLConnection c=open();
        try{
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setFixedLengthStreamingMode(length);
            c.setRequestProperty("X-Content-SHA256",digest);
            c.setRequestProperty("Content-Type","application/octet-stream");
            try(OutputStream output=c.getOutputStream()){
                if(!digest.equals(copy(input,output,length)))throw new IOException();
            }
            if(c.getResponseCode()!=201)throw new IOException();
        }finally{c.disconnect();active=null;}
    }
}
