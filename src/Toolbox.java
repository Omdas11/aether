package dev.odstudios.aether;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.zip.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import com.google.zxing.*;
import com.google.zxing.common.*;

final class Toolbox {
    final Main a;
    final Main.Sheet s;
    final ContentResolver resolver;
    static final String[] names={"PDF maker","Compress image","Crop image","QR codes","Font styles","Age calculator","Encryption","File type","ZIP archives"};
    static final String[] notes={"Gallery to PDF","JPEG quality","Aspect ratios","Create or read","Unicode text","Date difference","AES, SHA & more","Check headers","Pack or extract"};
    static final int[] icons={R.drawable.ic_description,R.drawable.ic_download,R.drawable.ic_tune,R.drawable.ic_hub,R.drawable.ic_auto_awesome,R.drawable.ic_insights,R.drawable.ic_lock,R.drawable.ic_info,R.drawable.ic_memory};
    TextView status,output;
    ImageView preview;
    Future<?> job;
    Consumer<List<Uri>> pending;
    Toolbox(Main a,int id){
        this.a=a;resolver=a.getContentResolver();s=a.new Sheet(id<0?"Offline tools":names[id]);
        if(id<0)home();
        else{
            String key="tool.favorite."+id;
            Button star=a.button("",()->{});star.setTextSize(22);
            Runnable paint=()->{boolean on=a.prefs.getBoolean(key,false);star.setText(on?"★":"☆");star.setContentDescription(on?"Remove favorite":"Add favorite");};
            star.setOnClickListener(v->{a.prefs.edit().putBoolean(key,!a.prefs.getBoolean(key,false)).apply();paint.run();if(a.dashboard!=null)a.dashboard.redraw.run();});
            paint.run();s.header.addView(star,a.dp(48),a.dp(48));
            status=a.label("",13,a.aqua);s.add(status);
            switch(id){
                case 0:pdf();break;
                case 1:case 2:photo(id==2);break;
                case 3:qr();break;
                case 4:fonts();break;
                case 5:age();break;
                case 6:crypto();break;
                case 7:identify();break;
                case 8:zip();break;
            }
            s.setOnDismissListener(d->{if(job!=null)job.cancel(true);if(a.picker==this)a.picker=null;pending=null;});
        }
        s.show();
    }
    void home(){
        LinearLayout meta=a.line();
        meta.addView(a.glyph(R.drawable.ic_lock,a.lavender),a.dp(18),a.dp(18));
        a.flex(meta,a.label("On device  ·  "+a.size(a.getFilesDir().getUsableSpace())+" free",13,a.muted));
        s.add(meta);
        EditText search=s.field("Search nine tools",false);
        LinearLayout grid=a.stack(0,0);s.add(grid);
        Runnable render=()->{
            grid.removeAllViews();
            String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
            String[] categories={"Favorites","Images & documents","Text & utilities","Files & privacy"};
            int[][] groups={{0,1,2,3,4,5,6,7,8},{0,1,2,3},{4,5},{6,7,8}};
            for(int group=0;group<groups.length;group++){
                List<Integer> matches=new ArrayList<>();
                for(int i:groups[group]){
                    boolean starred=a.prefs.getBoolean("tool.favorite."+i,false);
                    if(starred!=(group==0))continue;
                    if((names[i]+" "+notes[i]).toLowerCase(Locale.ROOT).contains(q))matches.add(i);
                }
                if(matches.isEmpty())continue;
                TextView section=a.heading(categories[group],17);
                section.setPadding(a.dp(4),a.dp(16),0,a.dp(8));grid.addView(section);
                LinearLayout row=null;
                for(int k:matches){
                    if(row==null){row=a.line();grid.addView(row);}
                    LinearLayout card=a.stack(a.panel,22);
                    card.setPadding(a.dp(12),a.dp(12),a.dp(10),a.dp(12));a.ripple(card,a.panel,22);
                    int color=new int[]{a.aqua,a.lavender,a.gold}[k%3];
                    LinearLayout top=a.line();
                    ImageView icon=a.glyph(icons[k],color);int pad=a.dp(9);
                    icon.setPadding(pad,pad,pad,pad);icon.setBackground(a.shape((color&0xffffff)|0x22000000,15));
                    top.addView(icon,a.dp(42),a.dp(42));
                    a.flex(top,new Space(a));
                    Button star=a.button(group==0?"★":"☆",()->{
                        String key="tool.favorite."+k;
                        a.prefs.edit().putBoolean(key,!a.prefs.getBoolean(key,false)).apply();redraw.run();
                    });
                    star.setContentDescription((group==0?"Unpin ":"Pin ")+names[k]);
                    star.setTextColor(group==0?a.gold:a.muted);star.setTextSize(22);star.setPadding(0,0,0,0);a.ripple(star,0,22);
                    top.addView(star,a.dp(44),a.dp(44));card.addView(top);
                    TextView title=a.heading(names[k],15),note=a.label(notes[k],12,a.muted);
                    title.setPadding(0,a.dp(10),0,a.dp(3));note.setPadding(0,0,0,0);
                    card.addView(title);card.addView(note);
                    card.setOnClickListener(v->new Toolbox(a,k));
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);
                    lp.setMargins(a.dp(4),a.dp(4),a.dp(4),a.dp(4));row.addView(card,lp);
                    if(row.getChildCount()==2)row=null;
                }
            }
            if(grid.getChildCount()==0)grid.addView(a.label("No matching tools",14,a.muted));
        };
        redraw=render;render.run();
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void onTextChanged(CharSequence t,int start,int before,int count){render.run();}
            public void beforeTextChanged(CharSequence t,int start,int count,int after){}
            public void afterTextChanged(android.text.Editable e){}
        });
        a.dashboard=this;
        s.setOnDismissListener(d->{if(a.dashboard==this)a.dashboard=null;});
    }
    Runnable redraw;
    Button action(String text,Runnable fn){Button b=a.button(text,fn);s.add(b);return b;}
    void message(String text){status.setText(text);}
    void result(){
        output=s.block("");output.setHint("Result");output.setTextIsSelectable(true);output.setTextColor(a.fg);
        action("Copy result",()->a.copyText(output.getText().toString(),"Copied"));
    }
    EditText text(String hint){
        EditText t=s.field(hint,false);t.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        t.setSingleLine(false);t.setMaxLines(5);return t;
    }
    interface Work {Runnable run()throws Exception;}
    void work(Work work){
        if(a.busy){message("Finish the current chat task first.");return;}
        if(job!=null){message("A task is already running.");return;}
        message("Working…   ·   Back cancels");
        job=a.worker.submit(()->{
            try{
                Runnable done=work.run();
                a.runOnUiThread(()->{if(s.isShowing()){job=null;message("Done");done.run();}});
            }catch(Exception|OutOfMemoryError e){
                String reason=e instanceof java.security.GeneralSecurityException?"Check the password and encrypted data.":
                    e instanceof ReaderException?"No QR code found. Try a clearer image.":
                    e instanceof IllegalArgumentException?"Check your input and try again.":
                    "Unable to finish. Check format, size and available storage.";
                a.runOnUiThread(()->{if(s.isShowing()){job=null;message(reason);}});
            }
        });
    }
    void launch(Intent i,Consumer<List<Uri>> done){
        if(job!=null){message("Wait for the current task.");return;}
        pending=done;a.picker=this;
        try{a.startActivityForResult(i.putExtra(Intent.EXTRA_LOCAL_ONLY,true),81);}
        catch(ActivityNotFoundException e){pending=null;a.picker=null;message("No local picker available.");}
    }
    void pick(String mime,boolean multi,Consumer<List<Uri>> done){
        launch(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,multi),done);
    }
    void receive(Intent data){
        if(!s.isShowing()||data==null||pending==null)return;
        List<Uri> files=new ArrayList<>();ClipData clip=data.getClipData();
        if(clip!=null&&clip.getItemCount()>100){message("Choose up to 100 files.");return;}
        if(clip!=null)for(int i=0;i<clip.getItemCount();i++)files.add(clip.getItemAt(i).getUri());
        else files.add(data.getData());
        if(files.isEmpty()||files.size()>100){message("Choose 1–100 files.");return;}
        for(Uri u:files)if(u==null||!"content".equals(u.getScheme())){message("Choose local documents.");return;}
        Consumer<List<Uri>> done=pending;pending=null;done.accept(files);
    }
    InputStream read(Uri u)throws IOException{return new BufferedInputStream(Objects.requireNonNull(resolver.openInputStream(u)));}
    OutputStream write(Uri u)throws IOException{return new BufferedOutputStream(Objects.requireNonNull(resolver.openOutputStream(u,"wt")));}
    interface Writer {void save(OutputStream out)throws Exception;}
    void save(String name,String type,Writer writer){
        launch(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type).putExtra(Intent.EXTRA_TITLE,name),
            targets->work(()->{
                try(OutputStream out=write(targets.get(0))){writer.save(out);}
                return ()->message("Saved on device");
            }));
    }
    String filename(Uri u){
        try(var c=resolver.query(u,new String[]{"_display_name"},null,null,null)){
            if(c!=null&&c.moveToFirst()&&!c.isNull(0))return c.getString(0);
        }catch(Exception ignored){}
        return "document";
    }
    void age(){
        LocalDate[] dates={LocalDate.now().minusYears(18),LocalDate.now()};
        for(int i=0;i<2;i++){
            int k=i;String prefix=i==0?"Birth date  ·  ":"Compare with  ·  ";
            Button b=action(prefix+dates[k],()->{});
            b.setOnClickListener(v->{
                LocalDate d=dates[k];
                DatePicker picker=new DatePicker(a);
                picker.init(d.getYear(),d.getMonthValue()-1,d.getDayOfMonth(),null);
                a.builder().setTitle(k==0?"Birth date":"Compare with").setView(picker)
                    .setPositiveButton("Apply",(dialog,which)->{
                        dates[k]=LocalDate.of(picker.getYear(),picker.getMonth()+1,picker.getDayOfMonth());
                        b.setText(prefix+dates[k]);output.setText(Offline.age(dates[0],dates[1]));
                    }).setNegativeButton("Cancel",null).show();
            });
        }
        result();output.setText(Offline.age(dates[0],dates[1]));
        s.block("Compare two dates in either order. February 29 birthdays use February 28 in non-leap years.");
    }
    void fonts(){
        EditText t=text("Type your text");
        t.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(500)});
        message(Styles.names.length+" styles  ·  Latin letters and supported digits");
        TextView[] samples=new TextView[Styles.names.length];
        for(int i=0;i<samples.length;i++){
            int k=i;
            LinearLayout card=a.line();card.setBackground(a.shape(a.panel,20));
            card.setPadding(a.dp(6),a.dp(6),a.dp(8),a.dp(6));
            LinearLayout left=a.stack(0,0);
            TextView name=a.label(Styles.names[i],12,a.aqua);left.addView(name);
            samples[i]=a.label("",18,a.fg);samples[i].setMaxLines(3);samples[i].setEllipsize(android.text.TextUtils.TruncateAt.END);
            left.addView(samples[i]);a.flex(card,left);
            Runnable copy=()->{
                a.copyText(samples[k].getText().toString(),"Copied");
                Toast.makeText(a,Styles.names[k]+" copied",Toast.LENGTH_SHORT).show();
            };
            ImageView icon=a.command(R.drawable.ic_copy,"Copy "+Styles.names[i],copy);
            a.ripple(icon,a.tint,16);card.addView(icon,a.dp(48),a.dp(48));
            left.setOnClickListener(v->copy.run());s.add(card);
        }
        Runnable show=()->{
            String value=t.length()==0?"Aether":t.getText().toString();
            for(int i=0;i<samples.length;i++)samples[i].setText(Styles.apply(i,value));
        };
        t.addTextChangedListener(new android.text.TextWatcher(){
            public void onTextChanged(CharSequence t,int start,int before,int count){show.run();}
            public void beforeTextChanged(CharSequence t,int start,int count,int after){}
            public void afterTextChanged(android.text.Editable e){}
        });
        show.run();
    }
    void crypto(){
        s.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        s.block("AES-256-GCM · Use a long unique passphrase. Lost passwords cannot be recovered. Files up to 8 MiB.");
        EditText t=text("Text or Base64 ciphertext"),pass=s.field("Passphrase",true);
        for(boolean decrypt:new boolean[]{false,true}){
            String verb=decrypt?"Decrypt":"Encrypt";
            action(verb+" text",()->{
                String value=t.getText().toString();char[] password=pass.getText().toString().toCharArray();
                work(()->{
                    byte[] converted=Offline.crypt(decrypt?Base64.getDecoder().decode(value.trim()):value.getBytes(UTF_8),password,decrypt);
                    String answer=decrypt?new String(converted,UTF_8):Base64.getEncoder().encodeToString(converted);
                    return ()->output.setText(answer);
                });
            });
            action(verb+" file",()->pick("*/*",false,files->{
                char[] password=pass.getText().toString().toCharArray();
                work(()->{
                    ByteArrayOutputStream data=new ByteArrayOutputStream();
                    try(InputStream in=read(files.get(0))){Offline.copy(in,data,8388608L+(decrypt?48:0));}
                    byte[] converted=Offline.crypt(data.toByteArray(),password,decrypt);
                    return ()->save(decrypt?"restored.bin":"encrypted.ae","application/octet-stream",out->out.write(converted));
                });
            }));
        }
        result();
        action("Use result as input",()->t.setText(output.getText()));
        s.caption("ONE-WAY HASHES");
        for(String alg:new String[]{"SHA-256","SHA-384","SHA-512"}){
            LinearLayout row=a.line();s.add(row);
            a.flex(row,a.button(alg+" text",()->{
                byte[] value=t.getText().toString().getBytes(UTF_8);
                work(()->{String h=Offline.hash(new ByteArrayInputStream(value),alg);return ()->output.setText(h);});
            }));
            a.flex(row,a.button(alg+" file",()->pick("*/*",false,files->work(()->{
                try(InputStream in=read(files.get(0))){String h=Offline.hash(in,alg);return ()->output.setText(h);}
            }))));
        }
        s.caption("ENCODING & CLASSIC CIPHERS");
        s.block("For learning only. These do not protect sensitive data.");
        EditText key=s.field("Vigenère keyword or Caesar shift",false);
        for(String method:new String[]{"Base64","ROT13","Caesar","Vigenère"}){
            s.caption(method);LinearLayout row=a.line();s.add(row);
            for(boolean back:new boolean[]{false,true})a.flex(row,a.button(back?"Decode":"Encode",()->{
                String v=t.getText().toString(),k=key.getText().toString();
                try{
                    if(method.equals("Base64"))output.setText(back?new String(Base64.getDecoder().decode(v),UTF_8):Base64.getEncoder().encodeToString(v.getBytes(UTF_8)));
                    else output.setText(Offline.shift(v,method.equals("ROT13")?"N":method.equals("Caesar")?String.valueOf((char)('A'+Math.floorMod(Integer.parseInt(k),26))):k,back));
                    message("Result updated above");
                }catch(IllegalArgumentException e){message("Check the text and key.");}
            }));
        }
    }
    void identify(){
        s.block("Checks the file header. A signature cannot verify safety or distinguish every container subtype.");
        action("Inspect a file",()->pick("*/*",false,files->work(()->{
            Uri file=files.get(0);byte[] head=new byte[32];int n=0;
            try(InputStream in=read(file)){while(n<head.length){int read=in.read(head,n,head.length-n);if(read<0)break;n+=read;}}
            byte[] data=Arrays.copyOf(head,n);String type=Offline.type(data),name=filename(file);
            String ext=name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
            String expected=type.equals("JPEG")?"jpg|jpeg|jpe":type.equals("ZIP container")?"zip|apk|jar|docx|xlsx|pptx|odt|ods|epub":type.equals("GZIP")?"gz|gzip":type.equals("TIFF")?"tif|tiff":type.toLowerCase(Locale.ROOT);
            String warning=type.matches("[A-Za-z0-9]+|ZIP container")&&!type.equals("Unknown")&&!ext.matches(expected)?"\nPossible extension mismatch":"";
            String info=name+"\nDetected · "+type+warning+"\nReported · "+resolver.getType(file)+"\nHeader · "+Offline.hex(data);
            return ()->output.setText(info);
        })));
        result();
    }
    void zip(){
        s.block("Choose up to 100 files to pack. Extraction creates a new folder and stops at 500 entries or 512 MiB. Interrupted exports may leave partial files.");
        action("Make ZIP",()->pick("*/*",true,files->save("Archive.zip","application/zip",out->{
            try(ZipOutputStream zip=new ZipOutputStream(out)){
                Set<String> used=new HashSet<>();int index=0;
                for(Uri file:files){
                    String name=filename(file);
                    if(Offline.components(name).length!=1)throw new IOException();
                    while(!used.add(name))name=(++index)+"-"+name;
                    zip.putNextEntry(new ZipEntry(name));
                    try(InputStream in=read(file)){Offline.copy(in,zip,Long.MAX_VALUE);}
                    zip.closeEntry();
                }
            }
        })));
        action("Extract ZIP",()->pick("*/*",false,files->launch(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),dirs->work(()->{
            Uri tree=dirs.get(0);
            Uri parent=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
            String folder=DocumentsContract.Document.MIME_TYPE_DIR;
            long left=512L*1024*1024;int count=0;
            Map<String,Uri> parents=new HashMap<>();
            try(ZipInputStream zip=new ZipInputStream(read(files.get(0)))){
                for(ZipEntry item;(item=zip.getNextEntry())!=null;zip.closeEntry()){
                    if(++count>500||item.getSize()>left||Thread.currentThread().isInterrupted())throw new IOException();
                    String path=item.getName();
                    if(item.isDirectory())path=path.substring(0,path.length()-1);
                    String[] parts=Offline.components(path);
                    if(count==1)parents.put("",create(parent,folder,"Aether-"+System.currentTimeMillis()));
                    Uri dir=parents.get("");String prefix="";
                    for(int i=0;i<parts.length-(item.isDirectory()?0:1);i++){
                        if(parents.size()>500)throw new IOException();
                        prefix+=parts[i]+"/";
                        if(!parents.containsKey(prefix))parents.put(prefix,create(dir,folder,parts[i]));
                        dir=parents.get(prefix);
                    }
                    if(item.isDirectory()){if(zip.read()!=-1)throw new IOException();continue;}
                    Uri dest=create(dir,"application/octet-stream",parts[parts.length-1]);
                    try(OutputStream stream=write(dest)){left-=Offline.copy(zip,stream,left);}
                }
            }
            if(count==0)throw new IOException();
            String msg="Extracted "+count+" entries in a new Aether folder";
            return ()->message(msg);
        }))));
    }
    Uri create(Uri dir,String mime,String name)throws IOException{
        Uri u=DocumentsContract.createDocument(resolver,dir,mime,name);
        if(u==null)throw new IOException();return u;
    }
    Bitmap decode(Uri uri,int limit)throws IOException{
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver,uri),(d,info,source)->{
            d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            int w=info.getSize().getWidth(),h=info.getSize().getHeight();
            float scale=Math.min(1f,(float)limit/Math.max(w,h));
            d.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));
        });
    }
    void imageBox(){
        preview=new ImageView(a);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackground(a.shape(a.panel,16));s.list.addView(preview,-1,a.dp(220));
    }
    void qr(){
        EditText value=text("Text or URL");imageBox();
        Bitmap[] qr={null};
        action("Generate QR",()->{
            String input=value.getText().toString();
            work(()->{
                BitMatrix bits=new MultiFormatWriter().encode(input,BarcodeFormat.QR_CODE,768,768,Collections.singletonMap(EncodeHintType.CHARACTER_SET,"UTF-8"));
                int[] px=new int[768*768];
                for(int y=0;y<768;y++)for(int x=0;x<768;x++)px[y*768+x]=bits.get(x,y)?Color.BLACK:Color.WHITE;
                Bitmap b=Bitmap.createBitmap(px,768,768,Bitmap.Config.ARGB_8888);
                return ()->{qr[0]=b;preview.setImageBitmap(b);};
            });
        });
        action("Save displayed QR as PNG",()->{
            Bitmap b=qr[0];if(b==null){message("Generate a QR first.");return;}
            save("QR.png","image/png",out->{if(!b.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();});
        });
        action("Decode gallery image",()->pick("image/*",false,files->work(()->{
            Bitmap b=decode(files.get(0),1800);int w=b.getWidth(),h=b.getHeight();
            int[] px=new int[w*h];b.getPixels(px,0,w,0,0,w,h);b.recycle();
            BinaryBitmap photo=new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(w,h,px)));
            String decoded=new com.google.zxing.qrcode.QRCodeReader().decode(photo).getText();
            return ()->{output.setText(decoded);message("Decoded locally · Review before opening");};
        })));
        result();
    }
    SeekBar slider(String title,int initial){
        TextView label=a.label("",14,a.fg);s.add(label);
        SeekBar bar=new SeekBar(a);bar.setMinimumHeight(a.dp(44));bar.setContentDescription(title);s.add(bar);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int n,boolean user){label.setText(title+"  ·  "+n+"%");}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });bar.setProgress(initial);return bar;
    }
    void photo(boolean crop){
        Uri[] source={null};byte[][] rendered={null};
        s.block(crop?"Choose the frame and position, then preview before saving. PNG up to 3072 px.":"JPEG up to 3072 px. Transparency becomes white. Preview to check size before saving.");
        action("Choose image",()->pick("image/*",false,files->{
            source[0]=files.get(0);rendered[0]=null;preview.setImageDrawable(null);
            work(()->{Bitmap b=decode(source[0],640);return ()->{preview.setImageBitmap(b);message("Source preview");};});
        }));
        imageBox();
        int[] ratio={0};
        if(crop){
            String[] labels={"1:1","4:5","16:9","9:16","3:4","35:45"};
            for(int row=0;row<2;row++){
                LinearLayout options=a.line();s.add(options);
                for(int col=0;col<3;col++){
                    int k=row*3+col;
                    a.flex(options,a.button(labels[k],()->{ratio[0]=k;message("Selected "+labels[k]+" · Preview to apply");}));
                }
            }
        }
        SeekBar adjust=slider(crop?"Position along trimmed edge":"JPEG quality",crop?50:80);
        action(crop?"Preview crop · Default 1:1":"Preview compression",()->{
            if(source[0]==null){message("Choose an image first.");return;}
            int amount=adjust.getProgress();float target=new float[]{1,4f/5,16f/9,9f/16,3f/4,35f/45}[ratio[0]];
            work(()->{
                Bitmap b=decode(source[0],3072);
                int w=b.getWidth(),h=b.getHeight();
                if(crop){
                    int cw=Math.max(1,Math.min(w,Math.round(h*target))),ch=Math.max(1,Math.min(h,Math.round(w/target)));
                    Bitmap cut=Bitmap.createBitmap(b,(w-cw)*amount/100,(h-ch)*amount/100,cw,ch);
                    if(cut!=b)b.recycle();b=cut;
                }else if(b.hasAlpha()){
                    Bitmap flat=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
                    Canvas c=new Canvas(flat);c.drawColor(Color.WHITE);c.drawBitmap(b,0,0,null);b.recycle();b=flat;
                }
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                if(!b.compress(crop?Bitmap.CompressFormat.PNG:Bitmap.CompressFormat.JPEG,amount,out))throw new IOException();
                String info=b.getWidth()+" × "+b.getHeight()+"   ·   "+a.size(out.size());
                b.recycle();byte[] bytes=out.toByteArray();
                BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=Math.max(w,h)>1400?2:1;
                Bitmap thumb=BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
                return ()->{rendered[0]=bytes;preview.setImageBitmap(thumb);message(info);};
            });
        });
        action("Save last preview",()->{
            byte[] data=rendered[0];if(data==null){message("Generate a preview first.");return;}
            save(crop?"Crop.png":"Compressed.jpg",crop?"image/png":"image/jpeg",out->out.write(data));
        });
    }
    void pdf(){
        s.block("Select up to 20 images. Each image fits one A4 page in the order below. Tap a page to move or remove it.");
        List<Uri> pages=new ArrayList<>();LinearLayout rows=a.stack(0,0);
        Runnable render=new Runnable(){
            public void run(){
                rows.removeAllViews();
                for(int i=0;i<pages.size();i++){
                    int k=i;
                    Button page=a.button((i+1)+"   ·   "+filename(pages.get(i)),()->a.builder().setTitle("Page "+(k+1))
                        .setItems(new String[]{"Move up","Move down","Remove"},(d,n)->{
                            if(n==2)pages.remove(k);else Collections.swap(pages,k,Math.max(0,Math.min(pages.size()-1,k+(n==0?-1:1))));
                            run();
                        }).show());
                    rows.addView(page,-1,-2);
                }
            }
        };
        action("Add gallery images",()->pick("image/*",true,files->{
            if(pages.size()+files.size()>20){message("Maximum 20 pages.");return;}
            pages.addAll(files);render.run();
        }));
        s.add(rows);
        action("Save PDF",()->{
            List<Uri> batch=new ArrayList<>(pages);
            if(batch.isEmpty()){message("Choose images first.");return;}
            save("Photos.pdf","application/pdf",out->{
                PdfDocument pdf=new PdfDocument();
                try{
                    int index=0;
                    for(Uri uri:batch){
                        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                        Bitmap b=decode(uri,1440);
                        PdfDocument.Page page=pdf.startPage(new PdfDocument.PageInfo.Builder(595,842,++index).create());
                        Matrix m=new Matrix();m.setRectToRect(new RectF(0,0,b.getWidth(),b.getHeight()),new RectF(18,18,577,824),Matrix.ScaleToFit.CENTER);
                        page.getCanvas().drawBitmap(b,m,new Paint(Paint.FILTER_BITMAP_FLAG));pdf.finishPage(page);b.recycle();
                        int n=index;a.runOnUiThread(()->message("Page "+n+" / "+batch.size()));
                    }
                    pdf.writeTo(out);
                }finally{pdf.close();}
            });
        });
    }
}
