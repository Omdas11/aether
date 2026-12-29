package dev.odstudios.aether;

import android.webkit.*;
import android.view.*;
import java.io.ByteArrayInputStream;
import java.util.function.Consumer;

final class ChromiumView extends WebView {
    ChromiumView(Main app,BrowserPage page,Consumer<String> visit){
        super(app);
        setSaveEnabled(false);setSaveFromParentEnabled(false);
        setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        setImportantForContentCapture(IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
        setOnLongClickListener(v->true);
        setDownloadListener((url,agent,disposition,mime,size)->{});
        WebSettings cfg=getSettings();
        cfg.setJavaScriptEnabled(false);cfg.setDomStorageEnabled(false);
        cfg.setAllowFileAccess(false);cfg.setAllowContentAccess(false);
        cfg.setBlockNetworkLoads(true);cfg.setBlockNetworkImage(true);
        cfg.setCacheMode(WebSettings.LOAD_NO_CACHE);cfg.setSaveFormData(false);
        cfg.setSupportZoom(true);cfg.setBuiltInZoomControls(true);cfg.setDisplayZoomControls(false);
        cfg.setSupportMultipleWindows(false);cfg.setGeolocationEnabled(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(this,false);
        setOnTouchListener((v,event)->{
            if(v.getParent()!=null)v.getParent().requestDisallowInterceptTouchEvent(event.getActionMasked()!=MotionEvent.ACTION_UP&&event.getActionMasked()!=MotionEvent.ACTION_CANCEL);
            return false;
        });
        setWebViewClient(new WebViewClient(){
            public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest req){
                return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
            }
            public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest req){
                String url=req.getUrl().toString();
                if(req.isForMainFrame()&&req.hasGesture()&&url.startsWith(BrowserPage.BASE)){
                    String token=url.substring(BrowserPage.BASE.length());
                    if(token.matches("[0-9]{1,3}")){
                        int i=Integer.parseInt(token);
                        if(i<page.targets.size())post(()->{if(isAttachedToWindow())visit.accept(page.targets.get(i));});
                    }
                }
                return true;
            }
        });
        loadDataWithBaseURL("https://reader.invalid/",page.html,"text/html","UTF-8","about:blank");
    }
    void dispose(){
        stopLoading();clearHistory();setWebViewClient(new WebViewClient());
        if(getParent()!=null)((ViewGroup)getParent()).removeView(this);
        destroy();
    }
}
