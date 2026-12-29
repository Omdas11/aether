package dev.odstudios.aether;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import static java.nio.charset.StandardCharsets.US_ASCII;
import static dev.odstudios.aether.TorCheck.*;

public class TorProxyCheck {
    public static void main(String[] args)throws Exception{
        try(ServerSocket server=new ServerSocket(0,4,InetAddress.getByName("127.0.0.1"))){
            server.setSoTimeout(3000);
            String proxy="socks5h://127.0.0.1:"+server.getLocalPort();
            Set<String> hosts=Collections.singleton(HOST);
            reject(()->new TorFetcher().fetch(false,proxy,hosts,URL,8000));
            reject(()->new TorFetcher().fetch(true,proxy,Collections.emptySet(),URL,8000));
            CompletableFuture<Void> mock=CompletableFuture.runAsync(()->{
                try{
                    for(int pass=0;pass<5;pass++)try(Socket s=server.accept()){
                        s.setSoTimeout(3000);
                        DataInputStream in=new DataInputStream(s.getInputStream());
                        check(Arrays.equals(in.readNBytes(3),new byte[]{5,1,0}));
                        OutputStream out=s.getOutputStream();out.write(new byte[]{5,0});
                        if(pass==0){check(in.read()==-1);continue;}
                        check(in.readInt()==0x05010003);
                        String host=new String(in.readNBytes(in.readUnsignedByte()),US_ASCII);
                        if(pass==4){
                            check(host.equals("example.org")&&in.readUnsignedShort()==443);
                            out.write(new byte[]{5,0,0,1,0,0,0,0,0,0});
                            check(in.readUnsignedByte()==22);
                            continue;
                        }
                        check(host.equals(HOST));
                        check(in.readUnsignedShort()==80);
                        out.write(new byte[]{5,0,0,1,0,0,0,0,0,0});
                        BufferedReader r=new BufferedReader(new InputStreamReader(in,US_ASCII));
                        check(r.readLine().equals("GET /post?q=test HTTP/1.1"));
                        check(r.readLine().equals("Host: "+HOST));
                        check(r.readLine().startsWith("User-Agent: Mozilla/"));
                        check(r.readLine().startsWith("Accept: text/"));
                        check(r.readLine().equals("Accept-Encoding: identity"));
                        check(r.readLine().equals("Connection: close")&&r.readLine().isEmpty());
                        if(pass==3){check(in.read()==-1);continue;}
                        String reply=pass==1?"HTTP/1.1 200 OK\r\nContent-Type: text/html\r\n\r\n<h1>Title</h1><script>secret</script><a href='/next'>Next</a><a href='javascript:void(0)'>Bad</a><a href='https://example.org'>Public</a>":
                            "HTTP/1.1 302 Found\r\nLocation: https://example.org/\r\n\r\n";
                        out.write(reply.getBytes(US_ASCII));
                    }
                }catch(IOException e){throw new UncheckedIOException(e);}
            });
            new TorFetcher().test(proxy);
            Set<String> links=new HashSet<>();
            check(new TorFetcher().browse(proxy,hosts,URL,8000,links).equals("Title NextBadPublic"));
            check(links.equals(Set.of("http://"+HOST+"/next","https://example.org")));
            reject(()->new TorFetcher().fetch(true,proxy,hosts,URL,8000));
            reject(()->new TorFetcher(300).fetch(true,proxy,hosts,URL,8000));
            reject(()->new TorFetcher().browse(proxy,hosts,"https://example.org/",8000,links));
            mock.get(5,TimeUnit.SECONDS);
            System.out.println("SOCKS5 test-only greeting, hostname, one GET, denied requests, redirect and deadline passed");
        }
    }
}
