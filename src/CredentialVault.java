package dev.odstudios.aether;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.*;
import java.security.KeyStore;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/** Private, non-backed-up ciphertext. All Keystore operations run on the worker. */
final class CredentialVault {
    private final File directory;
    CredentialVault(Context context){directory=context.getNoBackupFilesDir();}
    private AtomicFile file(int kind){return new AtomicFile(new File(directory,CredentialRecord.slot(kind)));}
    boolean saved(int kind){return file(kind).getBaseFile().isFile();}

    private static KeyStore store()throws Exception{
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        return store;
    }
    private static SecretKey key(int kind,boolean create)throws Exception{
        return deviceKey(CredentialRecord.slot(kind),create);
    }
    static synchronized SecretKey deviceKey(String alias,boolean create)throws Exception{
        SecretKey key=(SecretKey)store().getKey(alias,null);
        if(key!=null)return key;
        if(!create)throw new IOException();
        KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return gen.generateKey();
    }
    void save(Cloud c)throws Exception{
        AtomicFile target=file(c.kind);
        byte[] bytes=CredentialRecord.seal(c,key(c.kind,true));
        FileOutputStream out=target.startWrite();
        try{out.write(bytes);target.finishWrite(out);}
        catch(Exception error){target.failWrite(out);throw error;}
        if(!java.util.Arrays.equals(target.readFully(),bytes))throw new IOException();
    }
    Cloud load(int kind)throws Exception{
        return CredentialRecord.open(kind,file(kind).readFully(),key(kind,false));
    }
    void forget(int kind)throws Exception{
        store().deleteEntry(CredentialRecord.slot(kind));
        file(kind).delete();
        if(saved(kind))throw new IOException();
    }
}
