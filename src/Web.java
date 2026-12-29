package dev.odstudios.aether;
import okhttp3.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

final class Web implements Cloud.Transport {
    static volatile int route=0;
    private final int expected;
    private final OkHttpClient client;
    private volatile Call active;
    volatile boolean stopped;
    Web(int mode){this(mode,0);}
    Web(int mode,int port){this(mode,port,null);}
    Web(int mode,int port,Interceptor transport) {
        expected=mode;
        if(mode==2 && port<=0)throw new IllegalStateException("Tor is not ready");
        if(mode!=1 && mode!=2)throw new IllegalStateException("Choose HTTPS or proxy first.");
        Proxy route=mode==2?new Proxy(Proxy.Type.SOCKS,new InetSocketAddress("127.0.0.1",port)):Proxy.NO_PROXY;
        OkHttpClient.Builder builder=new OkHttpClient.Builder().proxy(route).followRedirects(false);
        builder.addInterceptor(chain->{
            rejectOnion(chain.request().url());
            if(Web.route!=expected||stopped)throw new IOException("Network disabled or route changed");
            return chain.proceed(chain.request());
        });
        if(transport!=null)builder.addInterceptor(transport);
        client=builder
            .connectTimeout(mode==2?45:12,TimeUnit.SECONDS).retryOnConnectionFailure(false).readTimeout(35,TimeUnit.SECONDS).build();
    }
    void cancel(){stopped=true; Call c=active;if(c!=null)c.cancel();}
    volatile String quota="";
    volatile int status;
    public String api(Request request)throws IOException{
        active=client.newBuilder().readTimeout(150,TimeUnit.SECONDS).build().newCall(request);
        if(stopped)throw new IOException("Stopped");
        try(Response r=active.execute()){
            status=r.code();
            quota=Quota.read(r);
            if(status==429||status==402)throw new IOException(quota);
            if(r.code()==401||r.code()==403)throw new IOException("Access denied. Check the key and provider permissions.");
            if(r.isRedirect())throw new IOException("Sign-in or redirect required. Check endpoint credentials.");
            if(!r.isSuccessful())throw new IOException("HTTP "+r.code()+" • Check the server, path and credentials.");
            // Provider model catalogs (OpenRouter, NVIDIA) exceed 1 MB.
            String body=r.peekBody(4194305).string();
            if(body.length()>4194304)throw new IOException("Response too large");
            return body;
        }
    }
    private static void rejectOnion(HttpUrl u)throws IOException{
        String h=u.host().replaceFirst("[.]+$","");
        if(h.equals("onion")||h.endsWith(".onion"))throw new IOException("Use the private Tor reader for onion addresses.");
    }
    static HttpUrl check(String s) throws IOException {
        HttpUrl u=HttpUrl.parse(s);
        if(u==null||!u.isHttps()||!u.username().isEmpty()||!u.password().isEmpty())
            throw new IOException("Enter a valid HTTPS link without credentials.");
        rejectOnion(u);
        return u;
    }
    void get(String link, OutputStream out,long limit) throws IOException {
        active=client.newCall(new Request.Builder().url(check(link)).header("User-Agent","Mozilla/5.0 (Android 12; Mobile; rv:128.0) Gecko/128.0 Firefox/128.0").build());
        if(stopped)throw new IOException("Cancelled");
        try(Response r=active.execute()){
            if(!r.isSuccessful())throw new IOException("HTTP "+r.code()+" • Use a direct link. Redirects are disabled.");
            if(r.body().contentLength()>limit)throw new IOException("File too large");
            InputStream in=r.body().byteStream();
            byte[] buf=new byte[32768]; long count=0;
            for(int n;(n=in.read(buf))!=-1;){
                if(stopped)throw new IOException("Cancelled");
                if((count+=n)>limit)throw new IOException("Size limit exceeded");
                out.write(buf,0,n);
            }
        }
    }
    static boolean allowed(HttpUrl u){
        String h=u.host();
        return u.isHttps() && u.port()==443 && u.username().isEmpty() && u.password().isEmpty()
            && (h.equals("huggingface.co")||h.endsWith(".huggingface.co")||h.endsWith(".hf.co"));
    }
    static boolean resumeAllowed(int status,long offset,String range,long size)throws IOException{
        if(status==200)return false;
        if(status==206&&("bytes "+offset+"-"+(size-1)+"/"+size).equals(range))return true;
        throw new IOException("Invalid range or download error • HTTP "+status);
    }
    void verify(File target,String[] entry)throws Exception{
        verifyFile(target,entry,()->stopped);
    }
    static void verifyFile(File target,String[] entry,java.util.function.BooleanSupplier cancelled)throws Exception{
        var digest=java.security.MessageDigest.getInstance("SHA-256");
        try(InputStream in=new FileInputStream(target)){
            byte[] buf=new byte[262144];
            for(int n;(n=in.read(buf))!=-1;){
                if(cancelled.getAsBoolean())throw new IOException("Paused");
                digest.update(buf,0,n);
            }
        }
        if(!String.format("%064x",new java.math.BigInteger(1,digest.digest())).equals(entry[2])){
            target.delete();throw new IOException("Checksum mismatch. Re-download required.");
        }
    }
    void model(String[] entry,File target,java.util.function.IntConsumer progress)throws Exception{
        HttpUrl url=check(entry[3]);long size=Long.parseLong(entry[1]),offset=target.length();
        if(offset>size){target.delete();offset=0;}
        if(offset==size){verify(target,entry);return;}
        if(target.getParentFile().getUsableSpace()<size-offset+64000000)throw new IOException("Free more storage first.");
        for(int hop=0;hop<6;hop++){
            if(url==null||!allowed(url))throw new IOException("Unexpected model host");
            Request.Builder b=new Request.Builder().url(url).header("Accept-Encoding","identity");
            if(offset>0)b.header("Range","bytes="+offset+"-");
            active=client.newCall(b.build());
            if(stopped)throw new IOException("Paused");
            try(Response r=active.execute()){
                if(r.isRedirect()&&r.header("Location")!=null){url=url.resolve(r.header("Location"));continue;}
                boolean append=resumeAllowed(r.code(),offset,r.header("Content-Range"),size);
                try(FileOutputStream out=new FileOutputStream(target,append)){
                    InputStream in=r.body().byteStream();byte[] buf=new byte[131072];
                    long total=append?offset:0;int pct=-1;
                    for(int n;(n=in.read(buf))!=-1;){
                        if(stopped||(total+=n)>size)throw new IOException("Transfer interrupted");
                        out.write(buf,0,n);
                        int next=(int)(100*total/size);
                        if(next!=pct)progress.accept(pct=next);
                    }
                    if(total!=size)throw new IOException("Incomplete download");
                }
                verify(target,entry);return;
            }
        }
        throw new IOException("Too many redirects");
    }
    String page(String url,boolean search)throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        get(url,bytes,3000000);
        var doc=Jsoup.parse(bytes.toString("UTF-8"),url);
        if(!search){
            doc.select("nav,footer,script,style,form").remove();
            String body=doc.body().text();
            return doc.title()+"\n"+body.substring(0,Math.min(6000,body.length()));
        }
        StringBuilder list=new StringBuilder();
        for(Element a:doc.select("a.result__a")){
            HttpUrl target=HttpUrl.parse(a.absUrl("href"));
            if(target==null)continue;
            String dest=target.queryParameter("uddg");
            if(dest==null)dest=target.toString();
            if(dest.startsWith("https://"))list.append(a.text()).append("\n").append(dest).append("\n\n");
            if(list.length()>4000)break;
        }
        if(list.length()==0)throw new IOException("No results. DuckDuckGo may have blocked this request.");
        return list.toString();
    }
}
