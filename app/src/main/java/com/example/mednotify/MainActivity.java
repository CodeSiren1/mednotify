package com.example.mednotify;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class MainActivity extends Activity {
    static final int INK=0xff142f38,TEAL=0xff00685c,MUTED=0xff486169,MINT=0xffd9f5eb;
    Store db;
    LinearLayout page;
    boolean history;
    int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    LinearLayout stack(){
        LinearLayout v=new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        return v;
    }
    GradientDrawable shape(int color){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(18)); return d;
    }
    TextView label(LinearLayout parent,String s,int size,int color,boolean bold){
        TextView t=new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(4),0,dp(4)); parent.addView(t); return t;
    }
    Button button(LinearLayout parent,String s,boolean dark,View.OnClickListener click){
        Button b=new Button(this);
        b.setText(s); b.setAllCaps(false); b.setTextColor(dark?Color.WHITE:TEAL);
        b.setBackgroundTintList(null); b.setBackground(shape(dark?TEAL:MINT));
        b.setPadding(dp(10),dp(10),dp(10),dp(10)); b.setOnClickListener(click);
        boolean row=parent.getOrientation()==LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(row?0:-1,-2,row?1:0);
        lp.setMargins(dp(2),dp(8),dp(2),dp(4)); parent.addView(b,lp); return b;
    }
    LinearLayout row(LinearLayout parent){
        LinearLayout r=stack();r.setOrientation(LinearLayout.HORIZONTAL);parent.addView(r);return r;
    }
    LinearLayout card(int color){
        LinearLayout box=stack(); box.setBackground(shape(color));
        box.setPadding(dp(16),dp(14),dp(16),dp(14));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(12);page.addView(box,lp);return box;
    }
    String date(long stamp){
        return new SimpleDateFormat("d MMM yyyy  ·  HH:mm",Locale.getDefault()).format(new Date(stamp));
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        db=new Store(this);
        if(state!=null)history=state.getBoolean("history");
        getWindow().setStatusBarColor(INK);
    }
    protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b); b.putBoolean("history",history);}
    protected void onDestroy(){db.close();super.onDestroy();}
    protected void onResume(){super.onResume();render();}
    public void onRequestPermissionsResult(int r,String[] p,int[] grants){
        super.onRequestPermissionsResult(r,p,grants); render();
    }
    void render(){
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xfff1f6f5);
        page=stack();page.setPadding(dp(18),dp(22),dp(18),dp(36));
        scroll.addView(page);setContentView(scroll);
        label(page,"MEDNOTIFY",13,TEAL,true);
        label(page,history?"Activity history":"My reminders",30,INK,true);
        LinearLayout tabs=row(page);
        button(tabs,"Schedule",!history,v->{history=false;render();});
        button(tabs,"History",history,v->{history=true;render();});
        if(history){records();return;}
        NotificationManager nm=getSystemService(NotificationManager.class);
        if(!nm.areNotificationsEnabled() || (Build.VERSION.SDK_INT>=26 && nm.getNotificationChannel(AlarmReceiver.CHANNEL)!=null &&
            nm.getNotificationChannel(AlarmReceiver.CHANNEL).getImportance()==NotificationManager.IMPORTANCE_NONE)){
            label(page,"Notifications are off. Reminders may be silent.",15,0xff953417,true);
            if(Build.VERSION.SDK_INT>=33)
                button(page,"Allow notifications",false,v->requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1));
            button(page,"Open app settings",false,v->startActivity(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS",android.net.Uri.parse("package:"+getPackageName()))));
        }
        if(!AlarmReceiver.exact(this)) label(page,"Approximate timing only. For precise timing, enable Alarms & reminders in Android settings.",14,MUTED,false);
        java.util.List<Store.Plan> plans=db.plans();
        long first=Long.MAX_VALUE;
        for(Store.Plan p:plans){
            if(p.due>0)first=Math.min(first,p.due);
            if(p.snooze>0)first=Math.min(first,p.snooze);
            AlarmReceiver.schedule(this,p);
        }
        LinearLayout hero=card(INK);
        label(hero,"UP NEXT",12,MINT,true);
        label(hero,first==Long.MAX_VALUE?"Nothing scheduled":date(first),22,Color.WHITE,true);
        button(hero,"+  Add reminder",true,v->edit(null));
        SharedPreferences prefs=getSharedPreferences("prefs",0);
        preferences(prefs);
        label(page,"Saved reminders",19,INK,true);
        for(Store.Plan p:plans){
            LinearLayout box=card(Color.WHITE);
            label(box,p.clock+"   ·   "+Timing.repeat(p.mask),17,TEAL,true);
            label(box,p.name,22,INK,true);
            label(box,p.note,16,MUTED,false);
            if(p.snooze>0)label(box,"Snoozed until "+date(p.snooze),14,TEAL,true);
            else if(p.pending>0){
                label(box,"Awaiting response  ·  "+date(p.pending),14,TEAL,true);
                LinearLayout reply=row(box);
                for(String action:new String[]{"Taken","Skipped"})button(reply,action,action.equals("Taken"),v->{
                    if(!db.respond(this,p,p.pending,action))Toast.makeText(this,"Schedule changed",Toast.LENGTH_SHORT).show();
                    render();
                });
            }
            else if(p.due==0)label(box,"No further alarms",14,MUTED,false);
            LinearLayout actions=row(box);
            button(actions,"Edit",false,v->edit(p));
            button(actions,"Delete",false,v->new AlertDialog.Builder(this).setMessage("Delete this reminder and cancel its alarms?")
                .setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{
                    AlarmReceiver.clear(this,p.id);
                    db.getWritableDatabase().delete("plan","id=?",new String[]{""+p.id});render();}).show());
        }
    }
    EditText field(LinearLayout box,String title,String value){
        label(box,title,14,TEAL,true);
        EditText e=new EditText(this);e.setSingleLine();e.setText(value);
        e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(100)});
        box.addView(e);return e;
    }
    String query="",filter="All";
    int days=0,limit=25;
    void manualRecord(){
        LinearLayout form=stack();form.setPadding(dp(20),dp(12),dp(20),dp(12));
        EditText name=field(form,"Medicine name","");
        EditText note=field(form,"Notes (optional)","");
        Calendar time=Calendar.getInstance();
        time.set(Calendar.SECOND,0);time.set(Calendar.MILLISECOND,0);
        Button pick=button(form,date(time.getTimeInMillis()),false,null);
        pick.setOnClickListener(v->{
            DatePickerDialog day=new DatePickerDialog(this,(picker,y,m,d)->
                new TimePickerDialog(this,(t,h,min)->{
                    time.set(y,m,d,h,min);pick.setText(date(time.getTimeInMillis()));
                },time.get(Calendar.HOUR_OF_DAY),time.get(Calendar.MINUTE),true).show(),
                time.get(Calendar.YEAR),time.get(Calendar.MONTH),time.get(Calendar.DATE));
            day.getDatePicker().setMaxDate(System.currentTimeMillis());day.show();
        });
        label(form,"For a past entry only. Active reminders stay unchanged.",14,MUTED,false);
        ScrollView sc=new ScrollView(this);sc.addView(form);
        AlertDialog dlg=new AlertDialog.Builder(this).setTitle("Log a past dose")
            .setView(sc).setPositiveButton("Save",null).setNegativeButton("Cancel",null).show();
        dlg.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v->{
            String medicine=name.getText().toString().trim();
            if(medicine.isEmpty()){name.setError("Enter a name");return;}
            long stamp=time.getTimeInMillis();
            if(stamp>System.currentTimeMillis()){
                Toast.makeText(this,"Choose a past time",Toast.LENGTH_SHORT).show();return;
            }
            ContentValues values=new ContentValues();
            values.put("stamp",stamp);values.put("name",medicine);values.put("event","Taken (manual)");
            values.put("note",note.getText().toString().trim());
            db.getWritableDatabase().insertOrThrow("history",null,values);
            query=medicine;filter="Taken";days=0;limit=25;dlg.dismiss();render();
        });
    }
    void records(){
        button(page,"+  Log a past dose",true,v->manualRecord());
        label(page,"Actions are self-reported. An alert alone never counts as taken.",14,MUTED,false);
        EditText search=field(page,"Medicine name",query);
        search.setHint("Search all medicines");
        LinearLayout tools=row(page);
        button(tools,"Search",true,v->{query=search.getText().toString().trim();limit=25;render();});
        button(tools,"Reset",false,v->{query="";filter="All";days=0;limit=25;render();});
        LinearLayout range=row(page);
        for(int n:new int[]{0,7,30})button(range,n==0?"All time":n+" days",days==n,v->{
            query=search.getText().toString().trim();days=n;limit=25;render();});
        Calendar since=Calendar.getInstance();
        since.add(Calendar.DATE,1-days);since.set(Calendar.HOUR_OF_DAY,0);since.set(Calendar.MINUTE,0);
        since.set(Calendar.SECOND,0);since.set(Calendar.MILLISECOND,0);
        String where=" FROM history WHERE stamp>=? AND instr(lower(name),lower(?))>0";
        String[] args={days==0?"0":""+since.getTimeInMillis(),query};
        try(Cursor c=db.getReadableDatabase().rawQuery("SELECT count(*),sum(event='Taken'),sum(event='Skipped'),sum(event LIKE 'Snoozed%'),sum(event='Taken (manual)')"+where,args)){
            c.moveToFirst();
            int taken=c.getInt(1),skipped=c.getInt(2),answers=taken+skipped;
            LinearLayout stats=card(INK);
            label(stats,"REMINDER RESPONSES",12,MINT,true);
            label(stats,taken+" taken   ·   "+skipped+" skipped",21,Color.WHITE,true);
            label(stats,c.getInt(3)+" snoozes   ·   "+c.getInt(4)+" manual entries",15,MINT,false);
            label(stats,answers==0?"No taken or skipped actions yet":
                Math.round(100.0*taken/answers)+"% marked taken among "+answers+" answered reminders",14,Color.WHITE,false);
        }
        LinearLayout actions=row(page);
        for(String kind:new String[]{"All","Taken","Skipped"})button(actions,kind,filter.equals(kind),v->{
            filter=kind;query=search.getText().toString().trim();limit=25;render();});
        String sql="SELECT name,event,stamp,note,scheduled"+where;
        if(filter.equals("Taken"))sql+=" AND event IN ('Taken','Taken (manual)')";
        if(filter.equals("Skipped"))sql+=" AND event='Skipped'";
        sql+=" ORDER BY stamp DESC,id DESC LIMIT "+(limit+1);
        try(Cursor c=db.getReadableDatabase().rawQuery(sql,args)){
            if(c.getCount()==0)label(card(Color.WHITE),"No matching records",18,INK,true);
            int count=0;
            while(count++<limit && c.moveToNext()){
                LinearLayout box=card(Color.WHITE);
                label(box,c.getString(1),15,"Skipped".equals(c.getString(1))?0xff99451d:TEAL,true);
                label(box,c.getString(0),20,INK,true);
                if(!c.isNull(3))label(box,c.getString(3),16,MUTED,false);
                label(box,"Recorded  "+date(c.getLong(2)),14,INK,false);
                if(c.getLong(4)>0)label(box,"Scheduled  "+date(c.getLong(4)),14,MUTED,false);
            }
            if(c.getCount()>limit)button(page,"Show older records",false,v->{limit+=25;render();});
        }
        button(page,"Clear all history",false,v->new AlertDialog.Builder(this)
            .setMessage("Permanently delete history for every medicine, including hidden records? Schedules will stay.")
            .setNegativeButton("Cancel",null).setPositiveButton("Delete all",(d,w)->{
                db.getWritableDatabase().delete("history",null,null);render();}).show());
    }

    void preferences(SharedPreferences prefs){
        LinearLayout settings=card(Color.WHITE);
        int minutes=prefs.getInt("minutes",10);
        button(settings,"Snooze interval   ·   "+minutes+" min",false,v->{
            int[] choices={5,10,15,20,30,60};
            new AlertDialog.Builder(this).setTitle("Snooze duration")
                .setItems(new String[]{"5 minutes","10 minutes","15 minutes","20 minutes","30 minutes","60 minutes"},
                    (d,i)->{prefs.edit().putInt("minutes",choices[i]).apply();render();}).show();
        });
        CheckBox voice=new CheckBox(this);
        voice.setText("Speak names and notes aloud");voice.setTextColor(INK);
        voice.setChecked(prefs.getBoolean("voice",false));
        voice.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean("voice",on).apply());
        settings.addView(voice);
        String[] tags={"en-IN","hi-IN","ta-IN"};
        String[] names={"English","हिन्दी  ·  Hindi","தமிழ்  ·  Tamil"};
        int selected=Arrays.asList(tags).indexOf(prefs.getString("lang","en-IN"));
        button(settings,"Voice   ·   "+names[Math.max(0,selected)],false,v->
            new AlertDialog.Builder(this).setTitle("Spoken reminder language").setItems(names,(d,i)->{
                prefs.edit().putString("lang",tags[i]).apply();render();}).show());
        label(settings,"Requires an installed offline voice. Your text is read as entered.",13,MUTED,false);
    }
    void edit(Store.Plan old){
        LinearLayout form=stack();form.setPadding(dp(22),dp(12),dp(22),dp(12));
        EditText name=field(form,"Medication",old==null?"":old.name);
        EditText note=field(form,"Instructions",old==null?"":old.note);
        Calendar now=Calendar.getInstance(); now.add(Calendar.MINUTE,5);
        String[] time={old==null?String.format(Locale.ROOT,"%02d:%02d",now.get(Calendar.HOUR_OF_DAY),now.get(Calendar.MINUTE)):old.clock};
        Button pick=button(form,"Time   "+time[0],false,null);
        pick.setOnClickListener(v->new TimePickerDialog(this,(t,h,m)->{
            time[0]=String.format(Locale.ROOT,"%02d:%02d",h,m);
            pick.setText("Time   "+time[0]);
        },Integer.parseInt(time[0].substring(0,2)),Integer.parseInt(time[0].substring(3)),true).show());
        int[] mask={old==null?0:old.mask};
        Button repeat=button(form,"Repeat   ·   "+Timing.repeat(mask[0]),false,null);
        repeat.setOnClickListener(v->{
            boolean[] checked=new boolean[7];
            for(int j=0;j<7;j++)checked[j]=(mask[0]&(1<<j))!=0;
            new AlertDialog.Builder(this).setTitle("Repeat on selected days")
                .setMultiChoiceItems(Timing.DAYS,checked,(d,j,on)->checked[j]=on)
                .setNegativeButton("Once",(d,w)->{mask[0]=0;repeat.setText("Repeat   ·   Once");})
                .setNeutralButton("Daily",(d,w)->{mask[0]=127;repeat.setText("Repeat   ·   Every day");})
                .setPositiveButton("Apply",(d,w)->{
                    mask[0]=0;
                    for(int j=0;j<7;j++)if(checked[j])mask[0]|=1<<j;
                    repeat.setText("Repeat   ·   "+Timing.repeat(mask[0]));
                }).show();
        });
        label(form,"Starts at the next matching time. Saving closes the current reminder.",14,MUTED,false);
        ScrollView sc=new ScrollView(this);sc.addView(form);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(old==null?"New reminder":"Edit reminder")
            .setView(sc).setNegativeButton("Cancel",null).setPositiveButton("Save",null).show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v->{
            String a=name.getText().toString().trim(),b=note.getText().toString().trim();
            if(a.isEmpty()){name.setError("Enter a name");return;}
            if(b.isEmpty()){note.setError("Enter instructions");return;}
            db.save(this,old,a,b,time[0],mask[0]);dialog.dismiss();render();
        });
    }
}
