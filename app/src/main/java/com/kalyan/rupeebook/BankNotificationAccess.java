package com.kalyan.rupeebook;

import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;

final class BankNotificationAccess {
    private static final String ENABLED_LISTENERS_SETTING="enabled_notification_listeners";
    private BankNotificationAccess() {}

    static String bankForPackage(String packageName) {
        if("com.axis.mobile".equals(packageName))return "Axis Bank";
        if("com.ge.capital.konysbiapp".equals(packageName))return "SBI Card";
        return "";
    }

    static boolean enabled(Context context) {
        String enabled=Settings.Secure.getString(context.getContentResolver(),ENABLED_LISTENERS_SETTING);
        if(enabled==null)return false;
        ComponentName expected=new ComponentName(context,BankNotificationListener.class);
        for(String item:enabled.split(":"))if(expected.equals(ComponentName.unflattenFromString(item)))return true;
        return false;
    }
}
