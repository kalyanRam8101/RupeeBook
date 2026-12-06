package com.kalyan.rupeebook;

import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;

final class BankNotificationAccess {
    private static final String ENABLED_LISTENERS_SETTING="enabled_notification_listeners";
    private BankNotificationAccess() {}

    static String bankForPackage(String packageName) {
        return BankSources.notificationBank(packageName);
    }

    static boolean enabled(Context context) {
        String enabled=Settings.Secure.getString(context.getContentResolver(),ENABLED_LISTENERS_SETTING);
        if(enabled==null)return false;
        ComponentName expected=new ComponentName(context,BankNotificationListener.class);
        for(String item:enabled.split(":"))if(expected.equals(ComponentName.unflattenFromString(item)))return true;
        return false;
    }
}
