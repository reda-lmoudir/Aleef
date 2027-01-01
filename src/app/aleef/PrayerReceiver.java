package app.aleef;
import android.app.*; import android.content.*; import android.os.*;
public class PrayerReceiver extends BroadcastReceiver {
  public void onReceive(Context c,Intent i){
    String name=i.getStringExtra("name"); if(name==null)name="الصلاة";
    String type=i.getStringExtra("type"); if(type==null)type=i.getBooleanExtra("sound",true)?"notif":"silent";
    if("adhan".equals(type)){
      Intent svc=new Intent(c,AdhanService.class);
      svc.setAction(AdhanService.ACTION_START);
      svc.putExtra("name",name);
      svc.putExtra("city",i.getStringExtra("city"));
      svc.putExtra("voice",i.getStringExtra("voice"));
      try{
        if(Build.VERSION.SDK_INT>=26)c.startForegroundService(svc); else c.startService(svc);
      }catch(Exception e){ notifyPrayer(c,name,false); }
    }else if("reminder".equals(type)||"reminder_vibrate".equals(type)){
      int mins=i.getIntExtra("mins",10);
      boolean vib="reminder_vibrate".equals(type);
      notify(c,"اقترب وقت صلاة "+name,
        "بعد "+mins+" دقيقة • استعد للصلاة",
        vib?"adhan_reminder_vibrate":"adhan_reminder","تذكير قبل الأذان",vib?"vibrate":"sound");
    }else if("vibrate".equals(type)){
      notify(c,"حان وقت صلاة "+name,"أليف - Aleef • اهتزاز فقط بلا صوت",
        "adhan_vibrate","تنبيهات الأذان بالاهتزاز","vibrate");
    }else if("mute".equals(type)||"silent".equals(type)){
      notify(c,"حان وقت صلاة "+name,"أليف - Aleef • كتم: بلا صوت ولا اهتزاز",
        "adhan_silent","تنبيهات الأذان الصامتة","mute");
    }else{
      notifyPrayer(c,name,false);
    }
    scheduleAll(c);
  }
  void notifyPrayer(Context c,String name,boolean silent){
    notify(c,"حان وقت صلاة "+name,"أليف - Aleef • مواقيت الصلاة",
      silent?"adhan_silent":"adhan",silent?"تنبيهات الأذان الصامتة":"تنبيهات الأذان",silent?"mute":"sound");
  }
  void notify(Context c,String title,String text,String channel,String channelName,String mode){
    boolean sound="sound".equals(mode), vib="vibrate".equals(mode);
    NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
    if(Build.VERSION.SDK_INT>=26){
      NotificationChannel ch=new NotificationChannel(channel,channelName,
        "mute".equals(mode)?NotificationManager.IMPORTANCE_DEFAULT:NotificationManager.IMPORTANCE_HIGH);
      if(!sound)ch.setSound(null,null);
      ch.enableVibration(vib||sound);
      if(vib||sound)ch.setVibrationPattern(new long[]{0,400,200,400,200,600});
      nm.createNotificationChannel(ch);
    }
    Intent open=new Intent(c,Main.class); open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
    PendingIntent pi=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b=Build.VERSION.SDK_INT>=26
      ?new Notification.Builder(c,channel):new Notification.Builder(c);
    b.setSmallIcon(android.R.drawable.ic_dialog_info)
     .setContentTitle(title).setContentText(text)
     .setContentIntent(pi).setAutoCancel(true).setPriority(Notification.PRIORITY_HIGH);
    if(sound)b.setDefaults(Notification.DEFAULT_SOUND|Notification.DEFAULT_VIBRATE);
    else if(vib){b.setDefaults(Notification.DEFAULT_VIBRATE);b.setVibrate(new long[]{0,400,200,400,200,600});}
    try{nm.notify((int)(System.currentTimeMillis()%100000),b.build());}catch(Exception e){}
  }
  static void scheduleAll(Context c){
    SharedPreferences sp=c.getSharedPreferences("prayer",Context.MODE_PRIVATE);
    AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
    int oldCount=sp.getInt("count",0);
    for(int i=0;i<oldCount;i++){
      Intent it=new Intent(c,PrayerReceiver.class);
      PendingIntent pi=PendingIntent.getBroadcast(c,1000+i,it,PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
      if(pi!=null){am.cancel(pi);pi.cancel();}
    }
    int idx=0; long now=System.currentTimeMillis();
    // Preferred: recompute from saved config so scheduling renews itself
    // at every adhan/boot for the next 14 days, without opening the app.
    String cfg=sp.getString("config",null);
    if(cfg!=null){
      try{
        org.json.JSONObject o=new org.json.JSONObject(cfg);
        double lat=o.optDouble("lat",32.2994),lon=o.optDouble("lon",-9.2372);
        String method=o.optString("method","morocco");
        boolean hanafi=o.optBoolean("hanafi",false);
        boolean adhanOn=o.optBoolean("adhanOn",true),prSound=o.optBoolean("prSound",true);
        String voice=o.optString("voice","makkah"),city=o.optString("city","");
        int remind=o.optInt("remind",10);
        org.json.JSONObject modes=o.optJSONObject("modes");
        org.json.JSONObject adjO=o.optJSONObject("adj");
        int[] adj=new int[6];
        for(int i=0;i<6;i++)adj[i]=adjO!=null?Math.max(-30,Math.min(30,adjO.optInt(PrayerCalc.KEYS[i],0))):0;
        java.util.Calendar day=java.util.Calendar.getInstance();
        for(int d=0;d<14;d++){
          long[] times=PrayerCalc.calcDay(day,lat,lon,method,hanafi,adj);
          for(int i=0;i<6;i++){
            if(i==1)continue; // sunrise: no adhan
            String mode=modes!=null?modes.optString(PrayerCalc.KEYS[i],"sound"):"sound";
            if(!"mute".equals(mode)&&!"vibrate".equals(mode))mode="sound";
            String type="mute".equals(mode)?"mute":"vibrate".equals(mode)?"vibrate":
              (adhanOn?"adhan":(prSound?"notif":"silent"));
            if(times[i]>now)idx=setAlarm(c,am,idx,times[i],PrayerCalc.NAMES[i],type,voice,city,remind,prSound);
            long rt=times[i]-remind*60000L;
            if(!"mute".equals(mode)&&remind>0&&rt>now)
              idx=setAlarm(c,am,idx,rt,PrayerCalc.NAMES[i],
                "vibrate".equals(mode)?"reminder_vibrate":"reminder",voice,city,remind,prSound);
          }
          day.add(java.util.Calendar.DAY_OF_MONTH,1);
        }
        sp.edit().putInt("count",idx).apply();
        return;
      }catch(Exception e){ /* fall through to legacy list */ }
    }
    String json=sp.getString("list","[]");
    try{
      org.json.JSONArray arr=new org.json.JSONArray(json);
      for(int i=0;i<arr.length();i++){
        org.json.JSONObject o=arr.getJSONObject(i); long t=o.optLong("t",0);
        if(t<=now)continue;
        idx=setAlarm(c,am,idx,t,o.optString("name","الصلاة"),
          o.optString("type",o.optInt("sound",1)==1?"notif":"silent"),
          o.optString("voice","makkah"),o.optString("city",""),
          o.optInt("mins",10),o.optInt("sound",1)==1);
      }
    }catch(Exception e){}
    sp.edit().putInt("count",idx).apply();
  }
  static int setAlarm(Context c,AlarmManager am,int idx,long t,String name,String type,
      String voice,String city,int mins,boolean sound){
    Intent it=new Intent(c,PrayerReceiver.class);
    it.putExtra("name",name);it.putExtra("type",type);it.putExtra("voice",voice);
    it.putExtra("city",city);it.putExtra("mins",mins);it.putExtra("sound",sound);
    PendingIntent pi=PendingIntent.getBroadcast(c,1000+idx,it,
      PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    boolean exact=Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms();
    try{
      if(exact)am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t,pi);
      else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t,pi);
    }catch(Exception e){
      try{am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t,pi);}catch(Exception e2){}
    }
    return idx+1;
  }
}
