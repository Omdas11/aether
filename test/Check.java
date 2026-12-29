package dev.odstudios.aether;
import java.io.*;
public class Check {
 public static void main(String[] args) throws Exception {
   for(String url:new String[]{"http://example.org","file:///sdcard/test","https://a:b@example.org","bad"}){
     try{Web.check(url);throw new AssertionError(url);}catch(IOException expected){}
   }
   Web.check("https://example.org/");
   try{new Web(0);throw new AssertionError();}catch(IllegalStateException expected){}
   Web canceled=new Web(1);canceled.cancel();
   try{canceled.get("https://example.org",new ByteArrayOutputStream(),100);throw new AssertionError();}catch(IOException expected){}
   System.out.println("Policy checks passed");
   for(String url:args)try{System.out.println(new Web(1).page(url,url.contains("duckduckgo")).substring(0,30));}catch(Exception e){System.out.println(e);}
 }
}
