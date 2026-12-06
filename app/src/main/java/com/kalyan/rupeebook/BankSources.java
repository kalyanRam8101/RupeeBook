package com.kalyan.rupeebook;

import java.util.Locale;

/** Exact sender and official-app allowlists for the supported pilot banks. */
final class BankSources {
    private BankSources() {}

    static String smsBank(String sender) {
        if(sender==null)return "";
        String key=sender.toUpperCase(Locale.ROOT).trim().replaceFirst("^[A-Z0-9]{2}-","").replaceFirst("-[A-Z]$","");
        switch(key){
            case "AXISBK":case "AXISCC":case "AXISUP":case "AXISFT":return "Axis Bank";
            case "SBICRD":case "SBICAR":return "SBI Card";
            case "HDFCBK":case "HDFCBN":return "HDFC Bank";
            case "UNIONB":return "Union Bank of India";
            default:return "";
        }
    }

    static String notificationBank(String packageName) {
        if("com.axis.mobile".equals(packageName))return "Axis Bank";
        if("com.ge.capital.konysbiapp".equals(packageName))return "SBI Card";
        if("com.hdfcbank.android.now".equals(packageName))return "HDFC Bank";
        if("com.infrasoft.uboi".equals(packageName))return "Union Bank of India";
        return "";
    }

    static boolean supports(String bank) {
        return "Axis Bank".equals(bank)||"SBI Card".equals(bank)||"HDFC Bank".equals(bank)||"Union Bank of India".equals(bank);
    }
}
