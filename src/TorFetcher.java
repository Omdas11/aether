package dev.odstudios.aether;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.net.ssl.*;

/** One socket per request. Only a numeric loopback address is ever connected.
 * Explicit SOCKS5 DOMAIN framing avoids platform proxy selectors and DNS. */
final class TorFetcher {
    static final String DEFAULT="socks5h://127.0.0.1:9050";
    static final int MAX_BYTES=1_000_000;
    private final Socket socket=new Socket(Proxy.NO_PROXY);
    private volatile boolean cancelled;
    private final int timeout;
    TorFetcher(){this(15000);}
    TorFetcher(int timeout){this.timeout=timeout;}

    static String domain(String name){
        if(!name.matches("[a-zA-Z2-7]{56}\\.([oO][nN][iI][oO][nN])"))
            throw new IllegalArgumentException("Enter a v3 hostname with exactly 56 base32 characters and .onion");
        return name.toLowerCase(Locale.ROOT);
    }
    static int port(String proxy){
        if(proxy.matches("socks5h://127\\.0\\.0\\.1:[1-9][0-9]{0,4}")){
            int p=Integer.parseInt(proxy.substring(proxy.lastIndexOf(':')+1));
            if(p<=65535)return p;
        }
        throw new IllegalArgumentException("Use socks5h://127.0.0.1:port (1–65535)");
    }
    static String route(boolean external,int mode,int listener,boolean installed,String custom){
        if(!external){
            if(mode!=2||listener<1||listener>65535)throw new IllegalArgumentException("Built-in Tor is not ready.");
            return "socks5h://127.0.0.1:"+listener;
        }
        int selected=port(custom);
        if(!installed)throw new IllegalArgumentException("Install Orbot and start its Tor daemon.");
        if(mode==2&&(listener<1||listener==selected))
            throw new IllegalArgumentException("Wait for built-in Tor or choose a distinct Orbot port.");
        return custom;
    }
    static URI target(String url,Set<String> allowed){
        if(url.length()>4096||!url.matches("(?i)https?://[a-z2-7]{56}\\.onion(?::[1-9][0-9]{0,4})?(?:[/?][^#]*)?"))
            throw new IllegalArgumentException("Use an HTTP or HTTPS v3 onion URL without credentials or fragments.");
        URI u=URI.create(url);
        if(u.getHost()==null||u.getPort()>65535||!allowed.contains(domain(u.getHost())))
            throw new IllegalArgumentException("Approve this exact domain in Tor / Privacy first.");
        return u;
    }
    static URI browserTarget(String url,Set<String> approved){
        if(url.length()>4096)throw new IllegalArgumentException();
        URI u=URI.create(url);
        String h=u.getHost()==null?"":u.getHost().toLowerCase(Locale.ROOT);
        if(h.endsWith(".onion"))return target(url,approved);
        if(!"https".equalsIgnoreCase(u.getScheme())||u.getRawUserInfo()!=null||u.getRawFragment()!=null
            ||(u.getPort()!=-1&&u.getPort()!=443)||h.length()>253
            ||!h.matches("(?:[a-z0-9-]{1,63}[.])+[a-z]{2,63}")
            ||h.matches(".*[.](local|localhost|internal|lan|home|arpa|test|invalid)"))
            throw new IllegalArgumentException("Use public HTTPS or an approved onion address.");
        return u;
    }
    void cancel(){
        cancelled=true;
        try{socket.close();}catch(IOException ignored){}
    }
    void test(String proxy)throws IOException{exchange(port(proxy),null,0,null);}
    String fetch(boolean enabled,String proxy,Set<String> allowed,String url,int limit)throws IOException{
        if(!enabled||limit<1||limit>32000)throw new IOException("Reader disabled or invalid limit");
        URI uri=target(url,allowed);
        return exchange(port(proxy),uri,limit,null);
    }
    final BrowserPage page=new BrowserPage();
    String browse(String proxy,Set<String> allowed,String url,int limit,Set<String> links)throws IOException{
        URI uri=browserTarget(url,allowed);
        return exchange(port(proxy),uri,limit,doc->page.render(doc,href->{
            if(href.length()>2048||href.startsWith("#")||href.isEmpty())return null;
            try{
                String dest=uri.resolve(href).toASCIIString().split("#",2)[0];
                String checked=browserTarget(dest,allowed).toASCIIString();
                if(links.size()<24)links.add(checked);return checked;
            }catch(IllegalArgumentException ignored){return null;}
        }));
    }
    private String exchange(int port,URI uri,int limit,java.util.function.Consumer<org.jsoup.nodes.Document> links)throws IOException{
        Timer timer=new Timer(true);
        timer.schedule(new TimerTask(){public void run(){cancel();}},timeout);
        byte[] body=null;
        try{
            socket.connect(new InetSocketAddress(InetAddress.getByAddress(new byte[]{127,0,0,1}),port),timeout);
            socket.setSoTimeout(timeout);
            DataInputStream in=new DataInputStream(socket.getInputStream());
            DataOutputStream out=new DataOutputStream(socket.getOutputStream());
            out.write(new byte[]{5,1,0});
            if(in.readUnsignedShort()!=0x0500)throw new IOException("SOCKS5 greeting rejected");
            if(uri==null)return "";
            String host=uri.getHost().toLowerCase(Locale.ROOT);
            boolean secure=uri.getScheme().equalsIgnoreCase("https");
            int destination=uri.getPort()<0?(secure?443:80):uri.getPort();
            out.writeInt(0x05010003);out.writeByte(host.length());out.writeBytes(host);out.writeShort(destination);
            if(in.readUnsignedShort()!=0x0500||in.readUnsignedByte()!=0)throw new IOException("SOCKS5 rejected connection");
            int type=in.readUnsignedByte();
            int len=type==1?4:type==4?16:type==3?in.readUnsignedByte():0;
            if(len==0)throw new IOException("Invalid SOCKS5 reply");
            in.readFully(new byte[len+2]);
            Socket connection=socket;
            if(secure){
                SSLContext context;
                try{context=SSLContext.getInstance("TLS");context.init(null,null,null);}
                catch(java.security.GeneralSecurityException e){throw new IOException("TLS unavailable");}
                SSLSocket tls=(SSLSocket)context.getSocketFactory().createSocket(socket,host,destination,true);
                SSLParameters p=tls.getSSLParameters();
                p.setEndpointIdentificationAlgorithm("HTTPS");
                p.setServerNames(Collections.singletonList(new SNIHostName(host)));
                tls.setSSLParameters(p);tls.startHandshake();
                connection=tls;
            }
            try(Socket active=connection){
                URI ascii=URI.create(uri.toASCIIString());
                String path=ascii.getRawPath().isEmpty()?"/":ascii.getRawPath();
                if(ascii.getRawQuery()!=null)path+="?"+ascii.getRawQuery();
                String request="GET "+path+" HTTP/1.1\r\nHost: "+host+(uri.getPort()<0?"":":"+destination)
                    +"\r\nUser-Agent: Mozilla/5.0 (Android 12; Mobile; rv:128.0) Gecko/128.0 Firefox/128.0\r\nAccept: text/html, text/plain\r\nAccept-Encoding: identity\r\nConnection: close\r\n\r\n";
                active.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
                active.getOutputStream().flush();
                body=read(new BufferedInputStream(active.getInputStream()));
            }
            if(cancelled)throw new InterruptedIOException();
            timer.cancel();
            return TorText.clean(body,limit,links);
        }finally{
            timer.cancel();socket.close();
            if(body!=null)Arrays.fill(body,(byte)0);
        }
    }

