package com.boxerali.studiomontage;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.media.MediaCodec;
import android.net.Uri;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {
    private ImageView image;
    private VideoView video;
    private Bitmap original, edited;
    private Uri currentVideo, currentImageUri;
    private LinearLayout root;
    private TextView status;
    private final int PICK_IMAGE=10, PICK_VIDEO=11, SAVE_TRIMMED_VIDEO=12, PICK_MUSIC=13, SAVE_MUSIC_VIDEO=14;
    private Uri selectedMusic;
    private long trimStartUs=0, trimEndUs=0;
    private String activeFilter="أصلي";
    private float brightness=0f, contrast=1f;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(18,20,34));
        getWindow().setNavigationBarColor(Color.rgb(18,20,34));
        buildUi();
    }
    private int dp(float n){ return (int)(n*getResources().getDisplayMetrics().density+.5f); }
    private TextView text(String s,int size,int color){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER); t.setPadding(dp(8),dp(10),dp(8),dp(10)); return t;
    }
    private Button btn(String s){
        Button b=new Button(this);
        b.setText(s); b.setAllCaps(false); b.setTextSize(14);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(49, 92, 170)));
        b.setMinHeight(dp(48));
        b.setPadding(dp(8),dp(8),dp(8),dp(8));
        b.setElevation(dp(2));
        return b;
    }
    private void buildUi(){
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14),dp(10),dp(14),dp(10)); root.setBackgroundColor(Color.rgb(18,20,34));
        ScrollView scroll=new ScrollView(this);
        LinearLayout page=new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        TextView title=text("استوديو المونتاج",25,Color.WHITE); title.setTypeface(null,1); page.addView(title);
        page.addView(text("حرّر صورك وفيديوهاتك بسهولة",14,0xffb9bfd4));
        LinearLayout actions=new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
        Button pickImg=btn("اختيار صورة"); pickImg.setOnClickListener(v->pick(PICK_IMAGE));
        Button pickVid=btn("اختيار فيديو"); pickVid.setOnClickListener(v->pick(PICK_VIDEO));
        actions.addView(pickImg,new LinearLayout.LayoutParams(0,dp(54),1));
        actions.addView(pickVid,new LinearLayout.LayoutParams(0,dp(54),1)); page.addView(actions);
        FrameLayout preview=new FrameLayout(this); preview.setBackgroundColor(0xff090b13);
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,0,1); pp.topMargin=dp(12); pp.bottomMargin=dp(8);
        image=new ImageView(this); image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        video=new VideoView(this); video.setVisibility(View.GONE);
        preview.addView(image,new FrameLayout.LayoutParams(-1,-1)); preview.addView(video,new FrameLayout.LayoutParams(-1,-1));
        page.addView(preview,new LinearLayout.LayoutParams(-1,dp(330)));
        status=text("اختَر صورة أو فيديو للبدء",13,0xffd7d9e5); page.addView(status);
        Button internet=btn("فحص اتصال الإنترنت"); internet.setOnClickListener(v->checkInternet()); page.addView(internet,new LinearLayout.LayoutParams(-1,dp(50)));
        page.addView(text("فلاتر الصور",18,Color.WHITE));
        LinearLayout filters=new LinearLayout(this); filters.setOrientation(LinearLayout.HORIZONTAL);
        String[] names={"أصلي","أبيض وأسود","دافئ","سينمائي"};
        for(String name:names){ Button f=btn(name); f.setOnClickListener(v->applyFilter(name)); filters.addView(f,new LinearLayout.LayoutParams(0,dp(52),1)); }
        page.addView(filters);
        page.addView(text("أدوات إضافية للصور",18,Color.WHITE));
        LinearLayout photoTools=new LinearLayout(this); photoTools.setOrientation(LinearLayout.HORIZONTAL);
        Button rotate=btn("تدوير 90°"); rotate.setOnClickListener(v->rotateImage());
        Button improve=btn("تحسين تلقائي"); improve.setOnClickListener(v->autoImprove());
        Button addText=btn("إضافة كتابة"); addText.setOnClickListener(v->addText());
        Button aiCut=btn("إزالة الخلفية بالذكاء الاصطناعي"); aiCut.setOnClickListener(v->removeBackgroundAi());
        photoTools.addView(rotate,new LinearLayout.LayoutParams(0,dp(52),1));
        photoTools.addView(improve,new LinearLayout.LayoutParams(0,dp(52),1));
        photoTools.addView(addText,new LinearLayout.LayoutParams(0,dp(52),1));
        page.addView(photoTools);
        page.addView(aiCut,new LinearLayout.LayoutParams(-1,dp(52)));
        Button quota=btn("فحص عدد الصور المتبقية مجاناً"); quota.setOnClickListener(v->checkAiQuota()); page.addView(quota,new LinearLayout.LayoutParams(-1,dp(50)));
        Button trim=btn("قص الفيديو وحفظ المقطع"); trim.setOnClickListener(v->showTrimDialog()); page.addView(trim,new LinearLayout.LayoutParams(-1,dp(54)));
        Button music=btn("إضافة موسيقى إلى الفيديو"); music.setOnClickListener(v->pickMusic()); page.addView(music,new LinearLayout.LayoutParams(-1,dp(54)));
        LinearLayout tools=new LinearLayout(this); tools.setOrientation(LinearLayout.HORIZONTAL);
        Button play=btn("تشغيل / إيقاف"); play.setOnClickListener(v->{ if(currentVideo!=null){if(video.isPlaying())video.pause();else video.start();} else toast("اختَر فيديو أولاً");});
        Button save=btn("حفظ الصورة"); save.setOnClickListener(v->saveImage());
        tools.addView(play,new LinearLayout.LayoutParams(0,dp(54),1)); tools.addView(save,new LinearLayout.LayoutParams(0,dp(54),1));
        page.addView(tools);
        page.addView(text("يمكنك تدوير الصورة وتحسين ألوانها وإضافة كتابة وحفظ النتيجة. تحرير الفيديو المتقدم والذكاء الاصطناعي الحقيقي قيد التطوير.",12,0xffaeb5cc));
        scroll.addView(page); root.addView(scroll); setContentView(root);
    }
    private void pick(int type){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(type==PICK_IMAGE?"image/*":"video/*"); startActivityForResult(i,type);
    }
    @Override protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data); if(res!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        if(req==SAVE_TRIMMED_VIDEO){ exportTrimmedVideo(uri); return; }
        if(req==PICK_MUSIC){ try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){} selectedMusic=uri; Intent create=new Intent(Intent.ACTION_CREATE_DOCUMENT); create.addCategory(Intent.CATEGORY_OPENABLE); create.setType("video/mp4"); create.putExtra(Intent.EXTRA_TITLE,"Studio_Music_"+System.currentTimeMillis()+".mp4"); startActivityForResult(create,SAVE_MUSIC_VIDEO); return; }
        if(req==SAVE_MUSIC_VIDEO){ exportVideoWithMusic(uri); return; }
        try { getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch(Exception ignored){}
        if(req==PICK_IMAGE){ currentImageUri=uri; try(InputStream in=getContentResolver().openInputStream(uri)){
            BitmapFactory.Options o=new BitmapFactory.Options(); o.inJustDecodeBounds=true;
            BitmapFactory.decodeStream(in,null,o);
            int sample=1; while(o.outWidth/sample>1800||o.outHeight/sample>1800)sample*=2;
            try(InputStream in2=getContentResolver().openInputStream(uri)){
                o.inJustDecodeBounds=false; o.inSampleSize=sample; original=BitmapFactory.decodeStream(in2,null,o);
            }
            if(original!=null){ video.setVisibility(View.GONE); image.setVisibility(View.VISIBLE); applyFilter("أصلي"); status.setText("تم تحميل الصورة"); }
        }catch(Exception e){toast("تعذّر فتح الصورة");}}
        else if(req==PICK_VIDEO){ currentVideo=uri; image.setVisibility(View.GONE); video.setVisibility(View.VISIBLE); video.setVideoURI(uri); video.setOnPreparedListener(mp->{status.setText("الفيديو جاهز للمعاينة"); mp.setLooping(false);}); video.start(); }
    }
    private void showTrimDialog(){
        if(currentVideo==null){toast("اختَر فيديو أولاً");return;}
        EditText start=new EditText(this); start.setHint("بداية المقطع بالثواني"); start.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL); start.setText("0");
        EditText end=new EditText(this); end.setHint("نهاية المقطع بالثواني"); end.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(20),dp(8),dp(20),dp(4)); box.addView(text("حدد وقت البداية والنهاية بالثواني. القص يحافظ على جودة الفيديو الأصلية قدر الإمكان.",13,Color.WHITE)); box.addView(start); box.addView(end);
        new AlertDialog.Builder(this).setTitle("قص الفيديو").setView(box).setNegativeButton("إلغاء",null).setPositiveButton("متابعة",(d,w)->{
            try{
                double a=Double.parseDouble(start.getText().toString().trim());
                double b=Double.parseDouble(end.getText().toString().trim());
                if(a<0||b<=a||b-a<0.2)throw new IllegalArgumentException();
                trimStartUs=(long)(a*1000000d); trimEndUs=(long)(b*1000000d);
                Intent create=new Intent(Intent.ACTION_CREATE_DOCUMENT); create.addCategory(Intent.CATEGORY_OPENABLE); create.setType("video/mp4"); create.putExtra(Intent.EXTRA_TITLE,"Studio_Trim_"+System.currentTimeMillis()+".mp4"); startActivityForResult(create,SAVE_TRIMMED_VIDEO);
            }catch(Exception ex){toast("أدخل وقت بداية ونهاية صحيحين");}
        }).show();
    }
    private void exportTrimmedVideo(Uri destination){
        status.setText("يجري قص الفيديو وحفظ المقطع...");
        new Thread(()->{
            File temp=null; MediaExtractor extractor=null; MediaMuxer muxer=null;
            try{
                temp=File.createTempFile("studio_trim_",".mp4",getCacheDir());
                extractor=new MediaExtractor(); extractor.setDataSource(this,currentVideo,null);
                int count=extractor.getTrackCount(); int[] map=new int[count]; java.util.Arrays.fill(map,-1);
                int maxSize=1024*1024; boolean hasTrack=false;
                muxer=new MediaMuxer(temp.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
                for(int i=0;i<count;i++){
                    MediaFormat format=extractor.getTrackFormat(i);
                    String mime=format.getString(MediaFormat.KEY_MIME);
                    if(mime!=null&&(mime.startsWith("video/")||mime.startsWith("audio/"))){
                        map[i]=muxer.addTrack(format); hasTrack=true;
                        if(format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE))maxSize=Math.max(maxSize,format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE));
                        if(mime.startsWith("video/")&&format.containsKey("rotation-degrees")){try{muxer.setOrientationHint(format.getInteger("rotation-degrees"));}catch(Exception ignored){}}
                    }
                }
                if(!hasTrack)throw new IOException("لم يتم العثور على مسار صوت أو فيديو");
                muxer.start(); ByteBuffer buffer=ByteBuffer.allocateDirect(maxSize); MediaCodec.BufferInfo info=new MediaCodec.BufferInfo(); long lastWritten=-1;
                for(int i=0;i<count;i++)if(map[i]>=0){
                    extractor.selectTrack(i); extractor.seekTo(trimStartUs,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
                    while(true){
                        buffer.clear(); int size=extractor.readSampleData(buffer,0); if(size<0)break;
                        long time=extractor.getSampleTime(); if(time<0||time>trimEndUs)break;
                        if(time>=trimStartUs){info.set(0,size,time-trimStartUs,extractor.getSampleFlags());muxer.writeSampleData(map[i],buffer,info);lastWritten=Math.max(lastWritten,time);}
                        if(!extractor.advance())break;
                    }
                    extractor.unselectTrack(i);
                }
                muxer.stop(); muxer.release(); muxer=null; extractor.release(); extractor=null;
                if(lastWritten<trimStartUs)throw new IOException("لم توجد بيانات ضمن الوقت المحدد");
                try(InputStream in=new FileInputStream(temp); OutputStream out=getContentResolver().openOutputStream(destination)){
                    if(out==null)throw new IOException("تعذّر فتح مكان الحفظ");
                    byte[] bytes=new byte[16384]; int n; while((n=in.read(bytes))!=-1)out.write(bytes,0,n); out.flush();
                }
                runOnUiThread(()->{status.setText("تم قص الفيديو وحفظ المقطع الجديد");toast("تم حفظ الفيديو المقصوص");});
            }catch(Exception e){
                String msg=e.getMessage()==null?"تعذّر قص الفيديو":e.getMessage();
                runOnUiThread(()->{status.setText("فشل القص: "+msg);toast("تعذّر قص الفيديو");});
            }finally{
                if(muxer!=null){try{muxer.release();}catch(Exception ignored){}}
                if(extractor!=null){try{extractor.release();}catch(Exception ignored){}}
                if(temp!=null)temp.delete();
            }
        }).start();
    }
    private void pickMusic(){
        if(currentVideo==null){toast("اختَر فيديو أولاً");return;}
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("audio/*"); startActivityForResult(i,PICK_MUSIC);
    }
    // يستبدل صوت الفيديو بمسار موسيقى مختار، مع نسخ الفيديو والصوت دون إعادة ضغطهما.
    private void exportVideoWithMusic(Uri destination){
        if(currentVideo==null||selectedMusic==null){toast("اختَر فيديو وملف موسيقى أولاً");return;}
        status.setText("يجري تجهيز الفيديو مع الموسيقى...");
        new Thread(()->{
            MediaExtractor vx=null, ax=null; MediaMuxer mux=null; File temp=null;
            try{
                vx=new MediaExtractor(); vx.setDataSource(this,currentVideo,null);
                ax=new MediaExtractor(); ax.setDataSource(this,selectedMusic,null);
                int vi=-1,ai=-1; MediaFormat vf=null,af=null;
                for(int i=0;i<vx.getTrackCount();i++){MediaFormat f=vx.getTrackFormat(i);String m=f.getString(MediaFormat.KEY_MIME);if(vi<0&&m!=null&&m.startsWith("video/")){vi=i;vf=f;}}
                for(int i=0;i<ax.getTrackCount();i++){MediaFormat f=ax.getTrackFormat(i);String m=f.getString(MediaFormat.KEY_MIME);if(ai<0&&m!=null&&m.startsWith("audio/")){ai=i;af=f;}}
                if(vi<0||ai<0)throw new IOException("تعذّر العثور على مسار الفيديو أو الموسيقى");
                temp=File.createTempFile("studio_music_",".mp4",getCacheDir());
                mux=new MediaMuxer(temp.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
                int vo=mux.addTrack(vf), ao=mux.addTrack(af);
                if(vf.containsKey("rotation-degrees")){try{mux.setOrientationHint(vf.getInteger("rotation-degrees"));}catch(Exception ignored){}}
                int max=1024*1024;
                if(vf.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE))max=Math.max(max,vf.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE));
                if(af.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE))max=Math.max(max,af.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE));
                vx.selectTrack(vi); ax.selectTrack(ai); vx.seekTo(0,MediaExtractor.SEEK_TO_CLOSEST_SYNC); ax.seekTo(0,MediaExtractor.SEEK_TO_CLOSEST_SYNC);
                mux.start(); ByteBuffer buffer=ByteBuffer.allocateDirect(max); MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
                long videoEnd=0; boolean vDone=false,aDone=false;
                while(!vDone||!aDone){
                    long vt=vDone?Long.MAX_VALUE:vx.getSampleTime();
                    long at=aDone?Long.MAX_VALUE:ax.getSampleTime();
                    if(vt<0){vDone=true;continue;} if(at<0){aDone=true;continue;}
                    boolean takeVideo=vt<=at;
                    MediaExtractor ex=takeVideo?vx:ax; int track=takeVideo?vo:ao; long time=takeVideo?vt:at;
                    buffer.clear(); int size=ex.readSampleData(buffer,0);
                    if(size<0){if(takeVideo)vDone=true;else aDone=true;continue;}
                    info.set(0,size,time,ex.getSampleFlags()); mux.writeSampleData(track,buffer,info);
                    if(takeVideo)videoEnd=Math.max(videoEnd,time);
                    ex.advance();
                    if(!takeVideo&&time>videoEnd+120000000L)aDone=true;
                }
                mux.stop(); mux.release(); mux=null; vx.release(); vx=null; ax.release(); ax=null;
                try(InputStream in=new FileInputStream(temp);OutputStream out=getContentResolver().openOutputStream(destination)){
                    if(out==null)throw new IOException("تعذّر فتح مكان الحفظ");
                    byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)out.write(b,0,n);out.flush();
                }
                runOnUiThread(()->{status.setText("تم إنشاء الفيديو مع الموسيقى المختارة");toast("تم حفظ الفيديو بالموسيقى");});
            }catch(Exception e){String msg=e.getMessage()==null?"تعذّر إضافة الموسيقى":e.getMessage();runOnUiThread(()->{status.setText("فشل إضافة الموسيقى: "+msg);toast("تعذّر إنشاء الفيديو");});}
            finally{if(mux!=null)try{mux.release();}catch(Exception ignored){} if(vx!=null)try{vx.release();}catch(Exception ignored){} if(ax!=null)try{ax.release();}catch(Exception ignored){} if(temp!=null)temp.delete();}
        }).start();
    }
    private void applyFilter(String filter){
        if(original==null){toast("اختَر صورة أولاً");return;} activeFilter=filter;
        Bitmap copy=original.copy(Bitmap.Config.ARGB_8888,true);
        Canvas c=new Canvas(copy); Paint p=new Paint();
        ColorMatrix m=new ColorMatrix();
        if(filter.equals("أبيض وأسود")) m.setSaturation(0);
        else if(filter.equals("دافئ")) m.set(new float[]{1.12f,0,0,0,12, 0,1.02f,0,0,4, 0,0,0.86f,0,0, 0,0,0,1,0});
        else if(filter.equals("سينمائي")) m.set(new float[]{1.12f,0,0,0,-8, 0,1.02f,0,0,-2, 0,0,0.9f,0,8, 0,0,0,1,0});
        p.setColorFilter(new android.graphics.ColorMatrixColorFilter(m)); c.drawBitmap(original,0,0,p);
        edited=copy; image.setImageBitmap(edited); status.setText("الفِلتر الحالي: "+filter);
    }
    private void saveImage(){
        if(edited==null){toast("اختَر صورة أولاً");return;}
        try{
            boolean transparent=edited.hasAlpha();
            String ext=transparent?".png":".jpg";
            String mime=transparent?"image/png":"image/jpeg";
            String name="Studio_"+System.currentTimeMillis()+ext;
            android.content.ContentValues values=new android.content.ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME,name); values.put(MediaStore.Images.Media.MIME_TYPE,mime);
            if(Build.VERSION.SDK_INT>=29) values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/StudioMontage");
            Uri out=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
            if(out==null)throw new IOException("save");
            try(OutputStream os=getContentResolver().openOutputStream(out)){
                if(transparent) edited.compress(Bitmap.CompressFormat.PNG,100,os);
                else edited.compress(Bitmap.CompressFormat.JPEG,94,os);
            }
            toast("تم حفظ الصورة في المعرض");
        }catch(Exception e){toast("تعذّر حفظ الصورة");}
    }

    private void rotateImage(){
        if(original==null){toast("اختَر صورة أولاً");return;}
        Matrix matrix=new Matrix(); matrix.postRotate(90);
        Bitmap rotated=Bitmap.createBitmap(original,0,0,original.getWidth(),original.getHeight(),matrix,true);
        original.recycle(); original=rotated; applyFilter(activeFilter);
    }
    private void autoImprove(){
        if(original==null){toast("اختَر صورة أولاً");return;}
        Bitmap out=Bitmap.createBitmap(original.getWidth(),original.getHeight(),Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(out); Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        ColorMatrix cm=new ColorMatrix(new float[]{
            1.08f,0,0,0,4, 0,1.08f,0,0,4, 0,0,1.08f,0,4, 0,0,0,1,0
        });
        paint.setColorFilter(new android.graphics.ColorMatrixColorFilter(cm));
        canvas.drawBitmap(original,0,0,paint);
        if(edited!=null&&!edited.isRecycled())edited.recycle();
        edited=out; image.setImageBitmap(edited); status.setText("تم تطبيق تحسين ألوان تلقائي (محلي)");
    }
    private void addText(){
        if(edited==null){toast("اختَر صورة أولاً وطبّق فلتر");return;}
        EditText input=new EditText(this); input.setHint("اكتب النص على الصورة");
        new AlertDialog.Builder(this).setTitle("إضافة كتابة").setView(input)
            .setNegativeButton("إلغاء",null).setPositiveButton("إضافة",(d,w)->{
                String value=input.getText().toString().trim(); if(value.isEmpty())return;
                Bitmap out=edited.copy(Bitmap.Config.ARGB_8888,true);
                Canvas canvas=new Canvas(out); Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(Color.WHITE); p.setTextSize(Math.max(32,out.getWidth()/18f));
                p.setShadowLayer(4,2,2,Color.BLACK);
                float x=out.getWidth()*0.06f, y=out.getHeight()*0.90f;
                canvas.drawText(value,x,y,p);
                if(edited!=null&&!edited.isRecycled())edited.recycle();
                edited=out; image.setImageBitmap(edited); status.setText("تمت إضافة الكتابة");
            }).show();
    }
    private void removeBackgroundAi(){
        if(currentImageUri==null){toast("اختَر صورة أولاً");return;}
        String saved=getPreferences(MODE_PRIVATE).getString("clearbackdrop_key","");
        if(!saved.isEmpty()){
            new AlertDialog.Builder(this).setTitle("إزالة الخلفية بالذكاء الاصطناعي")
                .setMessage("يوجد مفتاح خدمة محفوظ. تقدر تستخدمه مباشرة بدون إعادة إدخاله.")
                .setPositiveButton("استخدم المفتاح المحفوظ",(d,w)->sendImageForBackgroundRemoval(saved,currentImageUri))
                .setNeutralButton("تغيير المفتاح",(d,w)->showApiKeyDialog(saved))
                .setNegativeButton("إلغاء",null).show();
        }else showApiKeyDialog("");
    }
    private void showApiKeyDialog(String previous){
        EditText keyInput=new EditText(this); keyInput.setSingleLine(true); keyInput.setHint("مفتاح الخدمة API Key");
        keyInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD); keyInput.setText(previous);
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(18),dp(8),dp(18),dp(4));
        box.addView(text("أدخل مفتاح ClearBackdrop المجاني مرة واحدة؛ سيُحفظ على هذا الجهاز.",13,Color.WHITE)); box.addView(keyInput);
        new AlertDialog.Builder(this).setTitle("إزالة الخلفية بالذكاء الاصطناعي").setView(box)
          .setMessage("تنبيه: هذه الميزة تعتمد على خدمة خارجية وتتطلب مفتاح API خاصاً بها. لا تحتاج بقية أدوات الصور والفيديو إلى مفتاح أو رابط.")
          .setNegativeButton("ليس الآن",null)
          .setPositiveButton("حفظ واستخدام",(d,w)->{String key=keyInput.getText().toString().trim(); if(key.isEmpty()){toast("هذه الميزة اختيارية؛ اتركها واستخدم أدوات التحرير الأخرى");return;} getPreferences(MODE_PRIVATE).edit().putString("clearbackdrop_key",key).apply(); if(currentImageUri!=null)sendImageForBackgroundRemoval(key,currentImageUri);}).show();
    }
    private void sendImageForBackgroundRemoval(String key,Uri uri){
      status.setText("يجري إرسال الصورة لمعالج الذكاء الاصطناعي...");
      new Thread(()->{HttpURLConnection conn=null; try{
        String boundary="----StudioMontage"+System.currentTimeMillis();
        conn=(HttpURLConnection)new URL("https://clearbackdrop.com/api/v1/remove-background").openConnection();
        conn.setRequestMethod("POST"); conn.setDoOutput(true); conn.setConnectTimeout(20000); conn.setReadTimeout(90000);
        conn.setRequestProperty("X-API-Key",key); conn.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);
        try(OutputStream out=conn.getOutputStream()){
          out.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"image\"; filename=\"photo.jpg\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes("UTF-8"));
          try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("تعذر قراءة الصورة"); byte[] buf=new byte[8192]; int n; long total=0; while((n=in.read(buf))!=-1){total+=n;if(total>15L*1024*1024)throw new IOException("حجم الصورة أكبر من 15 ميغابايت");out.write(buf,0,n);}}
          out.write(("\r\n--"+boundary+"--\r\n").getBytes("UTF-8")); out.flush();
        }
        int code=conn.getResponseCode(); InputStream response=(code>=200&&code<300)?conn.getInputStream():conn.getErrorStream(); ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        if(response!=null)try(InputStream in=response){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)bytes.write(b,0,n);} byte[] result=bytes.toByteArray();
        if(code<200||code>=300)throw new IOException("الخدمة رفضت الطلب ("+code+")");
        if(result.length<8||(result[0]&255)!=137||result[1]!='P'||result[2]!='N'||result[3]!='G')throw new IOException("لم تصل صورة PNG صحيحة؛ تحقق من مفتاح الخدمة");
        ContentValues values=new ContentValues(); values.put(MediaStore.Images.Media.DISPLAY_NAME,"Studio_AI_"+System.currentTimeMillis()+".png"); values.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
        if(Build.VERSION.SDK_INT>=29)values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/StudioMontage");
        Uri output=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values); if(output==null)throw new IOException("تعذر إنشاء ملف النتيجة");
        try(OutputStream os=getContentResolver().openOutputStream(output)){os.write(result);}
        Bitmap cutout=BitmapFactory.decodeByteArray(result,0,result.length);
        runOnUiThread(()->{
            if(cutout!=null){
                if(original!=null&&!original.isRecycled())original.recycle();
                if(edited!=null&&!edited.isRecycled())edited.recycle();
                original=cutout; edited=cutout.copy(Bitmap.Config.ARGB_8888,true);
                image.setImageBitmap(edited); video.setVisibility(View.GONE); image.setVisibility(View.VISIBLE);
            }
            status.setText("اكتملت إزالة الخلفية بالذكاء الاصطناعي؛ النتيجة شفافة وجاهزة للتعديل والحفظ");
            toast("تمت إزالة الخلفية؛ تقدر تضيف خلفية أو تحفظ PNG");
        });
      }catch(Exception e){String msg=e.getMessage()==null?"حدث خطأ أثناء المعالجة":e.getMessage(); runOnUiThread(()->{status.setText("فشلت المعالجة: "+msg);toast("تعذرت إزالة الخلفية");});}finally{if(conn!=null)conn.disconnect();}}).start();
    }
    private void checkAiQuota(){
        String key=getPreferences(MODE_PRIVATE).getString("clearbackdrop_key","");
        if(key.isEmpty()){toast("احفظ مفتاح الخدمة أولاً من زر إزالة الخلفية");return;}
        status.setText("يجري فحص صلاحية المفتاح والرصيد...");
        new Thread(()->{
            HttpURLConnection conn=null;
            try{
                conn=(HttpURLConnection)new URL("https://clearbackdrop.com/api/v1/quota").openConnection();
                conn.setRequestMethod("GET"); conn.setConnectTimeout(15000); conn.setReadTimeout(20000);
                conn.setRequestProperty("X-API-Key",key); conn.setRequestProperty("Accept","application/json");
                int code=conn.getResponseCode();
                InputStream stream=(code>=200&&code<300)?conn.getInputStream():conn.getErrorStream();
                ByteArrayOutputStream data=new ByteArrayOutputStream();
                if(stream!=null)try(InputStream in=stream){byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1)data.write(buffer,0,n);}
                String body=data.toString("UTF-8");
                String remaining=conn.getHeaderField("X-RateLimit-Remaining");
                String limit=conn.getHeaderField("X-RateLimit-Limit");
                String reset=conn.getHeaderField("X-RateLimit-Reset");
                final String message;
                if(code>=200&&code<300){
                    StringBuilder detail=new StringBuilder("حالة المفتاح: صالح");
                    detail.append("\nالخطة المجانية: 80 صورة يومياً و40 صورة بالساعة");
                    if(remaining!=null)detail.append("\nالمتبقي في الساعة: ").append(remaining).append(" صورة");
                    if(limit!=null)detail.append("\nحد الفترة الحالية: ").append(limit).append(" صورة");
                    if(reset!=null){
                        try{
                            long seconds=Math.max(0,Long.parseLong(reset));
                            long hours=seconds/3600, minutes=(seconds%3600)/60;
                            detail.append("\nتجديد الرصيد بعد: ");
                            if(hours>0)detail.append(hours).append(" ساعة و");
                            detail.append(minutes).append(" دقيقة");
                        }catch(Exception ignored){detail.append("\nوقت إعادة التصفير: ").append(reset);}
                    }
                    if(remaining==null&&!body.isEmpty())detail.append("\nتفاصيل الخدمة: ").append(body);
                    message=detail.toString();
                }else if(code==401)message="مفتاح الخدمة غير صحيح أو غير مقبول. غيّره من إعداد مفتاح الخدمة.";
                else if(code==403)message="مفتاح الخدمة ملغى من الموقع. أدخل مفتاحاً جديداً.";
                else message="تعذّر فحص الرصيد (رمز "+code+"): "+body;
                runOnUiThread(()->{status.setText(message);new AlertDialog.Builder(MainActivity.this).setTitle("رصيد الذكاء الاصطناعي").setMessage(message).setPositiveButton("حسناً",null).show();});
            }catch(Exception e){String msg="تعذّر الاتصال بالخدمة: "+(e.getMessage()==null?"خطأ غير معروف":e.getMessage());runOnUiThread(()->status.setText(msg));}
            finally{if(conn!=null)conn.disconnect();}
        }).start();
    }
    private void checkInternet(){
        try{
            ConnectivityManager cm=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
            NetworkInfo info=cm==null?null:cm.getActiveNetworkInfo();
            if(info!=null&&info.isConnected()){
                status.setText("متصل بالإنترنت — يمكنك استخدام الخدمات المتاحة عبر الشبكة");
                toast("اتصال الإنترنت يعمل");
            }else{
                status.setText("لا يوجد اتصال بالإنترنت — أدوات الصور المحلية تبقى متاحة");
                toast("تحقق من الواي فاي أو بيانات الهاتف");
            }
        }catch(Exception e){status.setText("تعذّر فحص اتصال الإنترنت");}
    }
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
