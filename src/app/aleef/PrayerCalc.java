package app.aleef;
import java.util.*;
// Local astronomical prayer calculation (PrayTimes-style), ported from
// assets/prayer.js so adhan scheduling can renew itself in Java without
// opening the app. Returns minutes-from-midnight per key for a local date.
public class PrayerCalc {
  static final String[] KEYS={"fajr","sunrise","dhuhr","asr","maghrib","isha"};
  static final String[] NAMES={"الفجر","الشروق","الظهر","العصر","المغرب","العشاء"};
  static double sin(double d){return Math.sin(Math.toRadians(d));}
  static double cos(double d){return Math.cos(Math.toRadians(d));}
  static double tan(double d){return Math.tan(Math.toRadians(d));}
  static double fix(double a,double n){return a-n*Math.floor(a/n);}
  static double julian(int y,int m,int d){
    if(m<=2){y--;m+=12;}
    int A=y/100,B=2-A+A/4;
    return Math.floor(365.25*(y+4716))+Math.floor(30.6001*(m+1))+d+B-1524.5;
  }
  // method: fajrAngle, ishaAngle, ishaMinutes(0=angle), adj sunrise/dhuhr/maghrib
  static double[] method(String m){
    if("mwl".equals(m))return new double[]{18,17,0,0,0,0};
    if("egypt".equals(m))return new double[]{19.5,17.5,0,0,0,0};
    if("makkah".equals(m))return new double[]{18.5,0,90,0,0,0};
    if("karachi".equals(m))return new double[]{18,18,0,0,0,0};
    if("isna".equals(m))return new double[]{15,15,0,0,0,0};
    if("dubai".equals(m))return new double[]{18.2,18.2,0,0,0,0};
    if("qatar".equals(m))return new double[]{18,0,90,0,0,0};
    if("kuwait".equals(m))return new double[]{18,17.5,0,0,0,0};
    if("turkey".equals(m))return new double[]{18,17,0,0,0,0};
    return new double[]{19,17,0,-3,5,5}; // morocco
  }
  static class Sun{double decl,eqt;}
  static Sun sun(double jd){
    double D=jd-2451545,g=fix(357.529+0.98560028*D,360),q=fix(280.459+0.98564736*D,360);
    double L=fix(q+1.915*sin(g)+0.020*sin(2*g),360),e=23.439-0.00000036*D;
    double RA=fix(Math.toDegrees(Math.atan2(cos(e)*sin(L),cos(L)))/15,24);
    Sun s=new Sun();s.decl=Math.toDegrees(Math.asin(sin(e)*sin(L)));s.eqt=q/15-RA;return s;
  }
  // adj: user minute adjustments by key index (may be null)
  static long[] calcDay(Calendar date,double lat,double lon,String method,boolean hanafi,int[] adj){
    double[] M=method(method);
    TimeZone tz=date.getTimeZone();
    double tzH=tz.getOffset(date.getTimeInMillis())/3600000.0;
    double jd=julian(date.get(Calendar.YEAR),date.get(Calendar.MONTH)+1,date.get(Calendar.DAY_OF_MONTH))-lon/(15*24);
    double[] T={5,6,12,13,18,18}; // fajr sunrise dhuhr asr sunset isha (solar hours)
    for(int it=0;it<2;it++){
      double[] N=new double[6];
      N[0]=angle(jd,lat,M[0],T[0]/24,true);
      N[1]=angle(jd,lat,0.833,T[1]/24,true);
      N[2]=fix(12-sun(jd+T[2]/24).eqt,24);
      Sun s=sun(jd+T[3]/24);
      double alt=Math.toDegrees(Math.atan(1/((hanafi?2:1)+tan(Math.abs(lat-s.decl)))));
      N[3]=angle(jd,lat,-alt,T[3]/24,false);
      N[4]=angle(jd,lat,0.833,T[4]/24,false);
      N[5]=M[2]>0?0:angle(jd,lat,M[1],T[5]/24,false);
      T=N;
    }
    double maghrib=T[4];
    double isha=M[2]>0?maghrib+M[2]/60:T[5];
    double night=fix(T[1]-T[4],24);
    double fajrPortion=M[0]/60*night,ishaPortion=(M[1]==0?18:M[1])/60*night;
    if(fix(T[1]-T[0],24)>fajrPortion)T[0]=T[1]-fajrPortion;
    if(M[2]==0&&fix(isha-T[4],24)>ishaPortion)isha=T[4]+ishaPortion;
    double[] H={T[0],T[1],T[2],T[3],maghrib,isha};
    double[] methodAdj={0,M[3],M[4],0,M[5],0};
    long[] out=new long[6];
    for(int i=0;i<6;i++){
      double h=fix(H[i]+tzH-lon/15,24);
      h+=methodAdj[i]/60.0+(adj!=null?adj[i]/60.0:0);
      Calendar c=(Calendar)date.clone();
      c.set(Calendar.HOUR_OF_DAY,0);c.set(Calendar.MINUTE,0);
      c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);
      c.add(Calendar.MINUTE,(int)Math.round(h*60));
      out[i]=c.getTimeInMillis();
    }
    return out;
  }
  static double angle(double jd,double lat,double a,double t,boolean ccw){
    Sun s=sun(jd+t);
    double noon=fix(12-s.eqt,24);
    double v=Math.max(-1,Math.min(1,(-sin(a)-sin(s.decl)*sin(lat))/(cos(s.decl)*cos(lat))));
    double h=Math.toDegrees(Math.acos(v))/15;
    return noon+(ccw?-h:h);
  }
}
