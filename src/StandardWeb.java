package dev.odstudios.aether;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.widget.*;
import android.view.inputmethod.EditorInfo;
import android.net.Uri;

/** Direct browsing uses a distinct Chromium profile from the isolated reader. */
public final class StandardWeb extends Activity {
    static boolean initialized;
    WebView page;
    EditText address;
    static boolean allowed(Uri uri){
        String host=uri.getHost();
        return "https".equals(uri.getScheme())&&host!=null&&uri.getUserInfo()==null
            &&!host.toLowerCase(java.util.Locale.ROOT).replaceFirst("[.]$","").endsWith(".onion");
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        if(!initialized){WebView.setDataDirectorySuffix("normal");initialized=true;}
        LinearLayout column=new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar=new LinearLayout(this);
        address=new EditText(this);
        address.setSingleLine();
        address.setHint("Search or HTTPS address");
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setOnEditorActionListener((v,i,e)->{go();return true;});
        bar.addView(address,new LinearLayout.LayoutParams(0,-2,1));
        Button go=new Button(this);go.setText("Go");go.setOnClickListener(v->go());bar.addView(go);
        Button exit=new Button(this);exit.setText("Close");exit.setOnClickListener(v->finish());bar.addView(exit);
        column.addView(bar);
        page=new WebView(this);
        column.addView(page,new LinearLayout.LayoutParams(-1,0,1));
        if(getIntent().getBooleanExtra("secure",true))
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setDecorFitsSystemWindows(false);
        column.setOnApplyWindowInsetsListener((v,w)->{
            android.graphics.Insets in=w.getInsets(android.view.WindowInsets.Type.systemBars()
                |android.view.WindowInsets.Type.displayCutout()|android.view.WindowInsets.Type.ime());
            v.setPadding(in.left,in.top,in.right,in.bottom);return w;
        });
        LinearLayout actions=new LinearLayout(this);
        Button reload=new Button(this);reload.setText("Reload");reload.setOnClickListener(v->page.reload());actions.addView(reload);
        Button clear=new Button(this);clear.setText("Clear cookies & cache");actions.addView(clear);
        clear.setOnClickListener(v->new android.app.AlertDialog.Builder(this)
            .setTitle("Clear normal browser cookies and cache?")
            .setMessage("This signs you out of sites. Other site storage may remain.")
            .setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,i)->{
                page.stopLoading();page.clearCache(true);
                CookieManager.getInstance().removeAllCookies(done->{
                    CookieManager.getInstance().flush();finish();
                });
            }).show());
        column.addView(actions);
        setContentView(column);
        WebSettings cfg=page.getSettings();
        cfg.setJavaScriptEnabled(true);cfg.setDomStorageEnabled(true);
        cfg.setAllowContentAccess(false);cfg.setAllowFileAccess(false);
        cfg.setGeolocationEnabled(false);cfg.setUseWideViewPort(true);
        cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptThirdPartyCookies(page,true);
        page.setWebChromeClient(new WebChromeClient());
        page.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !allowed(r.getUrl());}
            public void onPageStarted(WebView v,String url,android.graphics.Bitmap icon){
                address.setText(url);address.setSelection(0);
            }
        });
        String url=getIntent().getStringExtra("url");
        if(url!=null&&allowed(Uri.parse(url)))page.loadUrl(url);
    }
    void go(){
        String value=address.getText().toString().trim();
        if(value.isEmpty())return;
        if(!value.contains("://"))value=value.contains(" ")||!value.contains(".")?
            "https://www.google.com/search?q="+Uri.encode(value):"https://"+value;
        if(!allowed(Uri.parse(value))){address.setError("Use an HTTPS site");return;}
        page.requestFocus();page.loadUrl(value);
    }
    public void onBackPressed(){if(page.canGoBack())page.goBack();else finish();}
    protected void onDestroy(){
        page.stopLoading();((android.view.ViewGroup)page.getParent()).removeView(page);page.destroy();super.onDestroy();
        // End background workers when leaving direct browsing.
        if(isFinishing())android.os.Process.killProcess(android.os.Process.myPid());
    }
}
