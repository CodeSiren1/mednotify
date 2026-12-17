package com.example.mednotify;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.util.*;

final class Store extends SQLiteOpenHelper {
    Store(Context c) { super(c,"preview.db",null,2); }
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE plan(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT,note TEXT,clock TEXT,daily INTEGER,due INTEGER,snooze INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE history(id INTEGER PRIMARY KEY,stamp INTEGER,name TEXT,event TEXT)");
        onUpgrade(db,1,2);
    }
    public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion) {
        if(oldVersion<2){
            db.execSQL("ALTER TABLE plan ADD COLUMN pending INTEGER DEFAULT 0");
            db.execSQL("UPDATE plan SET daily=127 WHERE daily=1");
            db.execSQL("ALTER TABLE history ADD COLUMN note TEXT");
            db.execSQL("ALTER TABLE history ADD COLUMN scheduled INTEGER");
            db.execSQL("UPDATE history SET event='Taken' WHERE event='Marked taken'");
            db.execSQL("UPDATE history SET event='Skipped' WHERE event='Marked skipped'");
            db.execSQL("CREATE INDEX byTime ON history(stamp DESC)");
        }
    }
    static class Plan {
        int id; String name,note,clock; int mask; long due,snooze,pending;
        Plan(Cursor c) {
            id=c.getInt(0); name=c.getString(1); note=c.getString(2);
            clock=c.getString(3); mask=c.getInt(4); pending=c.getLong(7); due=c.getLong(5); snooze=c.getLong(6);
        }
    }
    List<Plan> plans() {
        List<Plan> list=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT * FROM plan ORDER BY CASE WHEN due=0 THEN 9223372036854775807 ELSE due END",null)){
            while(c.moveToNext()) list.add(new Plan(c));
        }
        return list;
    }
    Plan find(int id) {
        for(Plan p:plans()) if(p.id==id) return p;
        return null;
    }
    void log(Plan p,String event) {
        getWritableDatabase().execSQL("INSERT INTO history(stamp,name,event,note,scheduled) VALUES(?,?,?,?,?)",
            new Object[]{System.currentTimeMillis(),p.name,event,p.note,p.pending});
    }
    boolean respond(Context c,Plan p,long stamp,String action){
        if(stamp<=0 || stamp!=p.pending || p.snooze!=0)return false;
        int minutes=c.getSharedPreferences("prefs",0).getInt("minutes",10);
        long later=action.equals("Snooze")?System.currentTimeMillis()+minutes*60000L:0;
        if(later!=0 && p.due>0 && later>=p.due)return false;
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v=new ContentValues();
            v.put("pending",later==0?0L:stamp); v.put("snooze",later);
            if(db.update("plan",v,"id=? AND pending=? AND snooze=0",new String[]{""+p.id,""+stamp})!=1)return false;
            log(p,later==0?action:"Snoozed "+minutes+" min");
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        c.getSystemService(android.app.NotificationManager.class).cancel(p.id);
        if(later>0)AlarmReceiver.set(c,p.id,"later",later);
        return true;
    }
    void save(Context c,Plan old,String name,String note,String clock,int mask) {
        ContentValues v=new ContentValues();
        v.put("name",name); v.put("note",note); v.put("clock",clock); v.put("daily",mask); v.put("pending",0);
        v.put("due",Timing.next(clock,System.currentTimeMillis(),mask)); v.put("snooze",0);
        int id;
        if(old==null) id=(int)getWritableDatabase().insertOrThrow("plan",null,v);
        else {
            id=old.id;
            getWritableDatabase().update("plan",v,"id=?",new String[]{""+id});
            AlarmReceiver.clear(c,id);
        }
        AlarmReceiver.schedule(c,find(id));
    }
}
