package com.kalyan.rupeebook;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.provider.Telephony;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

final class Store extends SQLiteOpenHelper {
    static final int SMS=1, NOTIFICATION=2, BOTH=3;
    static final long MATCH_WINDOW_MS=5*60*1000L;
    Store(Context c) { super(c,"ledger.db",null,3); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE alert (fingerprint TEXT NOT NULL, stamp INTEGER NOT NULL, paired_fingerprint TEXT NOT NULL, paired_stamp INTEGER NOT NULL, source_mask INTEGER NOT NULL, content_key TEXT NOT NULL, match_key TEXT NOT NULL, bank TEXT NOT NULL, instrument TEXT NOT NULL, last4 TEXT NOT NULL, kind TEXT NOT NULL, paise INTEGER NOT NULL, due TEXT NOT NULL, UNIQUE(fingerprint,stamp))");
        db.execSQL("CREATE INDEX alert_stamp ON alert(stamp)");
        db.execSQL("CREATE INDEX alert_match ON alert(match_key,stamp,source_mask)");
        db.execSQL("CREATE INDEX alert_content ON alert(content_key,stamp,source_mask)");
    }
    @Override public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion) {
        if(oldVersion<2) {
            db.execSQL("ALTER TABLE alert ADD COLUMN source_mask INTEGER NOT NULL DEFAULT 1");
            db.execSQL("ALTER TABLE alert ADD COLUMN content_key TEXT NOT NULL DEFAULT ''");
            db.execSQL("ALTER TABLE alert ADD COLUMN match_key TEXT NOT NULL DEFAULT ''");
            db.execSQL("UPDATE alert SET match_key=bank||char(31)||instrument||char(31)||last4||char(31)||kind||char(31)||paise||char(31)||due");
            db.execSQL("CREATE INDEX alert_match ON alert(match_key,stamp,source_mask)");
            db.execSQL("CREATE INDEX alert_content ON alert(content_key,stamp,source_mask)");
        }
        if(oldVersion<3) {
            db.execSQL("ALTER TABLE alert ADD COLUMN paired_fingerprint TEXT NOT NULL DEFAULT ''");
            db.execSQL("ALTER TABLE alert ADD COLUMN paired_stamp INTEGER NOT NULL DEFAULT 0");
        }
    }
    static final Object LOCK=new Object();
    static String fingerprint(String sender,String body) {
        return digest(sender.trim()+"\n"+body.trim().replaceAll("\\s+"," "));
    }
    private static String contentKey(String bank,String body) {
        String normalized=body.replace('\u00a0',' ').replaceAll("\\s+"," ").trim();
        return digest(bank+"\n"+normalized);
    }
    private static String digest(String value) {
        try {
            byte[] out=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex=new StringBuilder(64);
            for(byte b:out){hex.append(Character.forDigit((b&255)>>4,16));hex.append(Character.forDigit(b&15,16));}
            return hex.toString();
        } catch(java.security.NoSuchAlgorithmException e) {throw new IllegalStateException(e);}
    }
    private static String matchKey(Parser.Entry e) {
        return e.bank+'\u001f'+e.instrument+'\u001f'+e.last4+'\u001f'+e.kind+'\u001f'+e.paise+'\u001f'+e.due;
    }
    static boolean add(SQLiteDatabase db,String sender,String body,long when) {
        if(sender==null||body==null||when<=0)return false;
        return addFromBank(db,Parser.bank(sender),sender,body,when,SMS);
    }
    static boolean addNotification(SQLiteDatabase db,String bank,String packageName,String body,long when) {
        if(packageName==null||body==null||when<=0)return false;
        return addFromBank(db,bank,packageName,body,when,NOTIFICATION);
    }
    private static boolean addFromBank(SQLiteDatabase db,String bank,String sourceKey,String body,long when,int sourceMask) {
        Parser.Entry e=Parser.parseBank(bank,body);
        if(e==null)return false;
        String fingerprint=fingerprint(sourceKey,body);
        String content=contentKey(bank,body);
        String details=e.last4.isEmpty()?"":matchKey(e);
        ContentValues refresh=new ContentValues();
        refresh.put("content_key",content);refresh.put("match_key",matchKey(e));
        // Reimports can enrich pre-upgrade rows without changing their source or counting them again.
        String[] eventKeys={fingerprint,String.valueOf(when),fingerprint,String.valueOf(when)};
        if(db.update("alert",refresh,"(fingerprint=? AND stamp=?) OR (paired_fingerprint=? AND paired_stamp=?)",eventKeys)>0)return false;
        if(pairOtherSource(db,sourceMask,content,details,fingerprint,when))return false;
        ContentValues v=new ContentValues();
        v.put("fingerprint",fingerprint);v.put("stamp",when);v.put("paired_fingerprint","");v.put("paired_stamp",0);v.put("source_mask",sourceMask);
        v.put("content_key",content);v.put("match_key",matchKey(e));
        v.put("bank",e.bank);v.put("instrument",e.instrument);v.put("last4",e.last4);
        v.put("kind",e.kind);v.put("paise",e.paise);v.put("due",e.due);
        return db.insertWithOnConflict("alert",null,v,SQLiteDatabase.CONFLICT_IGNORE)!=-1;
    }
    private static boolean pairOtherSource(SQLiteDatabase db,int sourceMask,String content,String details,String fingerprint,long when) {
        long from=Math.max(0,when-MATCH_WINDOW_MS),to=when+MATCH_WINDOW_MS;
        try(Cursor rows=db.rawQuery("SELECT rowid FROM alert WHERE source_mask=? AND stamp BETWEEN ? AND ? AND ((content_key<>'' AND content_key=?) OR (match_key<>'' AND match_key=?)) LIMIT 2",
            new String[]{String.valueOf(BOTH-sourceMask),String.valueOf(from),String.valueOf(to),content,details})) {
            if(!rows.moveToFirst())return false;
            long rowid=rows.getLong(0);
            if(rows.moveToNext())return false; // More than one candidate is ambiguous; keep this alert separate.
            ContentValues paired=new ContentValues();paired.put("source_mask",BOTH);
            paired.put("paired_fingerprint",fingerprint);paired.put("paired_stamp",when);
            db.update("alert",paired,"rowid=?",new String[]{String.valueOf(rowid)});
            return true;
        }
    }
    static int[] scan(Context c) {
        int read=0, added=0;
        synchronized(LOCK) {
            try(Store store=new Store(c); Cursor rows=c.getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI,
                new String[]{"address","body","date","date_sent"},null,null,null)) {
                if(rows==null)throw new IllegalStateException("SMS inbox unavailable");
                SQLiteDatabase db=store.getWritableDatabase();
                db.beginTransaction();
                try {
                    while(rows.moveToNext()) {
                        ++read;
                        long sent=rows.getLong(3);
                        if(add(db,rows.getString(0),rows.getString(1),sent>0?sent:rows.getLong(2)))++added;
                    }
                    db.setTransactionSuccessful();
                } finally {db.endTransaction();}
            }
        }
        return new int[]{read,added};
    }
}
