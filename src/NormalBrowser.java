package dev.odstudios.aether;

import android.view.*;
import android.widget.*;
import android.webkit.*;
import android.text.InputType;
import java.io.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import okhttp3.*;

/** Direct HTTPS only. No bridge to app data, chat, Android intents or the Tor browser. */
final class NormalBrowser {
    final Main app;
    final Main.Sheet window;
    final WebView view;
    final EditText address;
    final TextView shield;
    final AtomicInteger blocked=new AtomicInteger();
    final OkHttpClient client=new OkHttpClient.Builder().proxy(java.net.Proxy.NO_PROXY)
        .dns(BrowserPolicy::publicOnly).followRedirects(false).followSslRedirects(false)
        .callTimeout(30,TimeUnit.SECONDS).build();
    volatile boolean closed;
    String current="";
    int hops;

    static void open(Main a){
        if(a.mode!=1){
            Main.Sheet s=a.new Sheet("Isolated browser");
            s.block("This browser connects directly over HTTPS. Choose HTTPS in Connections to use it. For Tor, open the private browser.");
            s.item("Connections",a::choose);s.item("Private Tor browser",a.torPanel::open);s.show();return;
        }
        try{new NormalBrowser(a);}catch(RuntimeException e){a.notice("Android System WebView is unavailable.");}
    }
    NormalBrowser(Main a){
        app=a;window=a.new Sheet("Isolated browser");
        view=new WebView(app);
        address=window.field("Search or enter an HTTPS address",false);
        address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        address.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO|android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        address.setOnEditorActionListener((v,id,e)->{if(id==android.view.inputmethod.EditorInfo.IME_ACTION_GO){go();return true;}return false;});
        LinearLayout bar=app.line();window.add(bar);
        app.flex(bar,app.button("Back",()->{if(view.canGoBack())view.goBack();}));
        app.flex(bar,app.button("Next",()->{if(view.canGoForward())view.goForward();}));
        app.flex(bar,app.button("Reload",()->{hops=0;view.reload();}));
        Button go=app.button("Go",this::go);app.ripple(go,app.tint,18);app.flex(bar,go);
        shield=app.label("Direct HTTPS · Ads & trackers blocked · Scripts off",13,app.lavender);window.add(shield);
        ProgressBar progress=new ProgressBar(app,null,android.R.attr.progressBarStyleHorizontal);
        window.add(progress);
        window.list.addView(view,-1,Math.max(app.dp(350),app.getResources().getDisplayMetrics().heightPixels-app.dp(285)));
        view.setOnTouchListener((v,e)->{
            if(v.getParent()!=null)v.getParent().requestDisallowInterceptTouchEvent(e.getActionMasked()!=MotionEvent.ACTION_UP&&e.getActionMasked()!=MotionEvent.ACTION_CANCEL);
            return false;
        });
        WebSettings cfg=view.getSettings();
        cfg.setJavaScriptEnabled(false);cfg.setDomStorageEnabled(false);cfg.setGeolocationEnabled(false);
        cfg.setAllowFileAccess(false);cfg.setAllowContentAccess(false);cfg.setSupportMultipleWindows(false);
        cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);cfg.setCacheMode(WebSettings.LOAD_NO_CACHE);
        cfg.setBuiltInZoomControls(true);cfg.setDisplayZoomControls(false);cfg.setUseWideViewPort(true);cfg.setLoadWithOverviewMode(true);
        view.setSaveEnabled(false);view.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        CookieManager.getInstance().setAcceptThirdPartyCookies(view,false);
        view.setDownloadListener((u,b,c,d,e)->shield.setText("Downloads disabled"));
        view.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
        view.setOnLongClickListener(v->true);
        view.setWebChromeClient(new WebChromeClient(){
            public void onProgressChanged(WebView v,int n){progress.setProgress(n);progress.setVisibility(n>=100?View.INVISIBLE:View.VISIBLE);}
            public void onPermissionRequest(PermissionRequest r){r.deny();}
        });
        view.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
                try{BrowserPolicy.checked(r.getUrl().toString());if(r.hasGesture())hops=0;return !active();}
                catch(Exception invalid){deny();return true;}
            }
            public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
                if(!active()||!"GET".equals(r.getMethod()))return deny();
                try{return load(BrowserPolicy.checked(r.getUrl().toString()),r.isForMainFrame());}
                catch(Exception failure){return deny();}
            }
            public void onPageStarted(WebView v,String url,android.graphics.Bitmap icon){
                current=url;address.setText(url);address.setSelection(0);update();
            }
            public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){
                if(r.isForMainFrame())shield.setText("Could not load this page securely");
            }
        });
        window.setOnDismissListener(d->close());
        window.show();address.requestFocus();
    }
    boolean active(){return !closed&&Web.route==1;}
    void update(){
        if(closed)return;
        HttpUrl u=HttpUrl.parse(current);
        shield.setText((u==null?"Direct HTTPS":u.host())+"  ·  "+blocked.get()+" blocked  ·  JS off");
    }
    void go(){
        String s=address.getText().toString().trim();
        if(s.isEmpty()||!active())return;
        if(s.regionMatches(true,0,"http://",0,7))s="https://"+s.substring(7);
        if(!s.contains("://")){
            if(s.contains(" ")||!s.contains("."))s="https://html.duckduckgo.com/html/?q="+android.net.Uri.encode(s);
            else s="https://"+s;
        }
        try{
            HttpUrl url=BrowserPolicy.checked(s);hops=0;
            view.requestFocus();view.loadUrl(url.toString());
        }catch(Exception e){shield.setText("Blocked address · Use a public HTTPS site");}
    }
    WebResourceResponse deny(){
        blocked.incrementAndGet();view.post(this::update);
        return new WebResourceResponse("text/plain","UTF-8",403,"Blocked",Collections.emptyMap(),
            new ByteArrayInputStream("Request blocked or unavailable".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }
    WebResourceResponse load(HttpUrl url,boolean main)throws IOException{
        for(int i=0;i<8&&active();i++){
            Request req=new Request.Builder().url(url).header("User-Agent","Mozilla/5.0 (Android 12; Mobile; rv:128.0) Gecko/128.0 Firefox/128.0")
                .header("Sec-GPC","1").header("DNT","1").build();
            Response response=client.newCall(req).execute();
            if(response.isRedirect()){
                String dest=response.header("Location");response.close();
                if(dest==null)return deny();
                HttpUrl next=url.resolve(dest);
                if(next==null)return deny();
                url=BrowserPolicy.checked(next.toString());
                if(main){
                    String start=req.url().toString(),target=url.toString();
                    view.post(()->{if(active()&&hops++<8&&start.equals(current))view.loadUrl(target);});
                    return new WebResourceResponse("text/plain","UTF-8",204,"Redirect",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
                }
                continue;
            }
            ResponseBody body=response.body();MediaType type=body.contentType();
            if(!active()||type==null||response.code()<200||response.code()>=300||response.header("Content-Disposition","").startsWith("attachment")){
                response.close();return deny();
            }
            String mime=type.type()+"/"+type.subtype();
            Map<String,String> headers=new HashMap<>();
            headers.put("Cache-Control","no-store");headers.put("Referrer-Policy","no-referrer");
            headers.put("Content-Security-Policy","default-src 'none'; style-src https: 'unsafe-inline'; img-src https: data:; font-src https:; form-action https:; base-uri 'self'");
            String sitePolicy=response.header("Content-Security-Policy");
            if(sitePolicy!=null)headers.put("Content-Security-Policy",headers.get("Content-Security-Policy")+", "+sitePolicy);
            if(!active()){response.close();return deny();}
            return new WebResourceResponse(mime,type.charset()==null?null:type.charset().name(),200,"OK",headers,body.byteStream());
        }
        return deny();
    }
    void close(){
        if(closed)return;
        closed=true;client.dispatcher().cancelAll();client.connectionPool().evictAll();
        view.stopLoading();view.clearHistory();window.list.removeView(view);view.destroy();
    }
}
