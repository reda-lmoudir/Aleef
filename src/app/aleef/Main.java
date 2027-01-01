package app.aleef;
import android.app.Activity; import android.os.*; import android.webkit.*; import android.location.*; import android.content.*; import android.hardware.*; import android.view.*;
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
    THEMES.put("cream",new String[]{"pages1260","https://files.quran.app/hafs/madani/width_1260/","page%03d.png",null,null});
    THEMES.put("decor",new String[]{"pages","https://motakafi-mushaf.pages.dev/images/hafs/","%03d.webp",null,null});
    THEMES.put("tajweed",new String[]{"pagesTajweed",null,"page%03d.png","https://files.quran.app/hafs/tajweed/zips/images_1280.zip","width_1280/"});
    THEMES.put("qaloon",new String[]{"pagesQaloon","https://files.quran.app/qaloon/kingfahd/width_1310/","page%03d.png","https://files.quran.app/qaloon/kingfahd/zips/images_1310.zip","width_1310/"});
  }
  static String[] theme(String t){ String[] c=THEMES.get(t); return c!=null?c:THEMES.get("madani"); }
  // Fixed reciter catalogue: JS can only pick an id, never a URL or path.
  static final java.util.Map<String,String[]> RECITERS=new java.util.HashMap<String,String[]>();
  static{
    RECITERS.put("alaa",new String[]{null,"0","علاء عقل"});
    RECITERS.put("afasy",new String[]{"https://download.quranicaudio.com/qdc/mishari_al_afasy/murattal/","0","مشاري راشد العفاسي"});
    RECITERS.put("sudais",new String[]{"https://download.quranicaudio.com/qdc/abdurrahmaan_as_sudais/murattal/","0","عبد الرحمن السديس"});
    RECITERS.put("husary",new String[]{"https://download.quranicaudio.com/qdc/khalil_al_husary/murattal/","0","محمود خليل الحصري"});
    RECITERS.put("minshawi",new String[]{"https://download.quranicaudio.com/qdc/siddiq_minshawi/murattal/","0","محمد صديق المنشاوي"});
    RECITERS.put("abdulbaset",new String[]{"https://download.quranicaudio.com/qdc/abdul_baset/murattal/","0","عبد الباسط عبد الصمد"});
    RECITERS.put("shuraym",new String[]{"https://download.quranicaudio.com/qdc/saud_ash-shuraym/murattal/","1","سعود الشريم"});
    RECITERS.put("shatri",new String[]{"https://download.quranicaudio.com/qdc/abu_bakr_shatri/murattal/","0","أبو بكر الشاطري"});
    RECITERS.put("hani",new String[]{"https://download.quranicaudio.com/qdc/hani_ar_rifai/murattal/","0","هاني الرفاعي"});
    RECITERS.put("husary_qaloon",new String[]{"https://mirrors.quranicaudio.com/elhusary/qaloon/husary_qaloon/","1","محمود خليل الحصري (قالون)"});
    RECITERS.put("attarabolsi",new String[]{"https://mirrors.quranicaudio.com/tvquran/ahmad_khidr_attarabolsi_qaloon/","1","أحمد خضر الطرابلسي (قالون)"});
    RECITERS.put("hudhayfi_qaloon",new String[]{"https://mirrors.quranicaudio.com/qurancomplex/ali_hudhayfi_qaloon/","1","علي الحذيفي (قالون)"});
  }
  static boolean validReciter(String id){ return id!=null&&RECITERS.containsKey(id); }
  static boolean validSurah(int n){ return n>=1&&n<=114; }
  static boolean validTheme(String t){ return t!=null&&THEMES.containsKey(t); }
  static final long MAX_AUDIO_BYTES=300L*1024*1024, MAX_PAGE_BYTES=6L*1024*1024, MAX_ZIP_BYTES=260L*1024*1024;
  static boolean validMp3(File f){
    try{ if(f==null||!f.exists()||f.length()<8000||f.length()>MAX_AUDIO_BYTES) return false;
      InputStream in=new FileInputStream(f); byte[] h=new byte[3]; int k=in.read(h); in.close();
      if(k<3) return false;
      if(h[0]=='I'&&h[1]=='D'&&h[2]=='3') return true;
      return (h[0]&0xFF)==0xFF&&(h[1]&0xE0)==0xE0&&(h[1]&0x06)!=0;
    }catch(Exception e){ return false; }
  }
  static boolean badContentType(String ct){
    if(ct==null) return false; ct=ct.toLowerCase(java.util.Locale.US);
    return ct.contains("text/html")||ct.contains("application/json")||ct.contains("text/plain");
  }
  static final ExecutorService pool=Executors.newFixedThreadPool(2);
  volatile boolean pageCancel=false,pageDownloading=false;
  final java.util.Map<String,boolean[]> localPagesMap=new java.util.HashMap<String,boolean[]>();
  final java.util.Map<String,Integer> pagesCachedMap=new java.util.HashMap<String,Integer>();
  WebView w;
  boolean pendingLocationRetry=false, locationRequestActive=false;
  SensorManager sensorMgr; SensorEventListener compassListener; float[] gravVals, magVals; long lastCompassSent=0; double lastCompassHeading=-999;
  volatile float declination=0;
  void startCompass(double lat,double lon){
    try{ declination=new android.hardware.GeomagneticField((float)lat,(float)lon,0,System.currentTimeMillis()).getDeclination(); }
    catch(Exception e){ declination=0; }
    runOnUiThread(new Runnable(){public void run(){
      if(compassListener!=null) return;
      sensorMgr=(SensorManager)getSystemService(SENSOR_SERVICE);
      if(sensorMgr==null){ jsCall("onCompassError()"); return; }
      final Sensor rot=sensorMgr.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
      final Sensor acc=sensorMgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
      final Sensor mag=sensorMgr.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
      if(rot==null&&(acc==null||mag==null)){ jsCall("onCompassError()"); return; }
      compassListener=new SensorEventListener(){
        public void onSensorChanged(SensorEvent e){
          float[] R=new float[9]; boolean ok=false;
          if(e.sensor.getType()==Sensor.TYPE_ROTATION_VECTOR){ SensorManager.getRotationMatrixFromVector(R,e.values); ok=true; }
          else{
            if(e.sensor.getType()==Sensor.TYPE_ACCELEROMETER) gravVals=e.values.clone();
            else if(e.sensor.getType()==Sensor.TYPE_MAGNETIC_FIELD) magVals=e.values.clone();
            if(gravVals!=null&&magVals!=null) ok=SensorManager.getRotationMatrix(R,null,gravVals,magVals);
          }
          if(!ok) return;
          float[] ori=new float[3]; SensorManager.getOrientation(R,ori);
          double heading=(Math.toDegrees(ori[0])+declination+360)%360; // magnetic -> true north
          long now=System.currentTimeMillis();
          double diff=Math.abs(((heading-lastCompassHeading+540)%360)-180);
          if(now-lastCompassSent<100&&diff<1.0) return;
          lastCompassSent=now; lastCompassHeading=heading;
          jsCall("onCompass("+heading+","+e.accuracy+")");
        }
        public void onAccuracyChanged(Sensor sensor,int accuracy){
          if(lastCompassHeading>-900) jsCall("onCompass("+lastCompassHeading+","+accuracy+")");
        }
      };
      if(rot!=null) sensorMgr.registerListener(compassListener,rot,SensorManager.SENSOR_DELAY_UI);
      else{ sensorMgr.registerListener(compassListener,acc,SensorManager.SENSOR_DELAY_UI);
            sensorMgr.registerListener(compassListener,mag,SensorManager.SENSOR_DELAY_UI); }
    }});
  }
  void stopCompass(){
    if(sensorMgr!=null&&compassListener!=null) sensorMgr.unregisterListener(compassListener);
    compassListener=null; gravVals=null; magVals=null; lastCompassHeading=-999;
  }
  protected void onPause(){ super.onPause(); stopCompass(); }
  void applyImmersive(){
    try{
      Window win=getWindow();
      if(Build.VERSION.SDK_INT>=28){
        WindowManager.LayoutParams lp=win.getAttributes();
        lp.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        win.setAttributes(lp);
      }
      win.setStatusBarColor(0xFFFAF5EA);
      if(Build.VERSION.SDK_INT>=30){
        win.setDecorFitsSystemWindows(false);
        WindowInsetsController c=win.getInsetsController();
        if(c!=null){
          c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
          c.setSystemBarsAppearance(WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS);
          c.show(WindowInsets.Type.statusBars());
          c.hide(WindowInsets.Type.navigationBars());
        }
      }else{
        win.getDecorView().setSystemUiVisibility(
          View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|
          View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|
          (Build.VERSION.SDK_INT>=23?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR:0));
      }
    }catch(Exception e){}
  }
  public void onWindowFocusChanged(boolean hasFocus){
    super.onWindowFocusChanged(hasFocus);
    if(hasFocus) applyImmersive();
  }
  protected void onCreate(Bundle b){
    super.onCreate(b); applyImmersive(); w=new WebView(this); WebSettings s=w.getSettings();
    s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(true);
    s.setAllowFileAccessFromFileURLs(false); s.setAllowUniversalAccessFromFileURLs(false);
    s.setAllowContentAccess(false); s.setMediaPlaybackRequiresUserGesture(false); s.setTextZoom(100);
    w.setWebChromeClient(new WebChromeClient());
    w.setWebViewClient(new WebViewClient(){
      public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
        String u=r.getUrl().toString();
        return !u.startsWith("file:///android_asset/"); // block external navigation in-app
      }
      public boolean shouldOverrideUrlLoading(WebView v,String u){
        return u==null||!u.startsWith("file:///android_asset/");
      }
    });
    w.addJavascriptInterface(new Bridge(),"N");
    setContentView(w); w.loadUrl("file:///android_asset/index.html");
    BroadcastReceiver adhanRx=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
      jsCall("pauseForAdhan()"); }};
    if(Build.VERSION.SDK_INT>=33)registerReceiver(adhanRx,new IntentFilter("app.aleef.ADHAN_PLAYING"),Context.RECEIVER_NOT_EXPORTED);
    else registerReceiver(adhanRx,new IntentFilter("app.aleef.ADHAN_PLAYING"));
    if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)
      requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7);
  }

  public void onRequestPermissionsResult(int code,String[] perms,int[] res){
    super.onRequestPermissionsResult(code,perms,res);
    if(code==8){
      if(res.length>0&&res[0]==android.content.pm.PackageManager.PERMISSION_GRANTED) fetchLocation();
      else jsCall("onLocationError('permission')");
    }
  }
  protected void onResume(){
    super.onResume(); applyImmersive();
    if(!pendingLocationRetry||w==null) return;
    pendingLocationRetry=false;
    // Returning from system settings: retry automatically, no second tap needed.
    w.postDelayed(new Runnable(){public void run(){
      if(Build.VERSION.SDK_INT>=23&&checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION")!=android.content.pm.PackageManager.PERMISSION_GRANTED){
        jsCall("onLocationError('permission')"); return;
      }
      LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);
      boolean enabled=false;
      try{ enabled=lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)||lm.isProviderEnabled(LocationManager.GPS_PROVIDER); }catch(Exception e){}
      if(!enabled){ jsCall("onLocationError('service')"); return; }
      jsCall("onLocationRetry()");
      fetchLocation();
    }},350);
  }
  void fetchLocation(){
    if(locationRequestActive) return;
    locationRequestActive=true;
    try{
      final LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);
      Location best=null;
      for(String prov:new String[]{LocationManager.NETWORK_PROVIDER,LocationManager.GPS_PROVIDER,LocationManager.PASSIVE_PROVIDER}){
        try{ Location l=lm.getLastKnownLocation(prov);
          if(l!=null&&(best==null||l.getTime()>best.getTime())) best=l; }catch(Exception e){}
      }
      if(best!=null&&System.currentTimeMillis()-best.getTime()<5*60000
          &&(!best.hasAccuracy()||best.getAccuracy()<=5000)){ locationRequestActive=false; deliverLocation(best); return; }
      final Handler h=new Handler(Looper.getMainLooper());
      final LocationListener[] holder=new LocationListener[1];
      final boolean[] done={false};
      holder[0]=new LocationListener(){
        public void onLocationChanged(Location l){ if(done[0])return; done[0]=true;
          try{lm.removeUpdates(holder[0]);}catch(Exception e){} locationRequestActive=false; deliverLocation(l); }
        public void onProviderDisabled(String p){}
        public void onProviderEnabled(String p){}
        public void onStatusChanged(String p,int st,Bundle ex){}
      };
      boolean any=false;
      for(String prov:new String[]{LocationManager.NETWORK_PROVIDER,LocationManager.GPS_PROVIDER}){
        try{ if(lm.isProviderEnabled(prov)){ lm.requestLocationUpdates(prov,0,0,holder[0]); any=true; } }catch(Exception e){}
      }
      if(!any){ locationRequestActive=false;
        jsCall("onLocationError('service')"); return; }
      h.postDelayed(new Runnable(){public void run(){ if(!done[0]){ done[0]=true;
        try{lm.removeUpdates(holder[0]);}catch(Exception e){}
        locationRequestActive=false;
        jsCall("onLocationError('timeout')"); } }},15000);
    }catch(Exception e){ locationRequestActive=false; jsCall("onLocationError('failed')"); }
  }
  void deliverLocation(final Location l){
    new Thread(new Runnable(){public void run(){
      String name="موقعي الحالي";
      try{
        java.util.List<android.location.Address> list=
          new Geocoder(Main.this,new java.util.Locale("ar")).getFromLocation(l.getLatitude(),l.getLongitude(),1);
        if(list!=null&&!list.isEmpty()){
          android.location.Address a=list.get(0);
          String city=a.getLocality()!=null?a.getLocality():a.getSubAdminArea();
          if(city!=null)name=city+(a.getCountryName()!=null?"، "+a.getCountryName():"");
        }
      }catch(Exception e){}
      final String n=name.replace("'","").replace("\\","");
      jsCall("onLocation("+l.getLatitude()+","+l.getLongitude()+",'"+n+"')");
    }}).start();
  }
  public void onBackPressed(){ w.evaluateJavascript("back()",new ValueCallback<String>(){public void onReceiveValue(String v){ if(!"true".equals(v)) moveTaskToBack(true); }}); }
  protected void onDestroy(){ w.destroy(); super.onDestroy(); }
  File file(int n){ return new File(getExternalFilesDir(null),String.format(java.util.Locale.US,"%03d.mp3",n)); }
  File themeDir(String t){ File d=new File(getExternalFilesDir(null),theme(t)[0]); if(!d.exists()) d.mkdirs(); return d; }
  File pageFile(String t,int n){ return new File(themeDir(t),String.format(java.util.Locale.US,theme(t)[2],n)); }
  File pageFile(int n){ return pageFile("madani",n); }
  boolean validPage(File f){ try{ if(!f.exists()||f.length()<5000||f.length()>MAX_PAGE_BYTES) return false;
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
  File reciterFile(String id,int n){
    if(!validReciter(id)||!validSurah(n)) return null;
    File d=new File(getExternalFilesDir(null),"audio/"+id); if(!d.exists()) d.mkdirs();
    return new File(d,String.format(java.util.Locale.US,"%03d.mp3",n)); }
  static String reciterUrl(String id,int n){
    String[] r=RECITERS.get(id); if(r==null||r[0]==null||!validSurah(n)) return "";
    return r[0]+("1".equals(r[1])?String.format(java.util.Locale.US,"%03d",n):String.valueOf(n))+".mp3"; }
  void reportPages(final String t,final int done,final int failed,final int finished){
    int pct=done*100/604;
    if(finished==0) DlService.update(this,"pages",jobTitle.isEmpty()?"تحميل صفحات المصحف":jobTitle,"تم تحميل "+done+" من 604 صفحات ("+pct+"٪)",pct);
    else if(DlService.pausedPages) DlService.update(this,"pages",jobTitle,"توقّف عند "+done+" من 604 صفحات — اضغط استئناف",pct);
    else if(done>=604) DlService.complete(this,"pages","اكتمل تحميل المصحف ✓","الصفحات كاملة على جهازك دون إنترنت");
    else if(failed>0) DlService.complete(this,"pages","اكتمل مع تعذّر "+failed+" صفحة","أعد المحاولة لإكمال الصفحات الباقية");
    final int fin=(finished==1&&DlService.pausedPages)?2:finished;
    runOnUiThread(new Runnable(){public void run(){ w.evaluateJavascript("onPageDl("+done+","+failed+","+fin+",'"+t+"')",null); }});
  }
  boolean fetchPage(String t,int n){
    if(pageLocal(t,n)) return true;
    if(theme(t)[1]==null) return false;
    File out=pageFile(t,n), tmp=new File(out.getPath()+".part");
    for(int attempt=0;attempt<2;attempt++){
      InputStream in=null; OutputStream os=null; HttpURLConnection c=null;
      try{
        c=(HttpURLConnection)new URL(theme(t)[1]+out.getName()).openConnection();
        c.setConnectTimeout(20000); c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android)"); c.setRequestProperty("Accept-Encoding","identity"); c.setRequestProperty("Connection","keep-alive");
        if(c.getResponseCode()!=200||badContentType(c.getContentType())) throw new IOException();
        long len=c.getContentLength(), got=0; int k; byte[] buf=new byte[65536];
        if(len>MAX_PAGE_BYTES) throw new IOException();
        in=c.getInputStream(); os=new FileOutputStream(tmp);
        while((k=in.read(buf))>0){ if(pageCancel||DlService.pausedPages) throw new IOException();
          got+=k; if(got>MAX_PAGE_BYTES) throw new IOException(); os.write(buf,0,k); }
        os.close(); os=null;
        if(got>5000&&(len<=0||got>=len)&&validPage(tmp)&&tmp.renameTo(out)){ boolean[] lp=localPagesMap.get(t); if(lp!=null) lp[n]=true; return true; }
        tmp.delete();
      }catch(Exception e){ tmp.delete(); if(pageCancel) return false; }
      finally{ try{ if(in!=null)in.close(); if(os!=null)os.close(); }catch(IOException e){} if(c!=null)c.disconnect(); }
    }
    return false;
  }

  // ---- unified download engine with notification pause/resume ----
  volatile boolean audioBusy=false;
  volatile String audioDownloadingId=null;
  String jobTitle="";
  interface ProgCb{ void on(int pct); }
  // returns 1 ok, 0 error, -1 paused (partial .part kept for Range resume)
  int fetchAudio(File out,String u,ProgCb cb){
    if(out==null||u==null||u.isEmpty()) return 0;
    if(validMp3(out)) return 1;
    if(out.exists()) out.delete(); // corrupt/partial-as-complete never counts
    File tmp=new File(out.getPath()+".part");
    long have=tmp.exists()?tmp.length():0;
    InputStream in=null; OutputStream os=null; HttpURLConnection c=null;
    try{
      c=(HttpURLConnection)new URL(u).openConnection(); c.setConnectTimeout(20000); c.setReadTimeout(25000);
      c.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android)"); c.setRequestProperty("Accept-Encoding","identity"); c.setRequestProperty("Connection","keep-alive");
      if(have>0) c.setRequestProperty("Range","bytes="+have+"-");
      int code=c.getResponseCode();
      if(badContentType(c.getContentType())) throw new IOException("type");
      if(code==200&&have>0){ have=0; tmp.delete(); }
      else if(code!=200&&code!=206) throw new IOException("http "+code);
      long len=c.getContentLength(); long total=len>0?have+len:-1; long got=have; int last=-1,k; byte[] buf=new byte[262144];
      if(total>MAX_AUDIO_BYTES||have>MAX_AUDIO_BYTES) throw new IOException("size");
      in=c.getInputStream(); os=new FileOutputStream(tmp,have>0);
      while((k=in.read(buf))>0){
        if(DlService.pausedAudio){ os.close(); os=null; in.close(); in=null; return -1; }
        got+=k; if(got>MAX_AUDIO_BYTES) throw new IOException("size");
        os.write(buf,0,k);
        if(total>0){ int pc=(int)(got*99/total); if(pc>last){ last=pc; if(cb!=null)cb.on(pc); } }
      }
      os.close(); os=null;
      if(total>0&&got<total) throw new IOException("short");
      if(!validMp3(tmp)){ tmp.delete(); throw new IOException("not mp3"); }
      if(tmp.renameTo(out)) return 1;
      throw new IOException("rename");
    }catch(Exception e){ return DlService.pausedAudio?-1:0; }
    finally{ try{ if(in!=null)in.close(); if(os!=null)os.close(); }catch(IOException e){} if(c!=null)c.disconnect(); }
  }
  void jsCall(final String js){ runOnUiThread(new Runnable(){public void run(){ w.evaluateJavascript(js,null); }}); }
  void reportFull(final String id,final int done,final int pct,final int state){
    jsCall("onFullDl("+done+","+pct+","+state+",'"+id+"')");
  }
  void startSingle(final String id,final int n){
    if(audioBusy||!validReciter(id)||!validSurah(n)) return; audioBusy=true; audioDownloadingId=id; DlService.pausedAudio=false;
    jobTitle="تحميل سورة "+NAMES[n-1];
    DlService.onPauseAudio=new Runnable(){public void run(){ DlService.update(Main.this,"audio",jobTitle,"توقّف التحميل مؤقتاً — اضغط استئناف للإكمال",DlService.pct); jsCall("onDlPaused("+n+",1,'"+id+"')"); }};
    DlService.onResumeAudio=new Runnable(){public void run(){ jsCall("onDlPaused("+n+",0,'"+id+"')");
      new Thread(new Runnable(){public void run(){ for(int i=0;i<50&&audioBusy;i++)try{Thread.sleep(200);}catch(Exception e){}
        runOnUiThread(new Runnable(){public void run(){ startSingle(id,n); }}); }}).start(); }};
    DlService.show(this,"audio",jobTitle,"جارٍ التحميل دون إنترنت...",0);
    pool.execute(new Runnable(){public void run(){
      File out="alaa".equals(id)?file(n):reciterFile(id,n);
      ProgCb pcb=new ProgCb(){public void on(int pc){ reportR(id,n,pc);
        DlService.update(Main.this,"audio",jobTitle,"تم تحميل "+pc+"٪ من السورة",pc); }};
      int r="alaa".equals(id)?fetchAudio(out,url(n),pcb)
                             :fetchAudio(out,reciterUrl(id,n),pcb);
      audioBusy=false; audioDownloadingId=null;
      if(r==1){ reportR(id,n,100); DlService.complete(Main.this,"audio","اكتمل التحميل ✓","سورة "+NAMES[n-1]+" متاحة الآن دون إنترنت"); }
      else if(r==-1){ DlService.update(Main.this,"audio",jobTitle,"توقّف التحميل مؤقتاً — اضغط استئناف للإكمال",DlService.pct); }
      else { reportR(id,n,-1); DlService.complete(Main.this,"audio","تعذّر التحميل","سورة "+NAMES[n-1]+" — تحقق من الإنترنت ثم أعد المحاولة"); }
    }});
  }
  void startAll(final String id){ final String recName=validReciter(id)?RECITERS.get(id)[2]:"";
    if(audioBusy||!validReciter(id)) return; audioBusy=true; audioDownloadingId=id; DlService.pausedAudio=false;
    jobTitle="تحميل المصحف كاملاً — "+recName;
    DlService.onPauseAudio=new Runnable(){public void run(){ DlService.update(Main.this,"audio",jobTitle,"توقّف التحميل مؤقتاً — اضغط استئناف للإكمال",DlService.pct); }};
    DlService.onResumeAudio=new Runnable(){public void run(){
      new Thread(new Runnable(){public void run(){ for(int i=0;i<50&&audioBusy;i++)try{Thread.sleep(200);}catch(Exception e){}
        runOnUiThread(new Runnable(){public void run(){ startAll(id); }}); }}).start(); }};
    DlService.show(this,"audio",jobTitle,"جارٍ تحميل السور دون إنترنت...",0);
    pool.execute(new Runnable(){public void run(){
      int done=0,failed=0;
      for(int n=1;n<=114;n++){
        if(DlService.pausedAudio) break;
        File out="alaa".equals(id)?file(n):reciterFile(id,n);
        if(validMp3(out)){ done++; continue; }
        int r="alaa".equals(id)?fetchAudio(out,url(n),null)
                               :fetchAudio(out,reciterUrl(id,n),null);
        if(r==1){ done++; reportR(id,n,100); }
        else if(r==0) failed++;
        int pct=done*100/114;
        reportFull(id,done,pct,0);
        DlService.update(Main.this,"audio",jobTitle,done+" من 114 سورة ("+pct+"٪)",pct);
      }
      audioBusy=false; audioDownloadingId=null;
      if(DlService.pausedAudio){ reportFull(id,done,done*100/114,-2);
        DlService.update(Main.this,"audio",jobTitle,"توقّف عند "+done+" من 114 سورة — اضغط استئناف",done*100/114); return; }
      if(failed==0&&done>=114){ reportFull(id,114,100,1);
        DlService.complete(Main.this,"audio","اكتمل تحميل المصحف ✓","كل سور "+recName+" متاحة الآن دون إنترنت"); }
      else { reportFull(id,done,done*100/114,-1);
        DlService.complete(Main.this,"audio","اكتمل مع تعذّر "+failed+" سورة","تحقق من الإنترنت ثم اضغط استئناف التحميل لإكمالها"); }
    }});
  }
  class Bridge {
    @JavascriptInterface public String list(){ StringBuilder r=new StringBuilder(); for(int i=1;i<=114;i++) if(validMp3(file(i))) r.append(i).append(','); return r.toString(); }
    @JavascriptInterface public String src(int n){ if(!validSurah(n))return ""; File f=file(n); return validMp3(f)?android.net.Uri.fromFile(f).toString():url(n); }
    @JavascriptInterface public int remove(int n){ if(!validSurah(n)||"alaa".equals(audioDownloadingId))return 0;
      File f=file(n); new File(f.getPath()+".part").delete();
      return f.delete()?1:0; }
    @JavascriptInterface public String listR(String id){ if(!validReciter(id))return ""; StringBuilder r=new StringBuilder(); for(int i=1;i<=114;i++) if(validMp3(reciterFile(id,i))) r.append(i).append(','); return r.toString(); }
    // base/pad arguments are ignored: URLs come from the fixed Java catalogue.
    @JavascriptInterface public String srcR(String id,String base,int n,boolean pad){ if(!validReciter(id)||!validSurah(n))return ""; File f=reciterFile(id,n); return validMp3(f)?android.net.Uri.fromFile(f).toString():reciterUrl(id,n); }
    @JavascriptInterface public int removeR(String id,int n){ if(!validReciter(id)||!validSurah(n)||id.equals(audioDownloadingId))return 0; File f=reciterFile(id,n); return f!=null&&f.delete()?1:0; }
    @JavascriptInterface public void downloadR(final String id,final String base,final int n,final boolean pad){ startSingle(id,n); }
    @JavascriptInterface public void downloadAll(final String id,final String base,final boolean pad,final String recName){ startAll(id); }
    @JavascriptInterface public void pauseAudio(){ DlService.pausedAudio=true; if(DlService.onPauseAudio!=null)DlService.onPauseAudio.run(); }
    @JavascriptInterface public void resumeAudio(){ DlService.pausedAudio=false; if(DlService.onResumeAudio!=null)DlService.onResumeAudio.run(); }
    @JavascriptInterface public void pausePages(){ DlService.pausedPages=true; if(DlService.onPausePages!=null)DlService.onPausePages.run(); }
    @JavascriptInterface public void resumePages(){ DlService.pausedPages=false; if(DlService.onResumePages!=null)DlService.onResumePages.run(); }
    @JavascriptInterface public void pauseDownload(){ if("pages".equals(DlService.kind))pausePages(); else pauseAudio(); }
    @JavascriptInterface public void resumeDownload(){ if("pages".equals(DlService.kind))resumePages(); else resumeAudio(); }
    @JavascriptInterface public int pagesCount(){ return pagesCountT("madani"); }
    @JavascriptInterface public int pagesCountT(String t){ if(!validTheme(t))return 0; Integer c=pagesCachedMap.get(t); return c!=null?c:pagesHave(t); }
    @JavascriptInterface public void pagesCountAsync(){ pagesCountAsyncT("madani"); }
    @JavascriptInterface public void pagesCountAsyncT(final String t){ if(!validTheme(t))return;
      new Thread(new Runnable(){public void run(){
        Integer cc=pagesCachedMap.get(t); final int c=cc!=null?cc:pagesHave(t);
        runOnUiThread(new Runnable(){public void run(){ w.evaluateJavascript("onPagesCount("+c+",'"+t+"')",null); }});
      }}).start();
    }
    @JavascriptInterface public void ensurePage(final int n){ ensurePageT("madani",n); }
    @JavascriptInterface public void ensurePageT(final String t,final int n){ if(!validTheme(t)||n<1||n>604)return;
      if(pageLocal(t,n)){ runOnUiThread(new Runnable(){public void run(){ w.evaluateJavascript("onPageFetched("+n+",1,'"+t+"')",null); }}); return; }
      new Thread(new Runnable(){public void run(){
        final boolean ok=fetchPage(t,n);
        runOnUiThread(new Runnable(){public void run(){ w.evaluateJavascript("onPageFetched("+n+","+(ok?1:0)+",'"+t+"')",null); }});
      }}).start();
    }
    @JavascriptInterface public String pageSrc(int n){ return pageSrcT("madani",n); }
    @JavascriptInterface public String pageSrcT(String t,int n){ if(!validTheme(t)||n<1||n>604)return ""; File f=pageFile(t,n);
      if(pageLocal(t,n)) return android.net.Uri.fromFile(f).toString();
      return theme(t)[1]!=null?theme(t)[1]+f.getName():""; }
    @JavascriptInterface public void cancelPages(){ pageCancel=true; if(!DlService.pausedPages&&!audioBusy) DlService.dismiss(Main.this); }
    @JavascriptInterface public void downloadPages(){ downloadPagesT("madani"); }
    @JavascriptInterface public void downloadPagesT(final String t){
      if(pageDownloading||!validTheme(t)) return; pageDownloading=true; pageCancel=false; DlService.pausedPages=false;
      jobTitle="تحميل صفحات المصحف دون إنترنت";
      DlService.onPausePages=new Runnable(){public void run(){ pageCancel=true;
        DlService.update(Main.this,"pages",jobTitle,"توقّف التحميل مؤقتاً — اضغط استئناف للإكمال",DlService.pct); }};
      DlService.onResumePages=new Runnable(){public void run(){ downloadPagesT(t); }};
      DlService.show(Main.this,"pages",jobTitle,"جارٍ تحميل الصفحات...",0);
      new Thread(new Runnable(){public void run(){
        if(theme(t)[3]!=null) downloadZipPages(t); else downloadSinglePages(t);
        pageDownloading=false;
      }}).start();
    }
    void downloadSinglePages(final String t){
        int done=pagesHave(t),failed=0;
        for(int n=1;n<=604;n++){
          if(pageCancel) break;
          if(pageLocal(t,n)) continue;
          if(fetchPage(t,n)){ done++; if(done%2==0||done>=604) reportPages(t,done,failed,0); }
          else if(!pageCancel){ failed++; reportPages(t,done,failed,0); }
        }
        pagesCachedMap.put(t,done);
        reportPages(t,done,failed,1);
    }
    void downloadZipPages(final String t){
        int have=pagesHave(t);
        if(have>=604){ reportPages(t,604,0,1); return; }
        File dir=themeDir(t), zip=new File(dir,"pages.zip"), part=new File(dir,"pages.zip.part");
        try{
          if(!zip.exists()){
            long havePart=part.exists()?part.length():0;
            HttpURLConnection c=(HttpURLConnection)new URL(theme(t)[3]).openConnection();
            c.setConnectTimeout(20000); c.setReadTimeout(60000);
            c.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android)");
            if(havePart>0) c.setRequestProperty("Range","bytes="+havePart+"-");
            int code=c.getResponseCode();
            if(badContentType(c.getContentType())) throw new IOException();
            if(code==200&&havePart>0){ havePart=0; part.delete(); }
            else if(code!=200&&code!=206) throw new IOException();
            long len=c.getContentLength(), total=len>0?havePart+len:-1, got=havePart; int k,lastPct=-1; byte[] buf=new byte[65536];
            if(total>MAX_ZIP_BYTES||havePart>MAX_ZIP_BYTES) throw new IOException();
            InputStream in=c.getInputStream(); OutputStream os=new FileOutputStream(part,havePart>0);
            while((k=in.read(buf))>0){ if(pageCancel||DlService.pausedPages){ os.close(); in.close(); c.disconnect();
                reportPages(t,have,0,1); return; }
              got+=k; if(got>MAX_ZIP_BYTES) throw new IOException();
              os.write(buf,0,k);
              int pct=total>0?(int)(got*100/total):0;
              if(pct!=lastPct){ lastPct=pct; reportPages(t,have+(604-have)*pct/100,0,0); } }
            os.close(); in.close(); c.disconnect();
            if(total>0&&got<total) throw new IOException();
            if(!part.renameTo(zip)) throw new IOException();
          }
          java.util.zip.ZipInputStream zin=new java.util.zip.ZipInputStream(new BufferedInputStream(new FileInputStream(zip)));
          java.util.zip.ZipEntry e; int done=have; int entries=0;
          String dirCanon=dir.getCanonicalPath();
          while((e=zin.getNextEntry())!=null){
            if(pageCancel){ zin.close(); reportPages(t,pagesHave(t),0,1); return; }
            if(++entries>2000) throw new IOException("zip entries");
            String name=e.getName();
            // Zip Slip guard: only pageNNN.png directly under the theme dir.
            String baseName=name.substring(name.lastIndexOf('/')+1);
            if(name.startsWith(theme(t)[4])&&baseName.matches("page\\d{3}\\.png")
                &&!name.contains("..")&&!name.startsWith("/")){
              File out=new File(dir,baseName);
              if(out.getCanonicalPath().startsWith(dirCanon+File.separator)&&!validPage(out)){
                File tmp=new File(out.getPath()+".part");
                OutputStream os=new FileOutputStream(tmp); byte[] buf=new byte[65536]; int k; long gotE=0;
                while((k=zin.read(buf))>0){ gotE+=k; if(gotE>MAX_PAGE_BYTES)break; os.write(buf,0,k); }
                os.close();
                if(gotE<=MAX_PAGE_BYTES&&validPage(tmp)&&tmp.renameTo(out)){ done++; if(done%10==0) reportPages(t,done,0,0); }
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
      for(String id:RECITERS.keySet()){ if("alaa".equals(id))continue;
        File d=new File(root,"audio/"+id); if(!d.isDirectory())continue;
        r.append("audio:").append(id).append(':').append(dirBytes(d)).append(':').append(countMatching(d,".mp3")).append('\n'); }
      return r.toString(); }
    @JavascriptInterface public int deleteTheme(String t){
      if(pageDownloading||!THEMES.containsKey(t)) return 0;
      if("night".equals(t)||"cream".equals(t)) t="madani";
      deleteTree(new File(getExternalFilesDir(null),theme(t)[0]));
      localPagesMap.remove(t); pagesCachedMap.remove(t);
      if("madani".equals(t)){ localPagesMap.remove("night"); pagesCachedMap.remove("night"); localPagesMap.remove("cream"); pagesCachedMap.remove("cream"); }
      return 1; }
    @JavascriptInterface public int deleteAudio(String id){
      if(!validReciter(id)||id.equals(audioDownloadingId)) return 0;
      if("alaa".equals(id)){ File[] fs=getExternalFilesDir(null).listFiles();
        if(fs!=null) for(File f:fs) if(f.isFile()&&f.getName().matches("\\d{3}\\.mp3")) f.delete(); }
      else deleteTree(new File(getExternalFilesDir(null),"audio/"+id));
      return 1; }

    @JavascriptInterface public void requestLocation(){
      if(Build.VERSION.SDK_INT>=23&&checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION")!=android.content.pm.PackageManager.PERMISSION_GRANTED)
        requestPermissions(new String[]{"android.permission.ACCESS_COARSE_LOCATION"},8);
      else fetchLocation();
    }
    @JavascriptInterface public void requestNotifPerm(){
      if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)
        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7);
    }
    @JavascriptInterface public void schedulePrayers(String json){
      if(json==null||json.length()>200000) return;
      getSharedPreferences("prayer",MODE_PRIVATE).edit().putString("list",json).apply();
      // Legacy list only: schedulePrayerConfig performs the single
      // reschedule, so a tap never triggers two full alarm rebuilds.
    }
    @JavascriptInterface public void schedulePrayerConfig(String json){
      if(json==null||json.length()>20000) return;
      try{ new org.json.JSONObject(json); }catch(Exception e){ return; }
      getSharedPreferences("prayer",MODE_PRIVATE).edit().putString("config",json).apply();
      PrayerReceiver.scheduleAll(Main.this);
    }
    @JavascriptInterface public String prayerPerms(){
      android.app.AlarmManager am=(android.app.AlarmManager)getSystemService(ALARM_SERVICE);
      int exact=(Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms())?1:0;
      int notif=(Build.VERSION.SDK_INT<33||checkSelfPermission("android.permission.POST_NOTIFICATIONS")==android.content.pm.PackageManager.PERMISSION_GRANTED)?1:0;
      int battery=1;
      try{ android.os.PowerManager pm=(android.os.PowerManager)getSystemService(POWER_SERVICE);
        battery=pm.isIgnoringBatteryOptimizations(getPackageName())?1:0; }catch(Exception e){}
      return exact+","+notif+","+battery;
    }
    @JavascriptInterface public void stopAdhan(){
      try{ Intent i=new Intent(Main.this,AdhanService.class);
        i.setAction(AdhanService.ACTION_STOP); startService(i); }catch(Exception e){}
    }
    @JavascriptInterface public void openBatterySettings(){
      try{ Intent i=new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        android.net.Uri.parse("package:"+getPackageName())); startActivity(i); }
      catch(Exception e){ try{ startActivity(new Intent(
        android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); }catch(Exception e2){} }
    }
    @JavascriptInterface public void openExactSettings(){
      try{ Intent i=new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
        android.net.Uri.parse("package:"+getPackageName())); startActivity(i); }catch(Exception e){}
    }
    @JavascriptInterface public void openLocationSettings(){
      pendingLocationRetry=true;
      try{ startActivity(new Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)); }
      catch(Exception e){ try{ startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); }
        catch(Exception e2){ pendingLocationRetry=false; jsCall("onLocationError('service')"); } }
    }
    @JavascriptInterface public void openAppSettings(){
      pendingLocationRetry=true;
      try{ Intent i=new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        android.net.Uri.parse("package:"+getPackageName())); startActivity(i); }
      catch(Exception e){ pendingLocationRetry=false; jsCall("onLocationError('permission')"); }
    }
    @JavascriptInterface public void download(final int n){ startSingle("alaa",n); }
    @JavascriptInterface public void startCompass(){ Main.this.startCompass(32.2994,-9.2372); }
    @JavascriptInterface public void startCompassAt(double lat,double lon){
      if(lat<-90||lat>90||lon<-180||lon>180){lat=32.2994;lon=-9.2372;}
      Main.this.startCompass(lat,lon); }
    @JavascriptInterface public void stopCompass(){ Main.this.stopCompass(); }
    @JavascriptInterface public void vibrateShort(){ try{ Vibrator v=(Vibrator)getSystemService(VIBRATOR_SERVICE);
      if(v!=null){ if(Build.VERSION.SDK_INT>=26) v.vibrate(VibrationEffect.createOneShot(60,VibrationEffect.DEFAULT_AMPLITUDE)); else v.vibrate(60); } }catch(Exception e){} }
  }
}
