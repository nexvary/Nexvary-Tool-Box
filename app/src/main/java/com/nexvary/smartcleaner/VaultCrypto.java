package com.nexvary.smartcleaner;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.io.*;
import java.security.*;

public final class VaultCrypto {
    private static final String ALIAS="NEXVARY_VAULT_KEY";
    private static KeyStore keys() throws Exception {
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        return ks;
    }
    static synchronized SecretKey existing(String alias)throws Exception {
        Key key=keys().getKey(alias,null);
        if(!(key instanceof SecretKey))throw new UnrecoverableKeyException();
        return (SecretKey)key;
    }
    static synchronized SecretKey key(String alias)throws Exception {
        if(keys().containsAlias(alias))return existing(alias);
        KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return g.generateKey();
    }
    /** Never initialize a replacement key while ciphertext from an earlier session exists. */
    static synchronized VaultFormat writer(android.content.Context context)throws Exception {
        if(keys().containsAlias(ALIAS))return reader();
        File root=context.getFilesDir(),external=context.getExternalFilesDir(null);
        if(root==null||external==null||VaultFormat.hasPreviousData(root,external))
            throw new UnrecoverableKeyException();
        return store();
    }
    static VaultFormat store()throws Exception{return new VaultFormat(key(ALIAS));}
    static VaultFormat reader()throws Exception{return new VaultFormat(existing(ALIAS));}
    static void encrypt(InputStream in,File out)throws Exception{store().save(in,out,"payload.zip","application/zip");}
    static void decrypt(File in,OutputStream out)throws Exception{reader().load(in,out);}
}