    // Bounded HTTP/1.x subset. No redirects, cookies, credentials, decompression or upgrades.
    private static String line(InputStream in,int[] budget)throws IOException{
        StringBuilder b=new StringBuilder();
        while(--budget[0]>=0&&b.length()<8192){
            int c=in.read();
            if(c=='\r'&&in.read()=='\n')return b.toString();
            if(c<32||c>126)throw new IOException("Malformed header");
            b.append((char)c);
        }
        throw new IOException("Header limit");
    }
    static byte[] read(InputStream in)throws IOException{
        int[] budget={32768};
        if(!line(in,budget).matches("HTTP/1\\.[01] 200(?: .*)?"))throw new IOException("Only HTTP 200 accepted");
        Map<String,String> headers=new HashMap<>();
        while(true){
            String row=line(in,budget);
            if(row.isEmpty())break;
            int colon=row.indexOf(':');
            if(colon<1)throw new IOException("Malformed header");
            String key=row.substring(0,colon).toLowerCase(Locale.ROOT);
            if(!key.matches("[a-z0-9_-]+"))throw new IOException("Malformed name");
            if(!Arrays.asList("content-type","content-length","transfer-encoding","content-encoding","content-disposition","upgrade").contains(key))continue;
            if(headers.put(key,row.substring(colon+1).trim().toLowerCase(Locale.ROOT))!=null)throw new IOException("Ambiguous headers");
        }
        if(!headers.getOrDefault("content-type","").matches("text/(html|plain)(?: *; *charset *= *(?:utf-8|utf8|us-ascii|\"utf-8\"))?")
            ||headers.containsKey("content-disposition")||headers.containsKey("upgrade")
            ||!"identity".equals(headers.getOrDefault("content-encoding","identity")))throw new IOException("Only UTF-8 text accepted");
        String length=headers.get("content-length"),transfer=headers.get("transfer-encoding");
        if(transfer!=null&&(!transfer.equals("chunked")||length!=null))throw new IOException("Invalid framing");
        if(length!=null&&(!length.matches("[0-9]{1,7}")||Integer.parseInt(length)>MAX_BYTES))throw new IOException("Invalid length");
        byte[] data=new byte[MAX_BYTES+1];
        try{
            int used=0;
            DataInputStream stream=new DataInputStream(in);
            if(transfer!=null){
                while(true){
                    String hex=line(in,budget);
                    if(!hex.matches("[0-9a-fA-F]{1,7}"))throw new IOException("Bad chunk");
                    int size=Integer.parseInt(hex,16);
                    if(used+size>MAX_BYTES)throw new IOException("Too large");
                    stream.readFully(data,used,size);used+=size;
                    if(!line(in,budget).isEmpty())throw new IOException("Invalid chunk ending");
                    if(size==0)break;
                }
            }else if(length!=null){
                used=Integer.parseInt(length);stream.readFully(data,0,used);
            }else{
                int n;
                while((n=in.read(data,used,data.length-used))!=-1){
                    used+=n;if(used>MAX_BYTES)throw new IOException("Too large");
                }
            }
            return Arrays.copyOf(data,used);
        }finally{Arrays.fill(data,(byte)0);}
    }
}
