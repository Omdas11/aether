package dev.odstudios.aether;

import java.io.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

final class Offline {
    static String age(LocalDate a,LocalDate b){
        if(a.isAfter(b)){LocalDate swap=a;a=b;b=swap;}
        int y=b.getYear()-a.getYear();
        if(a.plusYears(y).isAfter(b))y--;
        LocalDate anniversary=a.plusYears(y);
        int m=0;
        while(m<11&&!anniversary.plusMonths(m+1).isAfter(b))m++;
        long d=ChronoUnit.DAYS.between(anniversary.plusMonths(m),b);
        return y+" years · "+m+" months · "+d+" days\n"+ChronoUnit.DAYS.between(a,b)+" days apart\n"+
            (anniversary.equals(b)?"Birthday on this date":ChronoUnit.DAYS.between(b,a.plusYears(y+1))+" days until next birthday");
    }
    static String style(String s,int base){
        StringBuilder out=new StringBuilder();
        for(char c:s.toCharArray()){
            if(c>='A'&&c<='Z')out.appendCodePoint(base+c-'A');
            else if(c>='a'&&c<='z')out.appendCodePoint(base+(base==0xff21?32:26)+c-'a');
            else out.append(c);
        }
        return out.toString();
    }
    static String shift(String text,String key,boolean reverse){
        if(!key.matches("[a-zA-Z]+"))throw new IllegalArgumentException();
        StringBuilder out=new StringBuilder();int j=0;
        for(char c:text.toCharArray()){
            int start=c>='A'&&c<='Z'?'A':c>='a'&&c<='z'?'a':0;
            if(start!=0){
                int n=Character.toUpperCase(key.charAt(j++%key.length()))-'A';
                c=(char)(start+Math.floorMod(c-start+(reverse?-n:n),26));
            }
            out.append(c);
        }
        return out.toString();
    }
    // AE01 | 16-byte random salt | 12-byte nonce | ciphertext and 128-bit tag
    static byte[] crypt(byte[] input,char[] password,boolean decrypt)throws GeneralSecurityException{
        if(password.length==0)throw new IllegalArgumentException();
        byte[] header=new byte[32];
        if(decrypt){
            if(input.length<48)throw new GeneralSecurityException();
            System.arraycopy(input,0,header,0,32);
        }else{
            new SecureRandom().nextBytes(header);
            header[0]='A';header[1]='E';header[2]='0';header[3]='1';
        }
        if(header[0]!='A'||header[1]!='E'||header[2]!='0'||header[3]!='1')throw new GeneralSecurityException();
        PBEKeySpec spec=new PBEKeySpec(password,Arrays.copyOfRange(header,4,20),600000,256);
        Arrays.fill(password,'\0');
        try{
            byte[] key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(decrypt?Cipher.DECRYPT_MODE:Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,header,20,12));
            Arrays.fill(key,(byte)0);cipher.updateAAD(header);
            if(decrypt)return cipher.doFinal(input,32,input.length-32);
            byte[] data=cipher.doFinal(input),result=Arrays.copyOf(header,32+data.length);
            System.arraycopy(data,0,result,32,data.length);return result;
        }finally{spec.clearPassword();}
    }
    static String hash(InputStream in,String algorithm)throws Exception{
        MessageDigest md=MessageDigest.getInstance(algorithm);
        byte[] buf=new byte[65536];
        for(int n;(n=in.read(buf))!=-1;){if(Thread.interrupted())throw new InterruptedIOException();md.update(buf,0,n);}
        return hex(md.digest());
    }
    static String hex(byte[] b){
        StringBuilder s=new StringBuilder();
        for(byte v:b)s.append(String.format(Locale.ROOT,"%02x",v&255));
        return s.toString();
    }
    static String type(byte[] head){
        String h=hex(head);
        String[] magic={"89504e470d0a1a0a","ffd8ff","474946383761","474946383961","255044462d","504b0304","504b0506","47475546","1f8b","377abcaf271c","526172211a07","424d","7f454c46","494433","664c6143","4f676753","49492a00","4d4d002a"};
        String[] names={"PNG","JPEG","GIF","GIF","PDF","ZIP container","ZIP container","GGUF","GZIP","7Z","RAR","BMP","ELF","ID3 audio","FLAC","OGG","TIFF","TIFF"};
        for(int i=0;i<magic.length;i++)if(h.startsWith(magic[i]))return names[i];
        if(h.startsWith("52494646")&&h.startsWith("57454250",16))return "WebP";
        if(h.startsWith("52494646")&&h.startsWith("57415645",16))return "WAV";
        if(h.startsWith("66747970",8))return "ISO media (MP4 / HEIF family)";
        return "Unknown";
    }
    static String[] components(String path)throws IOException{
        String[] parts=path.split("/",-1);
        if(parts.length>24)throw new IOException();
        for(String p:parts)if(p.isEmpty()||p.equals(".")||p.equals("..")||p.contains("\\")||p.contains(":")||p.indexOf(0)>=0||p.length()>255)throw new IOException();
        return parts;
    }
    static long copy(InputStream in,OutputStream out,long remaining)throws IOException{
        byte[] buf=new byte[65536];long count=0;
        for(int n;(n=in.read(buf))!=-1;){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            if((count+=n)>remaining)throw new IOException("Size limit exceeded");
            out.write(buf,0,n);
        }
        return count;
    }
}
