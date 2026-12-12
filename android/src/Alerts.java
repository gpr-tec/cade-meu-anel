package br.app.madu.ciclo;

import android.app.*;
import android.content.*;
import android.os.Build;
import java.time.*;
import java.util.*;
import org.json.*;

public final class Alerts extends BroadcastReceiver {
    private static final String CHANNEL="agenda";
    private static final String FIRE="br.app.madu.ciclo.FIRE";
    private static final int FLAGS=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
    static SharedPreferences store(Context c){return c.getSharedPreferences("private",Context.MODE_PRIVATE);}
    static void channel(Context c){
        c.getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel(CHANNEL,"Lembretes",NotificationManager.IMPORTANCE_HIGH));
    }
    static boolean enabled(Context c){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        NotificationChannel channel=nm.getNotificationChannel(CHANNEL);
        return nm.areNotificationsEnabled() && channel!=null && channel.getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    static boolean precise(Context c){
        return Build.VERSION.SDK_INT<31 || c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }
    static synchronized boolean save(Context c,String text){
        try {new JSONObject(text).getJSONArray("alarms");} catch(JSONException e){return false;}
        if(!store(c).edit().putString("data",text).commit())return false;
        c.getSystemService(NotificationManager.class).cancelAll();
        reconcile(c);
        return true;
    }
    // Each logical event keeps one native alarm. Resolve its wall clock again after travel or reboot.
    static synchronized void reconcile(Context c){
        // Launcher failures should never prevent saving a record or setting alarms.
        try { CycleWidget.refresh(c); }
        catch (RuntimeException ex) { android.util.Log.w("CycleWidget","Launcher unavailable"); }
        SharedPreferences prefs=store(c);
        AlarmManager am=c.getSystemService(AlarmManager.class);
        try {
            JSONObject data=new JSONObject(prefs.getString("data","{}"));
            JSONArray alarms=data.optJSONArray("alarms");
            if(alarms==null)return;
            long now=System.currentTimeMillis();
            TreeMap<Long,String> queue=new TreeMap<>();
            for(int i=0;i<alarms.length();i++){
                JSONObject event=alarms.getJSONObject(i);
                long time=LocalDateTime.parse(event.getString("local")).atZone(ZoneId.systemDefault())
                        .toInstant().toEpochMilli()+event.optInt("offset")*60000L;
                if(time>now) queue.merge(time,event.getString("text"),(a,b)->a.equals(b)?a:"Há lembretes na sua agenda. Abra o app.");
            }
            int previous=prefs.getInt("size",0), index=0;
            if(!enabled(c))queue.clear();
            int size=Math.min(queue.size(),128);
            prefs.edit().putInt("size",Math.max(previous,size)).apply();
            for(Map.Entry<Long,String> item:queue.entrySet()){
                if(index==size)break;
                long time=item.getKey();
                PendingIntent pi=pending(c,index++,time,item.getValue());
                if(precise(c))am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,time,pi);
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,time,pi);
            }
            for(int i=index;i<previous;i++)am.cancel(pending(c,i,0,""));
            prefs.edit().putInt("size",index).putBoolean("healthy",true).apply();
        } catch(Exception e){prefs.edit().putBoolean("healthy",false).apply();}
    }
    static PendingIntent pending(Context c,int id,long time,String msg){
        Intent i=new Intent(c,Alerts.class).setAction(FIRE).putExtra("time",time).putExtra("text",msg);
        return PendingIntent.getBroadcast(c,id,i,FLAGS);
    }
    @Override public void onReceive(Context c,Intent intent){
        if(FIRE.equals(intent.getAction()) && enabled(c)){
            String message=intent.getStringExtra("text");
            long when=intent.getLongExtra("time",0);
            if(message!=null && !message.isEmpty() && when>0 && when<=System.currentTimeMillis()+1000){
                Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.status)
                    .setContentTitle("Lembrete").setContentText(message).setAutoCancel(true)
                    .setVisibility(Notification.VISIBILITY_PRIVATE)
                    .setContentIntent(PendingIntent.getActivity(c,0,new Intent(c,Main.class),FLAGS)).build();
                c.getSystemService(NotificationManager.class).notify(1,n);
            }
        }
        reconcile(c);
    }
}
