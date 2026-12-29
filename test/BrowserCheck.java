package dev.odstudios.aether;
public class BrowserCheck {
    public static void main(String[] args){
        for(String link:new String[]{"http://example.org","https://test.onion","https://localhost","https://192.168.0.1","file:///tmp","https://foo.doubleclick.net/x","https://GOOGLE-ANALYTICS.com","https://example.org/ads/ad","https://u:p@example.org","https://name.local/"}){
            try{BrowserPolicy.checked(link);throw new AssertionError(link);}catch(IllegalArgumentException expected){}
        }
        for(String host:new String[]{"example.org","notdoubleclick.net","host.example.com"})
            if(!BrowserPolicy.checked("https://"+host+"/").host().equals(host))throw new AssertionError();
        System.out.println("Direct browser HTTPS, address restrictions and blocker boundaries passed");
    }
}
