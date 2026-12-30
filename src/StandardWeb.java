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
    ValueCallback<Uri[]> files;
    android.view.View video;
    WebChromeClient.CustomViewCallback done;
    LinearLayout column;
    void endVideo(){
        if(video==null)return;
        ((android.view.ViewGroup)video.getParent()).removeView(video);video=null;
        column.setVisibility(android.view.View.VISIBLE);done.onCustomViewHidden();done=null;
    }
    protected void onActivityResult(int id,int code,android.content.Intent data){
        super.onActivityResult(id,code,data);
        if(id!=51||files==null)return;
        java.util.ArrayList<Uri> chosen=new java.util.ArrayList<>();
        if(code==RESULT_OK&&data!=null){
            android.content.ClipData clip=data.getClipData();
            if(clip!=null)for(int i=0;i<clip.getItemCount();i++)chosen.add(clip.getItemAt(i).getUri());
            else chosen.add(data.getData());
        }
        chosen.removeIf(u->u==null||!"content".equals(u.getScheme()));
        ValueCallback<Uri[]> callback=files;files=null;
        callback.onReceiveValue(chosen.isEmpty()?null:chosen.toArray(new Uri[0]));
    }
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
        column=new LinearLayout(this);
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
        Button desktop=new Button(this);desktop.setText("Desktop");
        String mobile=page.getSettings().getUserAgentString();
        desktop.setOnClickListener(v->{
            boolean full=desktop.getText().equals("Desktop");
            page.getSettings().setUserAgentString(full?mobile.replaceFirst("[(][^)]*[)]","(X11; Linux x86_64)").replace(" Mobile",""):mobile);
            desktop.setText(full?"Mobile":"Desktop");page.reload();
        });actions.addView(desktop);
        HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.addView(actions);column.addView(scroll);
        setContentView(column);
        WebSettings cfg=page.getSettings();
        cfg.setJavaScriptEnabled(true);cfg.setDomStorageEnabled(true);
        cfg.setAllowContentAccess(false);cfg.setAllowFileAccess(false);
        cfg.setGeolocationEnabled(false);cfg.setUseWideViewPort(true);
        cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptThirdPartyCookies(page,true);
        cfg.setBuiltInZoomControls(true);cfg.setDisplayZoomControls(false);cfg.setLoadWithOverviewMode(true);
        cfg.setMediaPlaybackRequiresUserGesture(true);
        page.setWebChromeClient(new WebChromeClient(){
            public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams params){
                if(files!=null)files.onReceiveValue(null);
                files=cb;
                android.content.Intent pick=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(android.content.Intent.CATEGORY_OPENABLE).setType("*/*")
                    .putExtra(android.content.Intent.EXTRA_ALLOW_MULTIPLE,params.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE);
                try{startActivityForResult(pick,51);}
                catch(android.content.ActivityNotFoundException e){files=null;cb.onReceiveValue(null);}
                return true;
            }
            public void onShowCustomView(android.view.View v,CustomViewCallback callback){
                if(video!=null){callback.onCustomViewHidden();return;}
                video=v;done=callback;column.setVisibility(android.view.View.GONE);
                addContentView(v,new android.view.ViewGroup.LayoutParams(-1,-1));
            }
            public void onHideCustomView(){endVideo();}
        });
        page.setDownloadListener((link,agent,disposition,mime,length)->{
            Uri uri=Uri.parse(link);
            if(!allowed(uri)){Toast.makeText(this,"Only direct HTTPS downloads are supported",Toast.LENGTH_SHORT).show();return;}
            String name=URLUtil.guessFileName(link,disposition,mime).replaceAll("[^A-Za-z0-9_.-]","_");
            new android.app.AlertDialog.Builder(this).setTitle("Download "+name+"?")
                .setMessage("Android Download Manager will download from "+uri.getHost()+" independently of Aether. Private downloads may require another sign-in.")
                .setNegativeButton("Cancel",null).setPositiveButton("Download",(d,i)->{
                    try{
                        android.app.DownloadManager.Request req=new android.app.DownloadManager.Request(uri)
                            .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            .setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS,name);
                        getSystemService(android.app.DownloadManager.class).enqueue(req);
                    }catch(RuntimeException e){Toast.makeText(this,"Download unavailable",Toast.LENGTH_SHORT).show();}
                }).show();
        });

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
    public void onBackPressed(){if(video!=null)endVideo();else if(page.canGoBack())page.goBack();else finish();}
    protected void onDestroy(){
        if(files!=null)files.onReceiveValue(null);endVideo();
        page.stopLoading();((android.view.ViewGroup)page.getParent()).removeView(page);page.destroy();super.onDestroy();
        // End background workers when leaving direct browsing.
        if(isFinishing())android.os.Process.killProcess(android.os.Process.myPid());
    }
}
