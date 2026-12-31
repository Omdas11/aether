package dev.odstudios.aether;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONObject;

/** Only connection inputs cross the storage boundary. Never serialize the chat session. */
final class CredentialRecord {
    private static final String[] IDS={"tunnel","codespaces","kaggle","gemini","groq","custom",
        "openrouter","sambanova","mistral","nim","zai","kilo","requesty","cloudflare-ai","ovh"};
    static String slot(int kind){return "aether.credentials.v1."+IDS[kind];}

    static byte[] seal(Cloud c,SecretKey key)throws Exception{
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,key);
        byte[] iv=cipher.getIV();
        if(iv.length!=12)throw new GeneralSecurityException();
        cipher.updateAAD(slot(c.kind).getBytes(StandardCharsets.UTF_8));
        byte[] plain=new JSONObject().put("endpoint",c.address).put("token",c.key)
            .put("client",c.id).put("secret",c.secret).toString().getBytes(StandardCharsets.UTF_8);
        try{
            byte[] record=new byte[iv.length+cipher.getOutputSize(plain.length)];
            System.arraycopy(iv,0,record,0,iv.length);
            int written=cipher.doFinal(plain,0,plain.length,record,iv.length);
            return Arrays.copyOf(record,iv.length+written);
        }finally{Arrays.fill(plain,(byte)0);}
    }

    static Cloud open(int kind,byte[] record,SecretKey key)throws Exception{
        if(record.length<28)throw new GeneralSecurityException();
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,record,0,12));
        cipher.updateAAD(slot(kind).getBytes(StandardCharsets.UTF_8));
        byte[] plain=cipher.doFinal(record,12,record.length-12);
        try{
            JSONObject data=new JSONObject(new String(plain,StandardCharsets.UTF_8));
            String endpoint=data.getString("endpoint");
            Cloud c=new Cloud(kind,endpoint,data.getString("token"),data.getString("client"),data.getString("secret"));
            if(!c.address.equals(endpoint))throw new GeneralSecurityException();
            return c;
        }finally{Arrays.fill(plain,(byte)0);}
    }
}
