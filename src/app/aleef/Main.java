package app.aleef;
import android.app.Activity; import android.os.*; import android.webkit.*;
import java.io.*; import java.net.*; import java.util.concurrent.*;
public class Main extends Activity {
  static final String BASE="https://archive.org/download/a015aaaaaaaaaaaaas/";
  static final String[] NAMES="الفاتحة,البقرة,آل عمران,النساء,المائدة,الأنعام,الأعراف,الأنفال,التوبة,يونس,هود,يوسف,الرعد,إبراهيم,الحجر,النحل,الإسراء,الكهف,مريم,طه,الأنبياء,الحج,المؤمنون,النور,الفرقان,الشعراء,النمل,القصص,العنكبوت,الروم,لقمان,السجدة,الأحزاب,سبأ,فاطر,يس,الصافات,ص,الزمر,غافر,فصلت,الشورى,الزخرف,الدخان,الجاثية,الأحقاف,محمد,الفتح,الحجرات,ق,الذاريات,الطور,النجم,القمر,الرحمن,الواقعة,الحديد,المجادلة,الحشر,الممتحنة,الصف,الجمعة,المنافقون,التغابن,الطلاق,التحريم,الملك,القلم,الحاقة,المعارج,نوح,الجن,المزمل,المدثر,القيامة,الإنسان,المرسلات,النبأ,النازعات,عبس,التكوير,الانفطار,المطففين,الانشقاق,البروج,الطارق,الأعلى,الغاشية,الفجر,البلد,الشمس,الليل,الضحى,الشرح,التين,العلق,القدر,البينة,الزلزلة,العاديات,القارعة,التكاثر,العصر,الهمزة,الفيل,قريش,الماعون,الكوثر,الكافرون,النصر,المسد,الإخلاص,الفلق,الناس".split(",");
  static String url(int n){ try{ return BASE+URLEncoder.encode(String.format(java.util.Locale.US,"%03d - ",n)+NAMES[n-1]+".mp3","UTF-8").replace("+","%20"); }catch(Exception e){ return BASE; } }
  // Mushaf themes: dir, baseUrl (per-page, may be null), file pattern, zipUrl, zip prefix
  static final java.util.Map<String,String[]> THEMES=new java.util.HashMap<String,String[]>();
  static{
    THEMES.put("madani",new String[]{"pages1260","https://files.quran.app/hafs/madani/width_1260/","page%03d.png",null,null});
    THEMES.put("night",new String[]{"pages1260","https://files.quran.app/hafs/madani/width_1260/","page%03d.png",null,null});
    THEMES.put("decor",new String[]{"pages","https://motakafi-mushaf.pages.dev/images/hafs/","%03d.webp",null,null});
    THEMES.put("tajweed",new String[]{"pagesTajweed",null,"page%03d.png","https://files.quran.app/hafs/tajweed/zips/images_1280.zip","width_1280/"});
    THEMES.put("qaloon",new String[]{"pagesQaloon","https://files.quran.app/qaloon/kingfahd/width_1310/","page%03d.png","https://files.quran.app/qaloon/kingfahd/zips/images_1310.zip","width_1310/"});
  }
  static String[] theme(String t){ String[] c=THEMES.get(t); return c!=null?c:THEMES.get("madani"); }
  static final ExecutorService pool=Executors.newFixedThreadPool(2);
  volatile boolean pageCancel=false,pageDownloading=false;
  final java.util.Map<String,boolean[]> localPagesMap=new java.util.HashMap<String,boolean[]>();
  final java.util.Map<String,Integer> pagesCachedMap=new java.util.HashMap<String,Integer>();
  WebView w;
  protected void onCreate(Bundle b){
    super.onCreate(b); w=new WebView(this); WebSettings s=w.getSettings();
    s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(true);
    s.setAllowFileAccessFromFileURLs(true); s.setMediaPlaybackRequiresUserGesture(false); s.setTextZoom(100);
    w.setWebChromeClient(new WebChromeClient()); w.addJavascriptInterface(new Bridge(),"N");
    setContentView(w); w.loadUrl("file:///android_asset/index.html");
  }
  public void onBackPressed(){ w.evaluateJavascript("back()",new ValueCallback<String>(){public void onReceiveValue(String v){ if(!"true".equals(v)) moveTaskToBack(true); }}); }
  protected void onDestroy(){ w.destroy(); super.onDestroy(); }
  File file(int n){ return new File(getExternalFilesDir(null),String.format(java.util.Locale.US,"%03d.mp3",n)); }
  File themeDir(String t){ File d=new File(getExternalFilesDir(null),theme(t)[0]); if(!d.exists()) d.mkdirs(); return d; }
  File pageFile(String t,int n){ return new File(themeDir(t),String.format(java.util.Locale.US,theme(t)[2],n)); }
  File pageFile(int n){ return pageFile("madani",n); }
  boolean validPage(File f){ try{ if(!f.exists()||f.length()<5000) return false;
      InputStream in=new FileInputStream(f); byte[] h=new byte[12]; int k=in.read(h); in.close();
      if(k<12) return false;
      boolean png=(h[0]&0xFF)==0x89&&h[1]=='P'&&h[2]=='N'&&h[3]=='G';
      boolean webp=h[0]=='R'&&h[1]=='I'&&h[2]=='F'&&h[3]=='F'&&h[8]=='W'&&h[9]=='E'&&h[10]=='B'&&h[11]=='P';
      return png||webp;
    }catch(Exception e){ return false; } }
  boolean pageLocal(String t,int n){ boolean[] lp=localPagesMap.get(t); if(lp!=null&&lp[n]) return true;
    File f=pageFile(t,n); boolean ok=validPage(f); if(!ok&&f.exists()) f.delete(); return ok; }
  int pagesHave(String t){ boolean[] lp=new boolean[605]; int c=0;
    for(int i=1;i<=604;i++){ File f=pageFile(t,i); if(validPage(f)){ lp[i]=true; c++; } else if(f.exists()) f.delete(); }
    localPagesMap.put(t,lp); pagesCachedMap.put(t,c); return c; }
  void report(final int n,final int p){ reportR("alaa",n,p); }
  void reportR(final String id,final int n,final int p){ runOnUiThread(new Runnable(){public void run(){ w.evaluateJavascript("onDl("+n+","+p+",'"+id+"')",null); }}); }
  File reciterFile(String id,int n){ File d=new File(getExternalFilesDir(null),"audio/"+id); if(!d.exists()) d.mkdirs();
    return new File(d,String.format(java.util.Locale.US,"%03d.mp3",n)); }
  static String reciterUrl(String base,int n,boolean pad){ return base+(pad?String.format(java.util.Locale.US,"%03d",n):String.valueOf(n))+".mp3"; }
  void reportPages(final String t,final int done,final int failed,final int finished){ runOnUiThread(new Runnable(){public void run(){ w.evaluateJavascript("onPageDl("+done+","+failed+","+finished+",'"+t+"')",null); }}); }
  boolean fetchPage(String t,int n){
    if(pageLocal(t,n)) return true;
    if(theme(t)[1]==null) return false;
    File out=pageFile(t,n), tmp=new File(out.getPath()+".part");
    for(int attempt=0;attempt<2;attempt++){
      InputStream in=null; OutputStream os=null; HttpURLConnection c=null;
      try{
        c=(HttpURLConnection)new URL(theme(t)[1]+out.getName()).openConnection();
        c.setConnectTimeout(20000); c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android)");
        if(c.getResponseCode()!=200) throw new IOException();
        long len=c.getContentLength(), got=0; int k; byte[] buf=new byte[65536];
        in=c.getInputStream(); os=new FileOutputStream(tmp);
        while((k=in.read(buf))>0){ if(pageCancel) throw new IOException(); os.write(buf,0,k); got+=k; }
        os.close(); os=null;
        if(got>5000&&(len<=0||got>=len)&&validPage(tmp)&&tmp.renameTo(out)){ boolean[] lp=localPagesMap.get(t); if(lp!=null) lp[n]=true; return true; }
        tmp.delete();
      }catch(Exception e){ tmp.delete(); if(pageCancel) return false; }
      finally{ try{ if(in!=null)in.close(); if(os!=null)os.close(); }catch(IOException e){} if(c!=null)c.disconnect(); }
    }
    return false;
  }
  class Bridge {
    @JavascriptInterface public String list(){ StringBuilder r=new StringBuilder(); for(int i=1;i<=114;i++) if(file(i).exists()) r.append(i).append(','); return r.toString(); }
    @JavascriptInterface public String src(int n){ File f=file(n); return f.exists()?android.net.Uri.fromFile(f).toString():url(n); }
    @JavascriptInterface public void remove(int n){ file(n).delete(); }
    @JavascriptInterface public String listR(String id){ StringBuilder r=new StringBuilder(); for(int i=1;i<=114;i++) if(reciterFile(id,i).exists()) r.append(i).append(','); return r.toString(); }
    @JavascriptInterface public String srcR(String id,String base,int n,boolean pad){ File f=reciterFile(id,n); return f.exists()?android.net.Uri.fromFile(f).toString():reciterUrl(base,n,pad); }
    @JavascriptInterface public void removeR(String id,int n){ reciterFile(id,n).delete(); }
    @JavascriptInterface public void downloadR(final String id,final String base,final int n,final boolean pad){ pool.execute(new Runnable(){public void run(){
      File out=reciterFile(id,n), tmp=new File(out.getPath()+".part"); InputStream in=null; OutputStream os=null; HttpURLConnection c=null;
      try{
        c=(HttpURLConnection)new URL(reciterUrl(base,n,pad)).openConnection(); c.setConnectTimeout(20000); c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android)");
        if(c.getResponseCode()!=200) throw new IOException();
        long len=c.getContentLength(), got=0; int last=0, k; byte[] buf=new byte[65536];
        in=c.getInputStream(); os=new FileOutputStream(tmp);
        while((k=in.read(buf))>0){ os.write(buf,0,k); got+=k; int p=len>0?(int)(got*99/len):0; if(p>last){last=p;reportR(id,n,p);} }
        os.close(); os=null;
        if(len>0&&got<len || !tmp.renameTo(out)) throw new IOException();
        reportR(id,n,100);
      }catch(Exception e){ tmp.delete(); reportR(id,n,-1); }
      finally{ try{ if(in!=null)in.close(); if(os!=null)os.close(); }catch(IOException e){} if(c!=null)c.disconnect(); }
    }}); }
    @JavascriptInterface public int pagesCount(){ return pagesCountT("madani"); }
    @JavascriptInterface public int pagesCountT(String t){ Integer c=pagesCachedMap.get(t); return c!=null?c:pagesHave(t); }
    @JavascriptInterface public void pagesCountAsync(){ pagesCountAsyncT("madani"); }
    @JavascriptInterface public void pagesCountAsyncT(final String t){
      new Thread(new Runnable(){public void run(){
        Integer cc=pagesCachedMap.get(t); final int c=cc!=null?cc:pagesHave(t);
        runOnUiThread(new Runnable(){public void run(){ w.evaluateJavascript("onPagesCount("+c+",'"+t+"')",null); }});
      }}).start();
    }
    @JavascriptInterface public void ensurePage(final int n){ ensurePageT("madani",n); }
    @JavascriptInterface public void ensurePageT(final String t,final int n){
      if(pageLocal(t,n)){ runOnUiThread(new Runnable(){public void run(){ w.evaluateJavascript("onPageFetched("+n+",1,'"+t+"')",null); }}); return; }
      new Thread(new Runnable(){public void run(){
        final boolean ok=fetchPage(t,n);
        runOnUiThread(new Runnable(){public void run(){ w.evaluateJavascript("onPageFetched("+n+","+(ok?1:0)+",'"+t+"')",null); }});
      }}).start();
    }
    @JavascriptInterface public String pageSrc(int n){ return pageSrcT("madani",n); }
    @JavascriptInterface public String pageSrcT(String t,int n){ File f=pageFile(t,n);
      if(pageLocal(t,n)) return android.net.Uri.fromFile(f).toString();
      return theme(t)[1]!=null?theme(t)[1]+f.getName():""; }
    @JavascriptInterface public void cancelPages(){ pageCancel=true; }
    @JavascriptInterface public void downloadPages(){ downloadPagesT("madani"); }
    @JavascriptInterface public void downloadPagesT(final String t){
      if(pageDownloading) return; pageDownloading=true; pageCancel=false;
      new Thread(new Runnable(){public void run(){
        if(theme(t)[3]!=null) downloadZipPages(t); else downloadSinglePages(t);
        pageDownloading=false;
      }}).start();
    }
    void downloadSinglePages(final String t){
        final java.util.concurrent.atomic.AtomicInteger done=new java.util.concurrent.atomic.AtomicInteger(pagesHave(t));
        final java.util.concurrent.atomic.AtomicInteger failed=new java.util.concurrent.atomic.AtomicInteger(0);
        ExecutorService ex=Executors.newFixedThreadPool(4);
        for(int i=1;i<=604;i++){ final int n=i; File f=pageFile(t,n);
          if(validPage(f)) continue; if(f.exists()) f.delete();
          ex.execute(new Runnable(){public void run(){
            if(pageCancel) return;
            if(fetchPage(t,n)){ int d=done.incrementAndGet(); if(d%3==0||d>=604) reportPages(t,d,failed.get(),0); }
            else if(!pageCancel){ failed.incrementAndGet(); reportPages(t,done.get(),failed.get(),0); }
          }});
        }
        ex.shutdown();
        try{ ex.awaitTermination(2,TimeUnit.HOURS); }catch(InterruptedException e){}
        pagesCachedMap.put(t,done.get());
        reportPages(t,done.get(),failed.get(),1);
    }
    void downloadZipPages(final String t){
        int have=pagesHave(t);
        if(have>=604){ reportPages(t,604,0,1); return; }
        File dir=themeDir(t), zip=new File(dir,"pages.zip"), part=new File(dir,"pages.zip.part");
        try{
          if(!zip.exists()){
            HttpURLConnection c=(HttpURLConnection)new URL(theme(t)[3]).openConnection();
            c.setConnectTimeout(20000); c.setReadTimeout(60000);
            c.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android)");
            if(c.getResponseCode()!=200) throw new IOException();
            long len=c.getContentLength(), got=0; int k,lastPct=-1; byte[] buf=new byte[65536];
            InputStream in=c.getInputStream(); OutputStream os=new FileOutputStream(part);
            while((k=in.read(buf))>0){ if(pageCancel){ os.close(); in.close(); c.disconnect();
                reportPages(t,have,0,1); return; }
              os.write(buf,0,k); got+=k;
              int pct=len>0?(int)(got*100/len):0;
              if(pct!=lastPct){ lastPct=pct; reportPages(t,have+(604-have)*pct/100,0,0); } }
            os.close(); in.close(); c.disconnect();
            if(len>0&&got<len) throw new IOException();
            if(!part.renameTo(zip)) throw new IOException();
          }
          java.util.zip.ZipInputStream zin=new java.util.zip.ZipInputStream(new BufferedInputStream(new FileInputStream(zip)));
          java.util.zip.ZipEntry e; int done=have;
          while((e=zin.getNextEntry())!=null){
            if(pageCancel){ zin.close(); reportPages(t,pagesHave(t),0,1); return; }
            String name=e.getName();
            if(name.startsWith(theme(t)[4])&&name.endsWith(".png")){
              File out=new File(dir,name.substring(theme(t)[4].length()));
              if(!validPage(out)){
                File tmp=new File(out.getPath()+".part");
                OutputStream os=new FileOutputStream(tmp); byte[] buf=new byte[65536]; int k;
                while((k=zin.read(buf))>0) os.write(buf,0,k);
                os.close();
                if(validPage(tmp)&&tmp.renameTo(out)){ done++; if(done%10==0) reportPages(t,done,0,0); }
                else tmp.delete();
              }
            }
            zin.closeEntry();
          }
          zin.close();
          int total=pagesHave(t);
          if(total>=604) zip.delete();
          reportPages(t,total,604-total,1);
        }catch(Exception ex){
          int total=pagesHave(t);
          reportPages(t,total,Math.max(1,604-total),1);
        }
    }
    long dirBytes(File d){ long t=0; File[] fs=d.listFiles(); if(fs==null) return 0;
      for(File f:fs) t+=f.isDirectory()?dirBytes(f):f.length(); return t; }
    int countMatching(File d,String suffix){ int c=0; File[] fs=d.listFiles(); if(fs==null) return 0;
      for(File f:fs) if(f.isFile()&&f.getName().endsWith(suffix)) c++; return c; }
    void deleteTree(File d){ File[] fs=d.listFiles(); if(fs!=null) for(File f:fs){
      if(f.isDirectory()) deleteTree(f); f.delete(); } }
    @JavascriptInterface public String storageInfo(){ StringBuilder r=new StringBuilder();
      for(String t:new String[]{"madani","decor","tajweed","qaloon"}){
        File d=new File(getExternalFilesDir(null),theme(t)[0]);
        int pages=countMatching(d,".png")+countMatching(d,".webp");
        r.append("theme:").append(t).append(':').append(dirBytes(d)).append(':').append(pages).append('\n'); }
      File root=getExternalFilesDir(null); int alaa=0; long alaaBytes=0; File[] fs=root.listFiles();
      if(fs!=null) for(File f:fs) if(f.isFile()&&f.getName().matches("\\d{3}\\.mp3")){ alaa++; alaaBytes+=f.length(); }
      r.append("audio:alaa:").append(alaaBytes).append(':').append(alaa).append('\n');
      File audio=new File(root,"audio"); File[] dirs=audio.listFiles();
      if(dirs!=null) for(File d:dirs) if(d.isDirectory())
        r.append("audio:").append(d.getName()).append(':').append(dirBytes(d)).append(':').append(countMatching(d,".mp3")).append('\n');
      return r.toString(); }
    @JavascriptInterface public int deleteTheme(String t){
      if(pageDownloading||!THEMES.containsKey(t)) return 0;
      if("night".equals(t)) t="madani";
      deleteTree(new File(getExternalFilesDir(null),theme(t)[0]));
      localPagesMap.remove(t); pagesCachedMap.remove(t);
      if("madani".equals(t)){ localPagesMap.remove("night"); pagesCachedMap.remove("night"); }
      return 1; }
    @JavascriptInterface public int deleteAudio(String id){
      if(id==null||!id.matches("[a-z0-9_]+")) return 0;
      if("alaa".equals(id)){ File[] fs=getExternalFilesDir(null).listFiles();
        if(fs!=null) for(File f:fs) if(f.isFile()&&f.getName().matches("\\d{3}\\.mp3")) f.delete(); }
      else deleteTree(new File(getExternalFilesDir(null),"audio/"+id));
      return 1; }
    @JavascriptInterface public void download(final int n){ pool.execute(new Runnable(){public void run(){
      File out=file(n), tmp=new File(out.getPath()+".part"); InputStream in=null; OutputStream os=null; HttpURLConnection c=null;
      try{
        c=(HttpURLConnection)new URL(url(n)).openConnection(); c.setConnectTimeout(20000); c.setReadTimeout(30000);
        if(c.getResponseCode()!=200) throw new IOException();
        long len=c.getContentLength(), got=0; int last=0, k; byte[] buf=new byte[65536];
        in=c.getInputStream(); os=new FileOutputStream(tmp);
        while((k=in.read(buf))>0){ os.write(buf,0,k); got+=k; int p=len>0?(int)(got*99/len):0; if(p>last){last=p;report(n,p);} }
        os.close(); if(len>0&&got<len || !tmp.renameTo(out)) throw new IOException();
        report(n,100);
      }catch(Exception e){ tmp.delete(); report(n,-1); }
      finally{ try{ if(in!=null)in.close(); if(os!=null)os.close(); }catch(IOException e){} if(c!=null)c.disconnect(); }
    }}); }
  }
}
