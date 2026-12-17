package com.example.mednotify;

import android.app.*;
import android.content.*;
import android.media.AudioAttributes;
import android.os.Build;
import android.speech.tts.*;
import androidx.core.app.NotificationCompat;
import java.util.Locale;
import android.widget.Toast;

public class AlarmReceiver extends BroadcastReceiver {
    static final String CHANNEL="reminders";
    private TextToSpeech tts;
    static PendingIntent task(Context c,int id,String action,long stamp){
        Intent i=new Intent(c,AlarmReceiver.class).setAction(action)
            .putExtra("id",id).putExtra("stamp",stamp);
        return PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static void clear(Context c,int id){
        for(String key:new String[]{"ring","later"})
            c.getSystemService(AlarmManager.class).cancel(task(c,id,key,0));
        c.getSystemService(NotificationManager.class).cancel(id);
    }
    static boolean exact(Context c){
        return Build.VERSION.SDK_INT<31 || c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }
    static void set(Context c,int id,String key,long time){
        if(time<=0) return;
        AlarmManager a=c.getSystemService(AlarmManager.class);
        PendingIntent pi=task(c,id,key,time);
        if(exact(c)){
            try { a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,time,pi); return; }
            catch(SecurityException ignored) { /* Access changed since the check. */ }
        }
        a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,time,pi);
    }
    static void schedule(Context c,Store.Plan p){
        set(c,p.id,"ring",p.due);
        set(c,p.id,"later",p.snooze);
    }
    @Override public void onReceive(Context c,Intent i){
        try(Store db=new Store(c)){
            Store.Plan p=db.find(i.getIntExtra("id",-1));
            if(p==null) return;
            String key=i.getAction();
            long now=System.currentTimeMillis();
            NotificationManager nm=c.getSystemService(NotificationManager.class);
            if("Taken".equals(key)||"Skipped".equals(key)||"Snooze".equals(key)){
                if(!db.respond(c,p,i.getLongExtra("stamp",-1),key))
                    Toast.makeText(c,"Action unavailable. Check your schedule.",Toast.LENGTH_SHORT).show();
                return;
            }
            boolean later="later".equals(key);
            long when=later?p.snooze:p.due;
            if(when<=0 || when!=i.getLongExtra("stamp",-1) || now<when) return;
            if(later){p.snooze=0;if(p.pending==0)p.pending=when;}
            else {
                if(p.pending>0)db.log(p,"No response recorded");
                p.pending=when;
                p.due=p.mask!=0?Timing.next(p.clock,now,p.mask):0;
                p.snooze=0;
                nm.cancel(p.id);
            }
            db.getWritableDatabase().execSQL("UPDATE plan SET due=?,snooze=?,pending=? WHERE id=?",new Object[]{p.due,p.snooze,p.pending,p.id});
            schedule(c,p);
            if(Build.VERSION.SDK_INT>=26)
                nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Reminders",NotificationManager.IMPORTANCE_HIGH));
            boolean blocked=!nm.areNotificationsEnabled() || (Build.VERSION.SDK_INT>=26 &&
                nm.getNotificationChannel(CHANNEL).getImportance()==NotificationManager.IMPORTANCE_NONE);
            if(blocked){ db.log(p,"Notifications blocked"); return; }
            NotificationCompat.Builder b=new NotificationCompat.Builder(c,CHANNEL)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(p.name)
                .setContentText(p.note).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPriority(NotificationCompat.PRIORITY_HIGH);
            int minutes=c.getSharedPreferences("prefs",0).getInt("minutes",10);
            for(String action:new String[]{"Taken","Skipped","Snooze"})
                b.addAction(0,action.equals("Snooze")?"Snooze "+minutes+"m":action,task(c,p.id,action,p.pending));
            try { nm.notify(p.id,b.build()); }
            catch(SecurityException denied){ db.log(p,"Notifications blocked"); return; }
            db.log(p,"Reminder posted");
            if(c.getSharedPreferences("prefs",0).getBoolean("voice",false))
                speakMedication(c,p.name,p.note);
        }
    }
    private void speakMedication(Context context, String medName, String dosage) {
        final PendingResult pendingResult = goAsync();

        String name = (medName != null && !medName.isEmpty()) ? medName : "your medication";
        String dose = (dosage != null && !dosage.isEmpty()) ? dosage : "prescribed dose";
        String lang=context.getSharedPreferences("prefs",0).getString("lang","en-IN");
        String intro=lang.startsWith("hi")?"दवा का रिमाइंडर। ":lang.startsWith("ta")?"மருந்து நினைவூட்டல். ":"Medication reminder. ";
        final String speechText=intro+name+". "+dose;

        tts = new TextToSpeech(context.getApplicationContext(), status -> {
            if (status == TextToSpeech.SUCCESS) {
                Locale requested=Locale.forLanguageTag(lang);
                android.speech.tts.Voice local=null;
                java.util.Set<android.speech.tts.Voice> voices=tts.getVoices();
                if(voices!=null)for(android.speech.tts.Voice v:voices){
                    if(!v.isNetworkConnectionRequired() && requested.getLanguage().equals(v.getLocale().getLanguage())){
                        local=v;if(requested.equals(v.getLocale()))break;
                    }
                }
                if(local==null || tts.setVoice(local)!=TextToSpeech.SUCCESS){
                    cleanupTts(pendingResult);return;
                }

                AudioAttributes audioAttributes = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build();
                tts.setAudioAttributes(audioAttributes);

                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override
                    public void onStart(String utteranceId) {}

                    @Override
                    public void onDone(String utteranceId) {
                        cleanupTts(pendingResult);
                    }

                    @Override
                    public void onError(String utteranceId) {
                        cleanupTts(pendingResult);
                    }
                });

                if(tts.speak(speechText, TextToSpeech.QUEUE_FLUSH, null, "MED_ALERT_UTTERANCE")==TextToSpeech.ERROR)cleanupTts(pendingResult);
            } else {
                pendingResult.finish();
            }
        });
    }

    private void cleanupTts(PendingResult pendingResult) {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        pendingResult.finish();
    }
}
