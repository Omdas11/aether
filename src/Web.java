package dev.odstudios.aether;
import okhttp3.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

final class Web implements Cloud.Transport {
    private final OkHttpClient client;
    private volatile Call active;
    private volatile boolean stopped;
    Web(int mode){this(mode,0);}
    Web(int mode,int port) {
        if(mode==2 && port<=0)throw new IllegalStateException("Tor is not ready");
        if(mode!=1 && mode!=2)throw new IllegalStateException("Choose HTTPS or proxy first.");
        Proxy route=mode==2?new Proxy(Proxy.Type.SOCKS,new InetSocketAddress("127.0.0.1",port)):Proxy.NO_PROXY;
        client=new OkHttpClient.Builder().proxy(route).followRedirects(false)
            .connectTimeout(mode==2?45:12,TimeUnit.SECONDS).retryOnConnectionFailure(false).readTimeout(35,TimeUnit.SECONDS).build();
    }
    void cancel(){stopped=true; Call c=active;if(c!=null)c.cancel();}
    public String api(Request request)throws IOException{
        active=client.newBuilder().readTimeout(150,TimeUnit.SECONDS).build().newCall(request);
        if(stopped)throw new IOException("Stopped");
        try(Response r=active.execute()){
            if(r.isRedirect())throw new IOException("Sign-in or redirect required. Check endpoint credentials.");
            if(!r.isSuccessful())throw new IOException("HTTP "+r.code()+" • Check the server, path and credentials.");
            String body=r.peekBody(1048577).string();
            if(body.length()>1048576)throw new IOException("Response too large");
            return body;
        }
    }
    static HttpUrl check(String s) throws IOException {
        HttpUrl u=HttpUrl.parse(s);
        if(u==null||!u.isHttps()||!u.username().isEmpty()||!u.password().isEmpty())
            throw new IOException("Enter a valid HTTPS link without credentials.");
        return u;
    }
    void get(String link, OutputStream out,long limit) throws IOException {
        active=client.newCall(new Request.Builder().url(check(link)).header("User-Agent","Aether/0.4 Android").build());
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
    void model(String[] entry,File target,java.util.function.IntConsumer progress)throws Exception{
        HttpUrl url=check(entry[3]);
        long size=Long.parseLong(entry[1]);
        if(target.getParentFile().getUsableSpace()<size+64000000)throw new IOException("Free more storage first.");
        for(int hop=0;hop<6;hop++){
            if(url==null||!allowed(url))throw new IOException("Unexpected model host");
            active=client.newCall(new Request.Builder().url(url).header("Accept-Encoding","identity").build());
            if(stopped) throw new IOException("Stopped");
            try(Response r=active.execute()){
                if(r.isRedirect()&&r.header("Location")!=null){
                    url=url.resolve(r.header("Location"));continue;
                }
                if(r.code()!=200)throw new IOException("Hugging Face returned "+r.code());
                var digest=java.security.MessageDigest.getInstance("SHA-256");
                try(FileOutputStream out=new FileOutputStream(target)){
                    InputStream in=r.body().byteStream();byte[] buf=new byte[131072];
                    long total=0;int pct=-1;
                    for(int n;(n=in.read(buf))!=-1;){
                        if(stopped||(total+=n)>size)throw new IOException("Transfer interrupted");
                        digest.update(buf,0,n);out.write(buf,0,n);
                        int next=(int)(100*total/size);
                        if(next!=pct)progress.accept(pct=next);
                    }
                    if(total!=size)throw new IOException("Incomplete download");
                }
                String hex=String.format("%064x",new java.math.BigInteger(1,digest.digest()));
                if(!hex.equals(entry[2]))throw new IOException("Checksum mismatch. Model discarded.");
                return;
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
