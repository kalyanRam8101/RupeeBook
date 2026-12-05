package com.kalyan.rupeebook;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.provider.Telephony;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

final class Store extends SQLiteOpenHelper {
    Store(Context c) { super(c,"ledger.db",null,1); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE alert (fingerprint TEXT NOT NULL, stamp INTEGER NOT NULL, bank TEXT NOT NULL, instrument TEXT NOT NULL, last4 TEXT NOT NULL, kind TEXT NOT NULL, paise INTEGER NOT NULL, due TEXT NOT NULL, UNIQUE(fingerprint,stamp))");
        db.execSQL("CREATE INDEX alert_stamp ON alert(stamp)");
    }
    @Override public void onUpgrade(SQLiteDatabase db,int a,int b) {}
    static String fingerprint(String sender,String body) {
        try {
            byte[] out=MessageDigest.getInstance("SHA-256").digest((sender.trim()+"\n"+body.trim().replaceAll("\\s+"," ")).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex=new StringBuilder(64);
            for(byte b:out){hex.append(Character.forDigit((b&255)>>4,16));hex.append(Character.forDigit(b&15,16));}
            return hex.toString();
        } catch(java.security.NoSuchAlgorithmException e) {throw new IllegalStateException(e);}
    }
    static boolean add(SQLiteDatabase db,String sender,String body,long when) {
        if(sender==null||body==null||when<=0)return false;
        Parser.Entry e=Parser.parse(sender,body);
        if(e==null)return false;
        ContentValues v=new ContentValues();
        v.put("fingerprint",fingerprint(sender,body)); v.put("stamp",when);
        v.put("bank",e.bank);v.put("instrument",e.instrument);v.put("last4",e.last4);
        v.put("kind",e.kind);v.put("paise",e.paise);v.put("due",e.due);
        return db.insertWithOnConflict("alert",null,v,SQLiteDatabase.CONFLICT_IGNORE)!=-1;
    }
    static final Object LOCK=new Object();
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

