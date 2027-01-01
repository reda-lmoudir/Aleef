package app.aleef;
import android.app.*; import android.content.*; import android.media.*; import android.os.*;

// Full adhan playback: foreground service so the call keeps sounding with the
// app closed, with a "stop adhan" notification action. Audio uses the alarm
// stream (like an alarm clock) and requests audio focus so recitation or
// other media pauses/ducks instead of overlapping the adhan.
public class AdhanService extends Service {
  static final String ACTION_START="app.aleef.ADHAN_START";
  static final String ACTION_STOP="app.aleef.ADHAN_STOP";
  static final int NOTIF_ID=7701;
  MediaPlayer player;
  AudioManager am;
  AudioFocusRequest focusReq;
  final AudioManager.OnAudioFocusChangeListener focusListener=new AudioManager.OnAudioFocusChangeListener(){
    public void onAudioFocusChange(int change){
      if(change==AudioManager.AUDIOFOCUS_LOSS||change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) stopAdhan();
    }};
  public IBinder onBind(Intent i){ return null; }
  public int onStartCommand(Intent i,int flags,int startId){
    if(i!=null&&ACTION_STOP.equals(i.getAction())){ stopAdhan(); return START_NOT_STICKY; }
    String name=i!=null?i.getStringExtra("name"):null; if(name==null)name="الصلاة";
    String city=i!=null?i.getStringExtra("city"):null; if(city==null)city="";
    String voice=i!=null?i.getStringExtra("voice"):null;
    if(voice==null||!("makkah".equals(voice)||"madinah".equals(voice)||"moroccan".equals(voice)||"mala".equals(voice)))voice="makkah";
    // Tell the open app (if any) to pause recitation before the adhan starts.
    try{ sendBroadcast(new Intent("app.aleef.ADHAN_PLAYING").setPackage(getPackageName())); }catch(Exception e){}
    try{ startForeground(NOTIF_ID,buildNotification(name,city)); }
    catch(Exception e){
      // Foreground start denied (background limits): fall back to a plain
      // high-importance notification and still try to sound the adhan.
      try{ ((NotificationManager)getSystemService(NOTIFICATION_SERVICE))
        .notify(NOTIF_ID,buildNotification(name,city)); }catch(Exception e2){}
    }
    play(voice);
    return START_NOT_STICKY;
  }
  Notification buildNotification(String name,String city){
    NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
    if(Build.VERSION.SDK_INT>=26){
      NotificationChannel ch=new NotificationChannel("adhan_full","الأذان",NotificationManager.IMPORTANCE_HIGH);
      ch.setSound(null,null); ch.enableVibration(true);
      nm.createNotificationChannel(ch);
    }
    Intent open=new Intent(this,Main.class);
    open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
    PendingIntent pi=PendingIntent.getActivity(this,0,open,
      PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    Intent stop=new Intent(this,AdhanService.class); stop.setAction(ACTION_STOP);
    PendingIntent stopPi=PendingIntent.getService(this,1,stop,
      PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b=Build.VERSION.SDK_INT>=26
      ?new Notification.Builder(this,"adhan_full"):new Notification.Builder(this);
    b.setSmallIcon(android.R.drawable.ic_dialog_info)
     .setContentTitle("حان وقت صلاة "+name)
     .setContentText("الأذان يُرفع الآن"+(city.isEmpty()?"":" • "+city))
     .setContentIntent(pi).setOngoing(true).setPriority(Notification.PRIORITY_HIGH)
     .addAction(new Notification.Action.Builder(null,"إيقاف الأذان",stopPi).build());
    return b.build();
  }
  void play(String voice){
    releasePlayer();
    am=(AudioManager)getSystemService(AUDIO_SERVICE);
    AudioAttributes attrs=new AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_ALARM)
      .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    try{
      if(Build.VERSION.SDK_INT>=26){
        focusReq=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
          .setAudioAttributes(attrs).setOnAudioFocusChangeListener(focusListener).build();
        am.requestAudioFocus(focusReq);
      }else{
        am.requestAudioFocus(focusListener,AudioManager.STREAM_ALARM,AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
      }
    }catch(Exception e){}
    try{
      player=new MediaPlayer();
      player.setAudioAttributes(attrs);
      android.content.res.AssetFileDescriptor afd=getAssets().openFd("adhan/"+voice+".mp3");
      player.setDataSource(afd.getFileDescriptor(),afd.getStartOffset(),afd.getLength());
      afd.close();
      player.setOnCompletionListener(new MediaPlayer.OnCompletionListener(){
        public void onCompletion(MediaPlayer mp){ stopAdhan(); }});
      player.setOnErrorListener(new MediaPlayer.OnErrorListener(){
        public boolean onError(MediaPlayer mp,int what,int extra){ stopAdhan(); return true; }});
      player.prepare();
      player.start();
    }catch(Exception e){ stopAdhan(); }
  }
  void releasePlayer(){
    if(player!=null){ try{player.stop();}catch(Exception e){}
      try{player.release();}catch(Exception e){} player=null; }
  }
  void stopAdhan(){
    releasePlayer();
    try{
      if(am!=null){
        if(Build.VERSION.SDK_INT>=26&&focusReq!=null)am.abandonAudioFocusRequest(focusReq);
        else am.abandonAudioFocus(focusListener);
      }
    }catch(Exception e){}
    try{ stopForeground(true); }catch(Exception e){}
    try{ ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).cancel(NOTIF_ID); }catch(Exception e){}
    stopSelf();
  }
  public void onDestroy(){ releasePlayer(); super.onDestroy(); }
}
