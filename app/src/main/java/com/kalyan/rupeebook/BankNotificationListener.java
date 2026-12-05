package com.kalyan.rupeebook;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

public final class BankNotificationListener extends NotificationListenerService {
    private static final int MAX_TEXT=4096;

    @Override public void onNotificationPosted(StatusBarNotification posted) {
        if(posted==null)return;
        String bank=BankNotificationAccess.bankForPackage(posted.getPackageName());
        if(bank.isEmpty())return; // Filter before reading notification text.
        Notification notification=posted.getNotification();
        if(notification==null||(notification.flags&Notification.FLAG_GROUP_SUMMARY)!=0)return;
        Bundle extras=notification.extras;
        if(extras==null)return;
        StringBuilder body=new StringBuilder();
        append(body,extras.getCharSequence(Notification.EXTRA_TITLE));
        CharSequence big=extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        append(body,big==null?extras.getCharSequence(Notification.EXTRA_TEXT):big);
        CharSequence[] lines=extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
        if(lines!=null)for(CharSequence line:lines)append(body,line);
        if(body.length()==0)return;
        String packageName=posted.getPackageName();
        String text=body.toString();
        long when=posted.getPostTime();
        if(when<=0)when=System.currentTimeMillis();
        long eventTime=when;
        new Thread(()->{
            try {
                synchronized(Store.LOCK) {
                    try(Store store=new Store(getApplicationContext())) {
                        if(Store.addNotification(store.getWritableDatabase(),bank,packageName,text,eventTime))
                            getSharedPreferences("options",0).edit().putLong("live",System.currentTimeMillis()).apply();
                    }
                }
            } catch(RuntimeException e) {
                Log.w("RupeeBook","Bank notification could not be saved.");
            }
        },"bank-notification").start();
    }

    private static void append(StringBuilder target,CharSequence value) {
        if(value==null||target.length()>=MAX_TEXT)return;
        String text=value.toString().trim();
        if(text.isEmpty())return;
        if(target.length()>0)target.append('\n');
        int remaining=MAX_TEXT-target.length();
        target.append(text,0,Math.min(text.length(),remaining));
    }
}
