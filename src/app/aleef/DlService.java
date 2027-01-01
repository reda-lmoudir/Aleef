package app.aleef;
import android.app.*;
import android.content.*;
import android.os.*;
public class DlService extends Service {
  public static volatile boolean paused=false; // legacy mirror of current kind
  public static volatile boolean pausedAudio=false, pausedPages=false;
  public static volatile boolean active=false;
  public static volatile String kind="audio";
  public static volatile String title="تحميل أليف", text="جارٍ التحميل...";
  public static volatile int pct=0;
  public static Runnable onPause, onResume; // legacy (current kind)
  public static Runnable onPauseAudio, onResumeAudio, onPausePages, onResumePages;
  static final int NID=71;
  static final String CH="aleef_downloads";
  public IBinder onBind(Intent i){ return null; }
  public int onStartCommand(Intent i,int flags,int startId){
    String a=i!=null?i.getAction():null;
    if(i==null||(!active&&a==null)){ stopSelf(); return START_NOT_STICKY; }
    if("PAUSE".equals(a)){
      if("pages".equals(kind)){ pausedPages=true; if(onPausePages!=null)onPausePages.run(); }
      else { pausedAudio=true; if(onPauseAudio!=null)onPauseAudio.run(); }
      paused=true;
    }
    else if("RESUME".equals(a)){
      if("pages".equals(kind)){ pausedPages=false; if(onResumePages!=null)onResumePages.run(); }
      else { pausedAudio=false; if(onResumeAudio!=null)onResumeAudio.run(); }
      paused=false;
    }
    if(!active&&a==null){ stopSelf(); return START_NOT_STICKY; }
    try{ startForeground(NID,build(this)); }catch(Exception e){}
    return START_NOT_STICKY;
  }
  static boolean isPaused(String k){ return "pages".equals(k)?pausedPages:pausedAudio; }
  static void channel(Context c){
    if(Build.VERSION.SDK_INT>=26){
      NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
      if(nm.getNotificationChannel(CH)==null){
        NotificationChannel ch=new NotificationChannel(CH,"تحميلات أليف",NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("تقدم تحميل السور والمصحف دون إنترنت");
        nm.createNotificationChannel(ch);
      }
    }
  }
  static Notification build(Context c){
    channel(c);
    Intent open=new Intent(c,Main.class); open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
    PendingIntent pi=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,CH):new Notification.Builder(c);
    b.setSmallIcon(paused?android.R.drawable.stat_sys_download_done:android.R.drawable.stat_sys_download)
     .setContentTitle(title).setContentText(text).setContentIntent(pi)
     .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false);
    if(pct>=0) b.setProgress(100,Math.min(100,pct),false); else b.setProgress(0,0,true);
    Intent act=new Intent(c,DlService.class); act.setAction(paused?"RESUME":"PAUSE");
    PendingIntent api=PendingIntent.getService(c,1,act,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    b.addAction(paused?android.R.drawable.ic_media_play:android.R.drawable.ic_media_pause,paused?"استئناف":"إيقاف مؤقت",api);
    return b.build();
  }
  public static void show(Context c,String t,String x,int p){ show(c,kind,t,x,p); }
  public static void show(Context c,String k,String t,String x,int p){
    kind=k; active=true; paused=isPaused(k);
    title=t; text=x; pct=p;
    try{
      Intent i=new Intent(c,DlService.class);
      if(Build.VERSION.SDK_INT>=26) c.startForegroundService(i); else c.startService(i);
    }catch(Exception e){
      try{ NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE); nm.notify(NID,build(c)); }catch(Exception e2){}
    }
  }
  public static void update(Context c,String t,String x,int p){ update(c,kind,t,x,p); }
  public static void update(Context c,String k,String t,String x,int p){
    if(active&&!k.equals(kind)) return; // other job owns the notification
    kind=k; paused=isPaused(k);
    title=t; text=x; pct=p;
    try{ NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE); nm.notify(NID,build(c)); }catch(Exception e){}
  }
  public static void complete(Context c,String t,String x){ complete(c,kind,t,x); }
  public static void complete(Context c,String k,String t,String x){
    if("pages".equals(k)){pausedPages=false;onPausePages=null;onResumePages=null;}
    else {pausedAudio=false;onPauseAudio=null;onResumeAudio=null;}
    if(k.equals(kind)){ paused=false; onPause=null; onResume=null; active=false; }
    else return; // other job still running; keep its notification
    try{ c.stopService(new Intent(c,DlService.class)); }catch(Exception e){}
    try{
      channel(c);
      Intent open=new Intent(c,Main.class); open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
      PendingIntent pi=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
      Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,CH):new Notification.Builder(c);
      b.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle(t).setContentText(x)
       .setContentIntent(pi).setAutoCancel(true).setProgress(0,0,false);
      NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
      nm.notify(NID,b.build());
    }catch(Exception e){}
  }
  public static void dismiss(Context c){
    paused=false; pausedAudio=false; pausedPages=false; active=false;
    onPause=null; onResume=null; onPauseAudio=null; onResumeAudio=null;
    onPausePages=null; onResumePages=null;
    try{ c.stopService(new Intent(c,DlService.class)); }catch(Exception e){}
    try{ NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE); nm.cancel(NID); }catch(Exception e){}
  }
}
