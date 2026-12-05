package com.kalyan.rupeebook;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.text.*;
import java.util.*;
import java.math.BigDecimal;

public final class MainActivity extends Activity {
    static final String READ=Manifest.permission.READ_SMS, RECEIVE=Manifest.permission.RECEIVE_SMS;
    static final int ASK=7,NAVY=0xff13263c, GREEN=0xff116a58, MUTED=0xff466078, BACK=0xffedf3f5;
    LinearLayout body;
    TextView status, live, recent;
    Button access, scan;
    volatile boolean importing;
    boolean sample=false;
    final android.os.Handler repeat=new android.os.Handler(android.os.Looper.getMainLooper());
    long renderedLive=-1;
    final Runnable refresh=new Runnable(){ public void run(){ showStatus(); long captured=getPreferencesFile().getLong("live",0); if(!importing && renderedLive!=captured){renderedLive=captured; renderLedger();} repeat.postDelayed(this,3000); } };
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setStatusBarColor(BACK);
        getWindow().setNavigationBarColor(BACK);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BACK);
        LinearLayout root=column();root.setPadding(dp(20),dp(18),dp(20),dp(25));
        scroll.addView(root);
        root.addView(label("PRIVATE SMS PILOT   /   0.1",12,GREEN,true));
        root.addView(label("RupeeBook",33,NAVY,true));
        root.addView(label("Your bank alerts, in one place.",16,MUTED,false));
        LinearLayout card=panel(root);
        card.addView(label("SMS access",20,NAVY,true));
        status=label("",14,MUTED,false);card.addView(status);
        live=label("",14,MUTED,false);card.addView(live);
        access=button("Enable SMS access");card.addView(access);
        access.setOnClickListener(v->ask());
        scan=button("Import existing alerts");card.addView(scan);scan.setOnClickListener(v->importSms());
        Button settings=button("Open Android app permissions");card.addView(settings);settings.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));
        recent=label("",14,GREEN,false);card.addView(recent);
        Button demo=button("Show sample dashboard");root.addView(demo);
        demo.setOnClickListener(v->{sample=!sample;demo.setText(sample?"Return to my alerts":"Show sample dashboard");renderLedger();});
        body=column();root.addView(body);
        TextView privacy=label("Offline only. Supports selected Axis Bank and SBI Card SMS formats. No raw SMS is saved. This is not a bank statement.",13,MUTED,false);
        root.addView(privacy);
        setContentView(scroll);
    }
    @Override protected void onResume(){super.onResume();repeat.removeCallbacks(refresh);repeat.post(refresh);}
    @Override protected void onPause(){repeat.removeCallbacks(refresh);super.onPause();}
    boolean granted(String permission){return checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED;}
    boolean enabled(){return getPreferencesFile().getBoolean("enabled",false);}
    SharedPreferences getPreferencesFile(){return getSharedPreferences("options",0);}
    void ask() {
        new AlertDialog.Builder(this).setTitle("Allow bank SMS access?")
            .setMessage("RupeeBook needs Android SMS access to find supported bank alerts in existing and new messages. It ignores personal messages and OTPs, saves only extracted details on this phone, and never sends messages or uses the internet. Your current Messages app stays the default.")
            .setNegativeButton("Not now",null).setPositiveButton("Continue",(d,w)->{
                getPreferencesFile().edit().putBoolean("enabled",true).apply();
                if(!granted(READ)||!granted(RECEIVE))requestPermissions(new String[]{READ,RECEIVE},ASK);
                else importSms();
            }).show();
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){
        super.onRequestPermissionsResult(code,names,results);
        if(code==ASK){showStatus();if(granted(READ))importSms();else recent.setText("Android didn’t grant inbox access. Check app permissions; on some phones the installer can block this permission.");}
    }
    void showStatus() {
        boolean read=granted(READ), receive=granted(RECEIVE);
        status.setText("Inbox import: "+(read?"allowed":"not available")+"\nNew SMS: "+(receive&&enabled()?"allowed":"not available"));
        long t=getPreferencesFile().getLong("live",0);
        live.setText(t==0?"No live bank alert captured yet.":"Last live capture: "+date(t,"d MMM, h:mm a"));
        access.setEnabled(!importing&&(!read||!receive||!enabled()));
        scan.setEnabled(!importing&&read&&enabled());
    }
    void importSms(){
        if(!enabled()||!granted(READ)||importing)return;
        importing=true;recent.setText("Scanning inbox on this device…");showStatus();
        new Thread(()->{
            String result;
            try{
                int[] n=Store.scan(getApplicationContext());
                result=n[0]+" SMS checked · "+n[1]+" new supported alerts saved.";
            }catch(RuntimeException e){result="Couldn’t read the SMS inbox. Check Android app permissions and try again.";}
            final String note=result;
            runOnUiThread(()->{if(isDestroyed())return;importing=false;recent.setText(note);showStatus();renderLedger();});
        },"inbox-import").start();
    }
    static String money(long value){return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).format(BigDecimal.valueOf(value,2));}
    static String date(long value,String format){return new SimpleDateFormat(format,Locale.ENGLISH).format(new Date(value));}
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    TextView label(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        t.setPadding(0,dp(4),0,dp(4));return t;
    }
    Button button(String t){Button b=new Button(this);b.setText(t);b.setAllCaps(false);return b;}
    LinearLayout panel(LinearLayout l){
        LinearLayout p=column();p.setPadding(dp(15),dp(12),dp(15),dp(12));
        GradientDrawable bg=new GradientDrawable();bg.setColor(Color.WHITE);bg.setCornerRadius(dp(16));p.setBackground(bg);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);l.addView(p,lp);return p;
    }
    String display(String bank,String type,String suffix){
        return bank+" · "+(type.isEmpty()?"Unknown instrument":type)+(suffix.isEmpty()?" · needs review":" •"+suffix+(type.equals("Card")?" · needs review":""));
    }
    void renderLedger(){
        body.removeAllViews();
        if(sample){renderSample();return;}
        try(Store helper=new Store(this)){
            android.database.sqlite.SQLiteDatabase db=helper.getReadableDatabase();
            Calendar m=Calendar.getInstance();m.set(Calendar.DAY_OF_MONTH,1);m.set(Calendar.HOUR_OF_DAY,0);m.set(Calendar.MINUTE,0);m.set(Calendar.SECOND,0);m.set(Calendar.MILLISECOND,0);
            long start=m.getTimeInMillis();m.add(Calendar.MONTH,1);
            String end=String.valueOf(m.getTimeInMillis());
            LinearLayout totals=panel(body);
            totals.addView(label("This month · captured outflows",18,NAVY,true));
            try(Cursor c=db.rawQuery("SELECT bank,instrument,last4,SUM(paise) FROM alert WHERE stamp>=? AND stamp<? AND kind IN ('Purchase','Debit','UPI debit','Toll') AND last4<>'' AND instrument NOT IN ('','Card') GROUP BY bank,instrument,last4 ORDER BY SUM(paise) DESC",new String[]{String.valueOf(start),end})){
                if(!c.moveToFirst()) totals.addView(label("No matched spending alerts yet.",14,MUTED,false));
                else do {totals.addView(label(display(c.getString(0),c.getString(1),c.getString(2))+"  ·  "+money(c.getLong(3)),14,NAVY,false));}while(c.moveToNext());
            }
            LinearLayout dues=panel(body);
            dues.addView(label("Upcoming alerts",18,NAVY,true));
            try(Cursor c=db.rawQuery("SELECT bank,instrument,last4,kind,paise,due FROM alert a WHERE due>=? AND kind IN ('Statement due','Upcoming autopay') AND NOT EXISTS (SELECT 1 FROM alert b WHERE a.kind='Statement due' AND a.last4<>'' AND b.kind=a.kind AND b.bank=a.bank AND b.instrument=a.instrument AND b.last4=a.last4 AND b.stamp>a.stamp) ORDER BY due LIMIT 12",new String[]{date(System.currentTimeMillis(),"yyyy-MM-dd")})){
                if(!c.moveToFirst())dues.addView(label("No dated due alerts found.",14,MUTED,false));
                else do{dues.addView(label(display(c.getString(0),c.getString(1),c.getString(2))+"\n"+c.getString(3)+" · "+money(c.getLong(4))+" · "+c.getString(5),14,NAVY,false));}while(c.moveToNext());
            }
            dues.addView(label("Reported by SMS. Verify whether it is still unpaid.",12,MUTED,false));
            LinearLayout events=panel(body);
            events.addView(label("Recent alerts",18,NAVY,true));
            try(Cursor c=db.rawQuery("SELECT bank,instrument,last4,kind,paise,stamp FROM alert ORDER BY stamp DESC LIMIT 40",null)){
                if(!c.moveToFirst())events.addView(label("No supported alerts saved yet.",14,MUTED,false));
                else do{events.addView(label(c.getString(3)+" · "+money(c.getLong(4))+"\n"+display(c.getString(0),c.getString(1),c.getString(2))+" · "+date(c.getLong(5),"d MMM yyyy"),14,NAVY,false));}while(c.moveToNext());
            }
        }catch(RuntimeException e){body.addView(label("Local ledger unavailable. Try reopening the app.",14,MUTED,false));}
    }
    void renderSample(){
        LinearLayout x=panel(body);
        x.addView(label("Sample only · no personal data",14,GREEN,true));
        x.addView(label("Axis Bank · Credit card •4535",19,NAVY,true));
        x.addView(label("₹100.00 spent",25,NAVY,true));
        x.addView(label("Purchase   ₹50.00\nPurchase   ₹30.00\nPurchase   ₹20.00",15,MUTED,false));
        LinearLayout y=panel(body);y.addView(label("SBI Card · Credit card •9012",18,NAVY,true));
        y.addView(label("Statement due · ₹1,250.00\nDue 20 December · example",14,MUTED,false));
    }
}

