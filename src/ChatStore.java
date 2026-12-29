package dev.odstudios.aether;

import android.content.*;
import android.util.AtomicFile;
import java.io.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import static java.nio.charset.StandardCharsets.UTF_8;

final class ChatStore {
    private final File dir;
    private final SharedPreferences legacy;
    private static final String ALIAS="aether.chats.v1";
    private final Map<String,String> values=new HashMap<>();
    private final Set<String> locked=new HashSet<>();
    ChatStore(Context context,SharedPreferences prefs){
        dir=new File(context.getNoBackupFilesDir(),"chats");legacy=prefs;
    }
    static boolean accepts(String key){return key.equals("memory")||key.matches("chat[.][a-fA-F0-9-]{36}");}
    private AtomicFile file(String id){
        if(!accepts(id))throw new IllegalArgumentException();
        return new AtomicFile(new File(dir,id));
    }
    private String read(String id)throws Exception{
        byte[] data=file(id).readFully();
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,CredentialVault.deviceKey(ALIAS,false),new GCMParameterSpec(128,data,0,12));
        c.updateAAD(id.getBytes(UTF_8));
        return new String(c.doFinal(data,12,data.length-12),UTF_8);
    }
    synchronized boolean load(){
        String[] files=dir.list();
        if(files!=null)for(String id:files)if(accepts(id)){
            try{values.put(id,read(id));}catch(Exception e){locked.add(id);}
        }
        boolean ok=locked.isEmpty();
        for(var entry:legacy.getAll().entrySet()){
            String id=entry.getKey();
            if(!accepts(id))continue;
            String old=(String)entry.getValue();
            values.putIfAbsent(id,old);
            try{
                if(locked.contains(id)||!old.equals(values.get(id)))ok=false;
                else put(id,old);
            }catch(Exception e){ok=false;}
        }
        return ok;
    }
    synchronized String get(String id,String fallback){return values.getOrDefault(id,fallback);}
    synchronized Map<String,?> snapshot(){
        Map<String,Object> data=new HashMap<>(legacy.getAll());data.putAll(values);return data;
    }
    synchronized void put(String id,String value){
        if(locked.contains(id))throw new IllegalStateException();
        try{
            AtomicFile dest=file(id);
            Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE,CredentialVault.deviceKey(ALIAS,true));
            c.updateAAD(id.getBytes(UTF_8));
            byte[] encrypted=c.doFinal(value.getBytes(UTF_8));
            FileOutputStream out=dest.startWrite();
            try{out.write(c.getIV());out.write(encrypted);dest.finishWrite(out);}
            catch(Exception e){dest.failWrite(out);throw e;}
            if(!value.equals(read(id)))throw new IOException();
            values.put(id,value);
            if(legacy.contains(id))legacy.edit().remove(id).commit();
        }catch(Exception e){throw new IllegalStateException("Cannot save encrypted data");}
    }
    synchronized void remove(String id){
        file(id).delete();values.remove(id);legacy.edit().remove(id).apply();
    }
}
