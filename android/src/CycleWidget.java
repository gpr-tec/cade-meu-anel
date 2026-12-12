package br.app.madu.ciclo;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.json.JSONObject;

/** Render only the next scheduled action. The launcher never receives diary text or controls. */
public final class CycleWidget extends AppWidgetProvider {
    private static final String TICK="br.app.madu.ciclo.REFRESH";
    private static final int FLAGS=PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
    private static final Locale PT=new Locale("pt","BR");

    static void refresh(Context c){
        AppWidgetManager manager=AppWidgetManager.getInstance(c);
        int[] ids=manager.getAppWidgetIds(new ComponentName(c,CycleWidget.class));
        if(ids.length==0)return;
        JSONObject snapshot=null;
        try{
            snapshot=new JSONObject(Alerts.store(c).getString("data","{}")).optJSONObject("widget");
        }catch(Exception ignored){}
        LocalDateTime now=LocalDateTime.now().withSecond(0).withNano(0);
        LocalDateTime tick=now.toLocalDate().plusDays(1).atStartOfDay();
        LocalDateTime due=null;
        if(snapshot!=null){
            try { due=LocalDateTime.parse(snapshot.getString("local")); }
            catch(Exception ignored){}
        }
        boolean away=snapshot!=null && snapshot.optBoolean("away");
        String value="Abrir", caption="configurar", phase="Seu ciclo", day="Abrir app", time="";
        float portion=0;
        int color=0xffa5edaf;
        if(due!=null){
            long days=due.toLocalDate().toEpochDay()-now.toLocalDate().toEpochDay();
            boolean pending=now.isAfter(due);
            boolean pause=snapshot.optBoolean("pause");
            int span=snapshot.optInt("span");
            if(span>0)portion=Math.max(0,Math.min(1,1-days/(float)span));
            color=pending||away?0xffffcb8a:pause?0xffd5e884:0xff9be8b2;
            value=away?"Abrir":days==0?"Hoje":String.valueOf(Math.abs(days));
            caption=away?"conferir":days==0?(pending?"pendente":due.format(DateTimeFormatter.ofPattern("HH:mm"))):
                (Math.abs(days)==1?"dia":"dias")+(pending?" de atraso":"");
            phase=away?"Conferir registro":(snapshot.optBoolean("remove")?"Retirada":"Inserção")+(pending?" pendente":" prevista");
            day=due.format(DateTimeFormatter.ofPattern("d 'de' MMM",PT)).replace(".","");
            time=due.format(DateTimeFormatter.ofPattern("HH:mm"));
            if(!pending && due.plusMinutes(1).isBefore(tick))tick=due.plusMinutes(1);
        }
        Bitmap image=gauge(value,caption,portion,color);
        for(int id:ids){
            Bundle options=manager.getAppWidgetOptions(id);
            boolean wide=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)>=220;
            RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
            v.setImageViewBitmap(R.id.gauge,image);
            v.setContentDescription(R.id.gauge,value+" "+caption+(wide?"":", "+day+" "+time));
            v.setViewVisibility(R.id.details,wide?View.VISIBLE:View.GONE);
            v.setTextViewText(R.id.phase,phase);
            v.setTextViewText(R.id.day,day);
            v.setTextViewText(R.id.clock,time);
            Intent launch=new Intent(c,Main.class).setAction("br.app.madu.ciclo.TODAY");
            v.setOnClickPendingIntent(R.id.panel,PendingIntent.getActivity(c,42,launch,FLAGS));
            manager.updateAppWidget(id,v);
        }
        // This non-waking refresh is independent of notification permission.
        c.getSystemService(AlarmManager.class).set(AlarmManager.RTC,
            tick.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),tickIntent(c));
    }

    static Bitmap gauge(String value,String caption,float portion,int color){
        Bitmap b=Bitmap.createBitmap(384,384,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(b);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(19);p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xff386653);
        canvas.drawCircle(192,192,173,p);
        p.setColor(color);
        canvas.drawArc(19,19,365,365,-90,360*portion,false,p);
        p.setStyle(Paint.Style.FILL);
        double theta=2*Math.PI*portion;
        canvas.drawCircle(192+173*(float)Math.sin(theta),192-173*(float)Math.cos(theta),14,p);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);p.setColor(0xfffbfff5);
        p.setTextSize(value.length()<3?139:95);
        if(p.measureText(value)>268)p.setTextSize(268*p.getTextSize()/p.measureText(value));
        canvas.drawText(value,192,164-(p.ascent()+p.descent())/2,p);
        p.setTypeface(Typeface.DEFAULT);p.setColor(color);
        p.setTextSize(caption.length()>9?35:46);
        canvas.drawText(caption,192,266,p);
        return b;
    }
    private static PendingIntent tickIntent(Context c){
        return PendingIntent.getBroadcast(c,0,new Intent(c,CycleWidget.class).setAction(TICK),FLAGS);
    }
    @Override public void onReceive(Context c,Intent i){
        if(TICK.equals(i.getAction()))refresh(c);
        else super.onReceive(c,i);
    }
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){refresh(c);}
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle opts){refresh(c);}
    @Override public void onDisabled(Context c){c.getSystemService(AlarmManager.class).cancel(tickIntent(c));}
}
