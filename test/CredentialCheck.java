package dev.odstudios.aether;

import java.util.*;
import java.security.GeneralSecurityException;
import javax.crypto.*;

public class CredentialCheck {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    static void reject(int kind,byte[] data,SecretKey key)throws Exception{
        try{CredentialRecord.open(kind,data,key);throw new AssertionError();}
        catch(GeneralSecurityException expected){}
    }
    public static void main(String[] args)throws Exception{
        KeyGenerator gen=KeyGenerator.getInstance("AES");gen.init(256);
        SecretKey key=gen.generateKey();
        Set<String> ids=new HashSet<>();
        for(int k=0;k<Cloud.names.length;k++){
            check(ids.add(CredentialRecord.slot(k)));
            String address=k==2?"owner/slug":k==1?"https://test-8080.app.github.dev":"https://server.example.org/api";
            Cloud c=new Cloud(k,address,"dummy token",k==0?"dummy id":k==13?"0123456789abcdef0123456789abcdef":"",k<2?"dummy secret":"");
            c.previous="private prompt";c.answer="private response";c.model="private model";
            byte[] data=CredentialRecord.seal(c,key);
            check(!Arrays.equals(data,CredentialRecord.seal(c,key)));
            Cloud copy=CredentialRecord.open(k,data,key);
            check(copy.key.equals(c.key)&&copy.id.equals(c.id)&&copy.secret.equals(c.secret));
            check(copy.address.equals(c.address)&&copy.previous.isEmpty()&&copy.answer.isEmpty()&&copy.model.isEmpty());
            check(copy.request("/models",null).headers().equals(c.request("/models",null).headers()));
            reject((k+1)%Cloud.names.length,data,key);
            reject(k,data,gen.generateKey());
            data[data.length-1]^=1;reject(k,data,key);
        }
        System.out.println("Encrypted connection round trips, provider isolation and tamper rejection passed for "+ids.size()+" providers");
    }
}
