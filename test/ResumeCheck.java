package dev.odstudios.aether;
import java.io.*;
import java.nio.file.*;
import okhttp3.*;
import java.util.concurrent.atomic.AtomicInteger;
public final class ResumeCheck {
    static void require(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        byte[] source=new byte[1024*1024];
        new java.util.Random(987).nextBytes(source);
        String sha=String.format("%064x",new java.math.BigInteger(1,java.security.MessageDigest.getInstance("SHA-256").digest(source)));
        String[] entry={"fixture",""+source.length,sha,"https://huggingface.co/model"};
        AtomicInteger calls=new AtomicInteger();
        for(boolean ignore:new boolean[]{false,true}){
            File file=File.createTempFile("fixture","part");
            Interceptor mock=chain->{
                calls.incrementAndGet();
                int n=(int)file.length();
                if(n>0)require(("bytes="+n+"-").equals(chain.request().header("Range")));
                if(ignore)n=0;
                return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).message("OK")
                    .code(n==0?200:206).header("Content-Range","bytes "+n+"-"+(source.length-1)+"/"+source.length)
                    .body(ResponseBody.create(null,java.util.Arrays.copyOfRange(source,n,source.length))).build();
            };
            Web.route=1;Web first=new Web(1,0,mock);
            try{first.model(entry,file,x->first.cancel());throw new AssertionError();}catch(IOException ok){}
            require(file.length()>0&&file.length()<source.length);
            Web second=new Web(1,0,mock);Web.route=0;int before=calls.get();
            try{second.model(entry,file,x->{});throw new AssertionError();}catch(IOException ok){}
            require(calls.get()==before);
            Web.route=1;second.model(entry,file,x->{});
            require(java.util.Arrays.equals(source,Files.readAllBytes(file.toPath())));file.delete();
        }
        System.out.println("Interrupted download, offline gate, HTTP 206 resume and HTTP 200 restart passed");
    }
}
