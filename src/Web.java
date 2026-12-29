package dev.odstudios.aether;
import okhttp3.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

final class Web {
    private final OkHttpClient client;
    private volatile Call active;
    private volatile boolean stopped;
    Web(int mode) {
        if(mode!=1 && mode!=2)throw new IllegalStateException("Choose HTTPS or proxy first.");
        Proxy route=mode==2?new Proxy(Proxy.Type.SOCKS,new InetSocketAddress("127.0.0.1",9050)):Proxy.NO_PROXY;
        client=new OkHttpClient.Builder().proxy(route).followRedirects(false)
            .retryOnConnectionFailure(false).readTimeout(35,TimeUnit.SECONDS).build();
    }
    void cancel(){stopped=true; Call c=active;if(c!=null)c.cancel();}
    static HttpUrl check(String s) throws IOException {
        HttpUrl u=HttpUrl.parse(s);
        if(u==null||!u.isHttps()||!u.username().isEmpty()||!u.password().isEmpty())
            throw new IOException("Enter a valid HTTPS link without credentials.");
        return u;
    }
    void get(String link, OutputStream out,long limit) throws IOException {
        active=client.newCall(new Request.Builder().url(check(link)).header("User-Agent","Aether/0.1 Android").build());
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
