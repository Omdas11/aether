package dev.odstudios.aether;

import java.io.*;
import java.time.LocalDate;
import java.util.*;
import java.security.GeneralSecurityException;
import com.google.zxing.*;
import com.google.zxing.common.*;

public class OfflineCheck {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        check(Offline.age(LocalDate.of(2000,2,29),LocalDate.of(2023,2,28)).startsWith("23 years · 0 months · 0 days"));
        check(Offline.age(LocalDate.of(2025,2,28),LocalDate.of(2025,1,31)).startsWith("0 years · 1 months · 0 days"));
        check(Offline.style("Az!",0xff21).equals("Ａｚ!"));
        check(Offline.shift("Hello","N",false).equals("Uryyb"));
        check(Offline.shift(Offline.shift("Example","Key",false),"Key",true).equals("Example"));
        check(Offline.type(new byte[]{80,75,3,4}).equals("ZIP container"));
        check(Offline.type(new byte[]{37,80,68,70,45}).equals("PDF"));
        check(Offline.hash(new ByteArrayInputStream(new byte[0]),"SHA-256").equals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"));
        byte[] plain=new byte[900];new Random(100).nextBytes(plain);
        byte[] enc=Offline.crypt(plain,"Example 123".toCharArray(),false);
        check(Arrays.equals(plain,Offline.crypt(enc,"Example 123".toCharArray(),true)));
        enc[55]^=1;
        try{Offline.crypt(enc,"Example 123".toCharArray(),true);throw new AssertionError();}catch(GeneralSecurityException ok){}
        for(String name:new String[]{"../test","foo/../../escape","/absolute","foo\\bar","C:/file","a//b"}){
            try{Offline.components(name);throw new AssertionError();}catch(IOException ok){}
        }
        check(Offline.components("photos/one.jpg").length==2);
        try{Offline.copy(new ByteArrayInputStream(plain),new ByteArrayOutputStream(),10);throw new AssertionError();}catch(IOException ok){}
        String text="Offline ✓";
        BitMatrix qr=new MultiFormatWriter().encode(text,BarcodeFormat.QR_CODE,512,512,Collections.singletonMap(EncodeHintType.CHARACTER_SET,"UTF-8"));
        int[] px=new int[512*512];
        for(int y=0;y<512;y++)for(int x=0;x<512;x++)px[y*512+x]=qr.get(x,y)?0xff000000:0xffffffff;
        check(new com.google.zxing.qrcode.QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(512,512,px)))).getText().equals(text));
        System.out.println("Offline dates, styles, ciphers, signatures, hashing, AES-GCM, archive guards and QR passed");
    }
}
