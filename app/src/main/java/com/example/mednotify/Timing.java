package com.example.mednotify;
import java.util.Calendar;

final class Timing {
    // Bit zero is Monday. A zero mask means the next occurrence only.
    static long next(String clock,long now,int mask) {
        Calendar day=Calendar.getInstance();
        day.setTimeInMillis(now);
        for(int i=0;i<=7;i++,day.add(Calendar.DATE,1)){
            int bit=1<<((day.get(Calendar.DAY_OF_WEEK)+5)%7);
            if(mask!=0 && (mask&bit)==0) continue;
            Calendar at=(Calendar)day.clone();
            at.set(Calendar.HOUR_OF_DAY,Integer.parseInt(clock.substring(0,2)));
            at.set(Calendar.MINUTE,Integer.parseInt(clock.substring(3)));
            at.set(Calendar.SECOND,0);
            at.set(Calendar.MILLISECOND,0);
            if(at.getTimeInMillis()>now) return at.getTimeInMillis();
        }
        throw new IllegalArgumentException("Invalid repeat days");
    }
    static final String[] DAYS={"Mon","Tue","Wed","Thu","Fri","Sat","Sun"};
    static String repeat(int mask){
        if(mask==0)return "Once";
        if(mask==127)return "Every day";
        StringBuilder s=new StringBuilder();
        for(int i=0;i<7;i++)if((mask&(1<<i))!=0)s.append(DAYS[i]).append(" ");
        return s.toString().trim();
    }
}
