package com.nexvary.smartcleaner;
import android.security.keystore.*;import java.security.*;import java.security.spec.*;import java.io.*;import java.util.*;
public final class DigitalSignatureUtils{
 private static final String A="NEXVARY_SIGNING_KEY";
 private static KeyStore ks()throws Exception{KeyStore k=KeyStore.getInstance("AndroidKeyStore");k.load(null);return k;}
 private static PrivateKey privateKey()throws Exception{KeyStore k=ks();if(!k.containsAlias(A)){KeyPairGenerator g=KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA,"AndroidKeyStore");g.initialize(new KeyGenParameterSpec.Builder(A,KeyProperties.PURPOSE_SIGN|KeyProperties.PURPOSE_VERIFY).setDigests(KeyProperties.DIGEST_SHA256,KeyProperties.DIGEST_SHA512).setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1).build());g.generateKeyPair();}return (PrivateKey)ks().getKey(A,null);}
 public static PublicKey publicKey()throws Exception{privateKey();return ks().getCertificate(A).getPublicKey();}
 public static byte[] sign(InputStream in)throws Exception{Signature s=Signature.getInstance("SHA256withRSA");s.initSign(privateKey());byte[]b=new byte[8192];int n;while((n=in.read(b))>0)s.update(b,0,n);return s.sign();}
 public static boolean verify(InputStream in,byte[]sig)throws Exception{Signature s=Signature.getInstance("SHA256withRSA");s.initVerify(publicKey());byte[]b=new byte[8192];int n;while((n=in.read(b))>0)s.update(b,0,n);return s.verify(sig);}
 public static String publicKeyBase64()throws Exception{return Base64.getEncoder().encodeToString(publicKey().getEncoded());}
}