package com.nexvary.smartcleaner;
import android.security.keystore.*;import javax.crypto.*;import javax.crypto.spec.GCMParameterSpec;import java.io.*;import java.security.*;
public final class VaultCrypto{
 private static final String A="NEXVARY_VAULT_KEY";
 static SecretKey key()throws Exception{return key(A);}
 static synchronized SecretKey key(String A)throws Exception{KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(!ks.containsAlias(A)){KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder(A,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());g.generateKey();}return (SecretKey)ks.getKey(A,null);}
 static VaultFormat store()throws Exception{return new VaultFormat(key());}
 static void encrypt(InputStream in,File out)throws Exception{store().save(in,out,"payload.zip","application/zip");}
 static void decrypt(File in,OutputStream out)throws Exception{store().load(in,out);}
}
