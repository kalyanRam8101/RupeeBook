package com.kalyan.rupeebook;
import android.content.*;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;

public final class Incoming extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent) {
        if(!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction()))return;
        if(!context.getSharedPreferences("options",0).getBoolean("enabled",false))return;
        SmsMessage[] parts;
        try {parts=Telephony.Sms.Intents.getMessagesFromIntent(intent);}
        catch(RuntimeException e){return;}
        if(parts==null||parts.length==0||parts[0]==null)return;
        String sender=parts[0].getOriginatingAddress();
        if(sender==null||Parser.bank(sender).isEmpty())return;
        StringBuilder body=new StringBuilder();
        for(SmsMessage part:parts) if(part!=null&&part.getMessageBody()!=null)body.append(part.getMessageBody());
        long when=parts[0].getTimestampMillis();
        PendingResult pending=goAsync();
        new Thread(()->{
            try {
                synchronized(Store.LOCK) {
                    try(Store store=new Store(context)) {
                        if(Store.add(store.getWritableDatabase(),sender,body.toString(),when>0?when:System.currentTimeMillis()))
                            context.getSharedPreferences("options",0).edit().putLong("live",System.currentTimeMillis()).apply();
                    }
                }
            } catch(RuntimeException e){Log.w("RupeeBook","Incoming alert could not be saved.");}
            finally {pending.finish();}
        },"bank-sms").start();
    }
}

