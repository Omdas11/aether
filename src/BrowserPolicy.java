package dev.odstudios.aether;

import okhttp3.HttpUrl;
import java.net.*;
import java.util.*;

final class BrowserPolicy {
    // Exact DNS suffixes only. No downloaded rules or executable filter scripts.
    private static final Set<String> BLOCK=new HashSet<>(Arrays.asList(
        "doubleclick.net","googlesyndication.com","googleadservices.com","adservice.google.com",
        "googletagservices.com","googletagmanager.com","google-analytics.com","analytics.google.com",
        "adnxs.com","adsrvr.org","adsystem.com","amazon-adsystem.com","adform.net","adroll.com",
        "ads-twitter.com","ads.linkedin.com","ads.yahoo.com","ads.microsoft.com","bat.bing.com",
        "connect.facebook.net","analytics.twitter.com","analytics.tiktok.com","snap.licdn.com",
        "taboola.com","outbrain.com","criteo.com","criteo.net","pubmatic.com","rubiconproject.com",
        "openx.net","smartadserver.com","moatads.com","scorecardresearch.com","quantserve.com",
        "casalemedia.com","demdex.net","omtrdc.net","2mdn.net","yieldmo.com","bidswitch.net",
        "hotjar.com","hotjar.io","clarity.ms","fullstory.com","mouseflow.com","luckyorange.com",
        "mixpanel.com","segment.io","segment.com","amplitude.com","optimizely.com","kissmetrics.com",
        "plausible.io","matomo.cloud","heap.io","heapanalytics.com","newrelic.com","nr-data.net",
        "chartbeat.com","chartbeat.net","parsely.com","adjust.com","appsflyer.com","branch.io"));
    static boolean blocked(HttpUrl url){
        String host=url.host();
        for(String h=host;!h.isEmpty();){
            if(BLOCK.contains(h))return true;
            int dot=h.indexOf('.');
            if(dot<0)break;
            h=h.substring(dot+1);
        }
        String path=url.encodedPath().toLowerCase(Locale.ROOT);
        return path.startsWith("/ads/")||path.startsWith("/pagead/")||path.endsWith("/analytics.js")
            ||path.endsWith("/matomo.js")||path.equals("/tr")&&host.endsWith(".facebook.com");
    }
    static HttpUrl checked(String value){
        HttpUrl u=HttpUrl.parse(value);
        if(u==null||!u.isHttps()||u.port()!=443||!u.username().isEmpty()||!u.password().isEmpty())
            throw new IllegalArgumentException();
        TorFetcher.browserTarget("https://"+u.host()+"/",Collections.emptySet());
        if(blocked(u))throw new IllegalArgumentException();
        return u;
    }
    static List<InetAddress> publicOnly(String host)throws UnknownHostException{
        List<InetAddress> result=new ArrayList<>();
        for(InetAddress ip:InetAddress.getAllByName(host)){
            byte[] b=ip.getAddress();
            if(ip.isLoopbackAddress()||ip.isAnyLocalAddress()||ip.isLinkLocalAddress()||
                ip.isSiteLocalAddress()||ip.isMulticastAddress()||
                (b.length==16&&(b[0]&0xe0)!=0x20)||
                (b.length==4&&(b[0]==0||(b[0]==100&&(b[1]&192)==64))))continue;
            result.add(ip);
        }
        if(result.isEmpty())throw new UnknownHostException();
        return result;
    }
}
