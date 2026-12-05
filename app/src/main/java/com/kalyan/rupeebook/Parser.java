package com.kalyan.rupeebook;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.regex.*;

final class Parser {
    static final class Entry {
        final String bank, instrument, last4, kind, due;
        final long paise;
        Entry(String bank, String instrument, String last4, String kind, long paise, String due) {
            this.bank=bank; this.instrument=instrument; this.last4=last4; this.kind=kind; this.paise=paise; this.due=due;
        }
    }
    static Pattern p(String s) { return Pattern.compile(s, Pattern.CASE_INSENSITIVE); }
    static boolean has(String s,String r) { return p(r).matcher(s).find(); }
    static final Pattern AMOUNT=p("(?:inr\\b\\.?|rs\\.?\\s*|₹)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)(?!\\d|\\.\\d)");
    static final Pattern TOTAL=p("(?:total\\s+(?:amount\\s+)?due|amount\\s+payable|total\\s+payable|statement\\s+balance)\\s*(?:is|of|:|=)?\\s*((?:inr\\b\\.?|rs\\.?|₹)\\s*[0-9][0-9,]*(?:\\.[0-9]{1,2})?)");
    static final Pattern DUE=p("(?:due\\s+(?:date|on|by)|pay\\s+by|scheduled\\s+(?:for|on))\\s*[:=]?\\s*(\\d{1,2}[ /-][a-z]{3,9}[ /-]\\d{2,4}|\\d{1,2}[./-]\\d{1,2}[./-]\\d{2,4}|\\d{4}-\\d{2}-\\d{2})\\b");
    static final Pattern ID=p("\\b(credit\\s+card|debit\\s+card|(?:a/c|acct|account)(?:\\s+(?:no\\.?|number))?|card)\\s*(?:(?:no\\.?|number|ending(?:\\s+(?:in|with))?|xx|[x*•:.-])\\s*)*(\\d{4})(?!\\d)");
    static final Pattern FASTAG_ID=p("\\bfastag\\s*(?:(?:ending(?:\\s+(?:in|with))?|[x*•:.-])\\s*)+(\\d{4})(?!\\d)");
    static String bank(String sender) {
        String key=sender.toUpperCase(Locale.ROOT).trim().replaceFirst("^[A-Z0-9]{2}-","").replaceFirst("-[A-Z]$","");
        if (key.equals("AXISBK")||key.equals("AXISCC")||key.equals("AXISUP")||key.equals("AXISFT")) return "Axis Bank";
        if (key.equals("SBICRD")||key.equals("SBICAR")) return "SBI Card";
        return "";
    }
    static Entry parse(String sender,String body) {
        String b=bank(sender);
        return parseBank(b,body);
    }
    static Entry parseBank(String b,String body) {
        if(b==null||(!b.equals("Axis Bank")&&!b.equals("SBI Card"))||body==null) return null;
        String s=body.replace('\u00a0',' ').replaceAll("\\s+"," ").trim();
        if(has(s,"\\b(?:otp|one[ -]time password|verification code|declined|failed|unsuccessful|not processed|not completed|not debited)\\b")) return null;
        boolean tag=has(s,"\\bfastag\\b");
        boolean statement=has(s,"\\b(?:statement|total\\s+(?:amount\\s+)?due|minimum\\s+(?:amount\\s+)?due|due\\s+date)\\b");
        boolean mandate=has(s,"\\b(?:autopay|auto debit|e-mandate|mandate)\\b");
        String kind;
        if(has(s,"\\b(?:refund(?:ed)?|reversal|reversed)\\b")) kind="Refund";
        else if(has(s,"\\b(?:payment\\s+(?:of\\s+.{1,60}\\s+)?(?:received|credited)|repayment|paid\\s+towards)\\b") && (b.equals("SBI Card")||has(s,"\\b(?:credit\\s+card|card\\s+bill)\\b"))) kind="Card repayment";
        else if(tag&&has(s,"\\b(?:top[ -]?up|recharge(?:d)?)\\b")) kind="FASTag top-up";
        else if(has(s,"\\b(?:transfer(?:red)?\\s+to\\s+self|own\\s+account|self\\s+transfer)\\b")) kind="Transfer";
        else if(mandate&&has(s,"\\b(?:will be|scheduled|upcoming)\\b")) kind="Upcoming autopay";
        else if(has(s,"\\b(?:spent|debited|withdrawn|used|paid)\\b")&&!has(s,"\\bwill be\\s+(?:debited|paid)\\b")) kind=tag?"Toll":"Debit";
        else if(has(s,"\\b(?:credited|received|deposited)\\b")||has(s,"\\b(?:money|funds)\\s+(?:sent|transferred)\\s+to\\s+you\\b")||has(s,"\\btransfer(?:red)?\\s+from\\b")) kind="Credit";
        else if(statement) kind="Statement due";
        else return null;

        String due=""; Matcher d=DUE.matcher(s);
        if(d.find()) due=normalizedDate(d.group(1));
        String money=s;
        if(kind.equals("Statement due")) {
            Matcher t=TOTAL.matcher(s);
            if(!t.find()) return null;
            money=t.group(1);
        } else {
            // Exclude amounts labeled as post-transaction balance or available credit.
            money=s.split("(?i)\\b(?:avl\\.?\\s*(?:bal(?:ance)?|limit)|available\\s+(?:balance|limit|credit)|clear\\s+balance|closing\\s+balance)\\b",2)[0];
        }
        Matcher m=AMOUNT.matcher(money);
        if(!m.find()) return null;
        long amount;
        try { amount=new BigDecimal(m.group(1).replace(",","")).movePointRight(2).longValueExact(); }
        catch (ArithmeticException|NumberFormatException e) { return null; }
        if(amount<=0 || amount>100000000000L) return null;

        Matcher id=ID.matcher(s);
        String last="", type="";
        while(id.find()) {
            String token=id.group(1).toLowerCase(Locale.ROOT);
            String candidate=token.startsWith("credit")?"Credit card":token.startsWith("debit")?"Debit card":token.equals("card")?"Card":"Account";
            if(type.isEmpty()||((kind.equals("Card repayment")||kind.equals("Statement due"))&&candidate.equals("Credit card"))) {type=candidate;last=id.group(2);}
        }
        if(type.equals("Card")&&b.equals("SBI Card")) type="Credit card";
        if(tag) { Matcher t=FASTAG_ID.matcher(s); last=t.find()?t.group(1):""; type="FASTag"; }
        if(type.isEmpty()&&b.equals("SBI Card")) type="Credit card";
        if(kind.equals("Debit")&&type.equals("Credit card")) kind="Purchase";
        if(kind.equals("Debit")&&has(s,"\\bupi\\b")) kind="UPI debit";
        return new Entry(b,type,last,kind,amount,due);
    }
    static String normalizedDate(String date) {
        String s=date.trim().replaceAll("[ ./]+","-");
        for(String f:new String[]{"yyyy-MM-dd","dd-MMMM-yyyy","dd-MMM-yyyy","dd-MMMM-yy","dd-MMM-yy","dd-MM-yyyy","dd-MM-yy"}) {
            try {
                if(f.equals("yyyy-MM-dd")&&!s.matches("\\d{4}-\\d{1,2}-\\d{1,2}")) continue;
                if(f.endsWith("yyyy")&&!s.matches(".*-\\d{4}")) continue;
                if(f.endsWith("-yy")&&!s.matches(".*-\\d{2}")) continue;
                SimpleDateFormat reader=new SimpleDateFormat(f,Locale.ENGLISH);
                reader.setLenient(false);
                java.text.ParsePosition pos=new java.text.ParsePosition(0);
                java.util.Date value=reader.parse(s,pos);
                if(value!=null && pos.getIndex()==s.length()) return new SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(value);
            } catch (RuntimeException ignored) { }
        }
        return "";
    }
}
