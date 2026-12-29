package dev.odstudios.aether;

import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public class ProxyCheck {
    public static void main(String[] args)throws Exception{
        Web.route=2;
        try(ServerSocket server=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))){
            server.setSoTimeout(4000);
            CompletableFuture<String> observed=CompletableFuture.supplyAsync(()->{
                try(Socket socket=server.accept()){
                    socket.setSoTimeout(4000);
                    DataInputStream in=new DataInputStream(socket.getInputStream());
                    if(in.readUnsignedByte()!=5)throw new AssertionError("SOCKS version");
                    in.skipNBytes(in.readUnsignedByte());
                    socket.getOutputStream().write(new byte[]{5,0});
                    if(in.readInt()!=0x05010003)throw new AssertionError("Expected SOCKS hostname");
                    return new String(in.readNBytes(in.readUnsignedByte()),StandardCharsets.US_ASCII);
                }catch(IOException e){throw new UncheckedIOException(e);}
            });
            try{
                new Web(2,server.getLocalPort()).get("https://aether-test.invalid",new ByteArrayOutputStream(),256);
                throw new AssertionError("Closed proxy accepted");
            }catch(IOException expected){}
            if(!"aether-test.invalid".equals(observed.get(6,TimeUnit.SECONDS)))throw new AssertionError();
            System.out.println("Loopback SOCKS5 hostname handoff and failed transfer passed");
        }
    }
}
