from pathlib import Path
import sqlite3, re, subprocess, tempfile, xml.etree.ElementTree as ET
src=Path(__file__).resolve().parents[1]/'app/src/main'
for f in src.rglob('*.xml'):ET.parse(f)
root=next(src.rglob('Store.java')).parent
store=(root/'Store.java').read_text()
ui=(root/'MainActivity.java').read_text()
db=sqlite3.connect(':memory:')
for sql in re.findall(r'db.execSQL\("([^"]+)"\);',store):
    db.execute(sql)
    if sql.startswith('CREATE TABLE history'):
        db.execute("INSERT INTO plan(daily) VALUES(1)")
        db.execute("INSERT INTO history(stamp,name,event) VALUES(1,'Example','Marked taken')")
assert db.execute('SELECT daily FROM plan').fetchone()==(127,)
assert db.execute('SELECT event FROM history').fetchone()==('Taken',)
for index,kind in enumerate(['Taken (manual)','Snoozed 10 min','Skipped','Reminder posted']):
    db.execute("INSERT INTO history(stamp,name,event) VALUES(?,?,?)",(2+index,'Example',kind))
where=re.search('String where="([^"]+)"',ui)[1]
q=ui.split('rawQuery("SELECT count')[1].split('"')[0]
def query(start,name):
    return db.execute('SELECT count'+q+where,(start,name)).fetchone()
assert query(0,'EXAM')==(5,1,1,1,1)
assert query(3,'')==(3,0,1,1,0)
assert query(0,'absent')[0]==0
assert len(db.execute("SELECT name,event,stamp,note,scheduled"+where+" AND event IN ('Taken','Taken (manual)')",(0,'example')).fetchall())==2
db.execute('UPDATE plan SET pending=3')
for n in [1,0]:
    assert db.execute('UPDATE plan SET pending=0 WHERE id=? AND pending=? AND snooze=0',(1,3)).rowcount==n
print('XML, migration, filters, response counts and duplicate guard passed')
with tempfile.TemporaryDirectory() as tmp:
    f=Path(tmp)/'Timing.java'
    f.write_text((root/'Timing.java').read_text().split('package com.example.mednotify;')[1].rstrip()[:-1]+'''
    public static void main(String[] args){
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Kolkata"));
        Calendar c=Calendar.getInstance();
        c.clear();c.set(2026,11,31,8,30);
        for(int i=0;i<7;i++,c.add(Calendar.DATE,1)){
            long n=c.getTimeInMillis();
            for(int m=0;m<=127;m++){
                int ahead=1;
                while(m!=0 && (m&(1<<((3+i+ahead)%7)))==0)ahead++;
                if(next("08:30",n,m)!=n+ahead*86400000L)throw new AssertionError();
            }
            if(next("08:31",n,0)!=n+60000)throw new AssertionError();
        }
        System.out.println("903 timing cases passed");
    }
}''')
    subprocess.run(['java',str(f)],check=True)
