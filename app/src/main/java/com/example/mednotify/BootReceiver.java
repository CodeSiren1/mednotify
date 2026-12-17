package com.example.mednotify;
import android.content.*;

public class BootReceiver extends BroadcastReceiver {
    public void onReceive(Context c,Intent i){
        if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) return;
        try(Store db=new Store(c)){
            for(Store.Plan p:db.plans()) AlarmReceiver.schedule(c,p);
        }
    }
}
