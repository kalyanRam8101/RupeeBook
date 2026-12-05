package com.kalyan.rupeebook;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class MainActivity extends Activity {
    static final String READ=Manifest.permission.READ_SMS, RECEIVE=Manifest.permission.RECEIVE_SMS;
    static final int ASK=7,NAVY=0xff13263c,GREEN=0xff116a58,MUTED=0xff466078,BACK=0xffedf3f5;
    static final int ACCOUNTS=0,CREDIT=1,DEBIT=2,UPCOMING=3;
    static final String[] TAB_NAMES={"Accounts","Credit","Debit","Upcoming"};
    static final String[] TAB_GLYPHS={"▤","↑","↓","◷"};
    ScrollView pageScroll;
    LinearLayout page,bottomNav;
    LinearLayout[] navItems=new LinearLayout[4];
    TextView[] navGlyphs=new TextView[4],navLabels=new TextView[4];
    TextView status,live,recent,notificationStatus;
    Button access,scan,notificationAccessButton;
    volatile boolean importing;
    boolean sample=false;
    int selectedTab=ACCOUNTS;
    String importNote="";
    final android.os.Handler repeat=new android.os.Handler(android.os.Looper.getMainLooper());
    long renderedLive=-1;
    final Runnable refresh=new Runnable(){public void run(){showStatus();long captured=getPreferencesFile().getLong("live",0);if(!importing&&renderedLive!=captured){renderedLive=captured;renderTab(true);}repeat.postDelayed(this,3000);}};

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null)selectedTab=Math.max(0,Math.min(3,state.getInt("selectedTab",ACCOUNTS)));
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setStatusBarColor(BACK);getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        LinearLayout shell=column();shell.setBackgroundColor(BACK);shell.setPadding(dp(18),dp(8),dp(18),0);
        LinearLayout brandRow=new LinearLayout(this);brandRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView mark=label("₹",20,Color.WHITE,true);mark.setGravity(Gravity.CENTER);mark.setBackground(roundShape(GREEN,dp(13)));
        LinearLayout.LayoutParams markParams=new LinearLayout.LayoutParams(dp(40),dp(40));brandRow.addView(mark,markParams);
        TextView brand=label("RupeeBook",21,NAVY,true);LinearLayout.LayoutParams brandParams=new LinearLayout.LayoutParams(0,-2,1);brandParams.leftMargin=dp(10);brandRow.addView(brand,brandParams);
        TextView offline=label("OFFLINE",10,GREEN,true);offline.setLetterSpacing(.08f);offline.setPadding(dp(10),dp(7),dp(10),dp(7));offline.setBackground(roundShape(0xffe3f1ed,dp(12)));brandRow.addView(offline);
        shell.addView(brandRow);
        shell.addView(label("Private finance · stored on this device",12,MUTED,false));
        pageScroll=new ScrollView(this);pageScroll.setFillViewport(true);pageScroll.setClipToPadding(false);pageScroll.setBackgroundColor(BACK);
        page=column();page.setPadding(0,dp(8),0,dp(20));pageScroll.addView(page);
        LinearLayout.LayoutParams scrollParams=new LinearLayout.LayoutParams(-1,0,1);scrollParams.topMargin=dp(4);shell.addView(pageScroll,scrollParams);
        bottomNav=new LinearLayout(this);bottomNav.setGravity(Gravity.CENTER);bottomNav.setOrientation(LinearLayout.HORIZONTAL);bottomNav.setPadding(0,dp(5),0,dp(5));bottomNav.setBackgroundColor(Color.WHITE);bottomNav.setElevation(dp(10));
        shell.addView(bottomNav,new LinearLayout.LayoutParams(-1,-2));
        createNavigation();setContentView(shell);renderTab(false);
    }
    @Override protected void onSaveInstanceState(Bundle out){out.putInt("selectedTab",selectedTab);super.onSaveInstanceState(out);}
    @Override protected void onResume(){super.onResume();repeat.removeCallbacks(refresh);repeat.post(refresh);}
    @Override protected void onPause(){repeat.removeCallbacks(refresh);super.onPause();}

    void createNavigation(){
        for(int i=0;i<TAB_NAMES.length;i++){
            final int index=i;LinearLayout item=column();item.setGravity(Gravity.CENTER);item.setPadding(dp(2),dp(5),dp(2),dp(5));
            TextView glyph=label(TAB_GLYPHS[i],19,MUTED,true);glyph.setGravity(Gravity.CENTER);glyph.setPadding(0,0,0,0);item.addView(glyph);
            TextView title=label(TAB_NAMES[i],11,MUTED,false);title.setGravity(Gravity.CENTER);title.setPadding(0,0,0,0);item.addView(title);
            item.setClickable(true);item.setFocusable(true);item.setContentDescription(TAB_NAMES[i]);item.setOnClickListener(v->selectTab(index));
            navItems[i]=item;navGlyphs[i]=glyph;navLabels[i]=title;
            bottomNav.addView(item,new LinearLayout.LayoutParams(0,-2,1));
        }
    }
    void selectTab(int tab){if(tab==selectedTab)return;selectedTab=tab;sample=false;renderTab(true);}
    void updateNavigation(){
        for(int i=0;i<navItems.length;i++){
            boolean selected=i==selectedTab;navGlyphs[i].setTextColor(selected?GREEN:MUTED);navLabels[i].setTextColor(selected?GREEN:MUTED);
            navLabels[i].setTypeface(Typeface.DEFAULT,selected?Typeface.BOLD:Typeface.NORMAL);
            navItems[i].setSelected(selected);
            navItems[i].setBackground(rippleBackground(selected?0xffedf5f2:Color.WHITE,0,selected?0x220f766e:0x110f766e,dp(14)));
        }
    }
    void renderTab(boolean animate){
        if(page==null)return;
        page.removeAllViews();status=live=recent=notificationStatus=null;access=scan=notificationAccessButton=null;
        if(animate){page.animate().cancel();page.setAlpha(0f);page.setTranslationY(dp(8));}
        String heading=selectedTab==UPCOMING?"Upcoming & subscriptions":TAB_NAMES[selectedTab];
        String subtitle=selectedTab==ACCOUNTS?"A graph of supported alerts by account · not a live balance":
            selectedTab==CREDIT?"Money received and refunds captured from supported alerts":
            selectedTab==DEBIT?"Purchases, debits, payments and transfers captured":
            "Dated statements and scheduled autopay alerts";
        page.addView(label(heading,25,NAVY,true));page.addView(label(subtitle,14,MUTED,false));
        if(sample)page.addView(label("SAMPLE DATA · NO PERSONAL INFORMATION",11,GREEN,true));
        if(selectedTab==ACCOUNTS)renderAccounts();
        else if(selectedTab==CREDIT)renderCreditTab();
        else if(selectedTab==DEBIT)renderDebitTab();
        else renderUpcomingTab();
        pageScroll.scrollTo(0,0);updateNavigation();showStatus();revealChildren(page);
        if(animate)page.animate().alpha(1f).translationY(0).setDuration(230).setInterpolator(new DecelerateInterpolator()).start();
    }

    void renderAccounts(){
        LinearLayout graph=panel(page);graph.addView(label("Captured flow by account",18,NAVY,true));
        graph.addView(label("Green: credits and refunds   ·   Navy: purchases, debits and tolls",12,MUTED,false));
        ArrayList<AccountFlow> flows=sample?sampleFlows():loadAccountFlows();
        if(flows.isEmpty())graph.addView(label("Matched account details will appear after supported alerts with a known last four digits.",14,MUTED,false));
        else graph.addView(new AccountFlowChart(flows),new LinearLayout.LayoutParams(-1,-2));
        graph.addView(label("All captured history. Transfers and card repayments are excluded from spending bars. This is not a live balance.",12,MUTED,false));
        Button sampleButton=button(sample?"Return to my accounts":"Show sample dashboard");graph.addView(sampleButton);
        sampleButton.setOnClickListener(v->{sample=!sample;renderTab(true);});
        if(sample){
            LinearLayout examples=panel(page);examples.addView(label("Example accounts",17,NAVY,true));
            examples.addView(label("Axis Bank · Credit card •4535\nIn  ₹0.00     Spending  ₹100.00",14,MUTED,false));
            examples.addView(label("SBI Card · Credit card •9012\nIn  ₹1,250.00     Spending  ₹350.00",14,MUTED,false));
        }else renderAccessCard();
    }
    ArrayList<AccountFlow> sampleFlows(){
        ArrayList<AccountFlow> result=new ArrayList<>();result.add(new AccountFlow("Axis Bank","Credit card","4535",0,10000));result.add(new AccountFlow("SBI Card","Credit card","9012",125000,35000));return result;
    }
    ArrayList<AccountFlow> loadAccountFlows(){
        ArrayList<AccountFlow> result=new ArrayList<>();
        String sql="SELECT bank,instrument,last4,SUM(CASE WHEN kind IN ('Credit','Refund') THEN paise ELSE 0 END),SUM(CASE WHEN kind IN ('Purchase','Debit','UPI debit','Toll') THEN paise ELSE 0 END) FROM alert WHERE last4<>'' AND instrument NOT IN ('','Card') GROUP BY bank,instrument,last4 HAVING SUM(CASE WHEN kind IN ('Credit','Refund','Purchase','Debit','UPI debit','Toll') THEN paise ELSE 0 END)>0 ORDER BY bank,instrument,last4";
        try(Store helper=new Store(this);Cursor rows=helper.getReadableDatabase().rawQuery(sql,null)){
            while(rows.moveToNext())result.add(new AccountFlow(rows.getString(0),rows.getString(1),rows.getString(2),rows.getLong(3),rows.getLong(4)));
        }catch(RuntimeException ignored){}
        return result;
    }
    void renderAccessCard(){
        LinearLayout card=panel(page);card.addView(label("SMS access",18,NAVY,true));
        status=label("",14,MUTED,false);card.addView(status);live=label("",14,MUTED,false);card.addView(live);
        access=button("Enable SMS access");styleButton(access,true);card.addView(access);access.setOnClickListener(v->ask());
        scan=button("Import existing alerts");card.addView(scan);scan.setOnClickListener(v->importSms());
        Button settings=button("Open Android app permissions");card.addView(settings);settings.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));
        recent=label(importNote,13,GREEN,false);card.addView(recent);
        LinearLayout notifications=panel(page);notifications.addView(label("Bank app notifications",18,NAVY,true));
        notificationStatus=label("",14,MUTED,false);notifications.addView(notificationStatus);
        notificationAccessButton=button("Enable bank notification access");styleButton(notificationAccessButton,true);notifications.addView(notificationAccessButton);
        notificationAccessButton.setOnClickListener(v->askNotificationAccess());
        card.addView(label("Your default Messages app stays unchanged. RupeeBook stores extracted fields only and keeps them on this phone.",12,MUTED,false));
    }

    void renderCreditTab(){
        if(sample){renderSampleEvents("Credit examples",new String[]{"Credit · ₹250.00 received\nAxis Bank · Account •1234","Refund · ₹50.00\nAxis Bank · Credit card •4535"});return;}
        renderTransactionTab("Credits this month","kind IN ('Credit','Refund')","Incoming credits and refunds", "No supported credits or refunds captured yet.");
    }
    void renderDebitTab(){
        if(sample){renderSampleEvents("Debit examples",new String[]{"Purchase · ₹50.00\nAxis Bank · Credit card •4535","Card repayment · ₹1,250.00\nSBI Card · Credit card •9012","UPI debit · ₹100.02\nAxis Bank · Account •1234"});return;}
        renderTransactionTab("Debits this month","kind IN ('Purchase','Debit','UPI debit','Toll','Card repayment','Transfer','FASTag top-up')","Outgoing and payment alerts", "No supported debit or payment alerts captured yet.");
        page.addView(label("This tab includes repayments and transfers. The Accounts graph leaves those out of spending to avoid double-counting.",12,MUTED,false));
    }
    void renderTransactionTab(String heading,String filter,String listTitle,String empty){
        long[] bounds=monthBounds();long total=0;int count=0;
        try(Store helper=new Store(this);Cursor row=helper.getReadableDatabase().rawQuery("SELECT COALESCE(SUM(paise),0),COUNT(*) FROM alert WHERE "+filter+" AND stamp>=? AND stamp<?",new String[]{String.valueOf(bounds[0]),String.valueOf(bounds[1])})){
            if(row.moveToFirst()){total=row.getLong(0);count=row.getInt(1);}
        }catch(RuntimeException ignored){}
        LinearLayout summary=panel(page);summary.addView(label(heading,15,MUTED,true));summary.addView(label(money(total),30,NAVY,true));summary.addView(label(count+" captured alerts",13,MUTED,false));
        addStoredAlertList(listTitle,"SELECT bank,instrument,last4,kind,paise,stamp FROM alert WHERE "+filter+" ORDER BY stamp DESC LIMIT 100",null,empty);
    }
    void renderUpcomingTab(){
        if(sample){renderSampleEvents("Upcoming examples",new String[]{"Statement due · ₹1,250.00\nSBI Card •9012 · 20 Dec","Upcoming autopay · ₹250.00\nAxis Bank · Account •1234 · 20 Dec"});page.addView(label("Only explicitly dated alerts are shown. Subscriptions are not inferred from repeated past purchases.",12,MUTED,false));return;}
        page.addView(label("Shows dated statement due and scheduled autopay alerts. A recurring subscription is shown only when the alert explicitly identifies a scheduled payment.",12,MUTED,false));
        addStoredAlertList("Upcoming payments","SELECT bank,instrument,last4,kind,paise,stamp,due FROM alert WHERE kind IN ('Statement due','Upcoming autopay') AND due>=? ORDER BY due,stamp DESC LIMIT 100",new String[]{date(System.currentTimeMillis(),"yyyy-MM-dd")},"No future dated payment alerts captured yet.");
        page.addView(label("Reported by the alert. Verify whether a statement is still unpaid; RupeeBook does not confirm balances.",12,MUTED,false));
    }
    void renderSampleEvents(String title,String[] events){
        LinearLayout card=panel(page);card.addView(label("Sample only · no personal data",12,GREEN,true));card.addView(label(title,18,NAVY,true));
        for(String event:events){TextView row=label(event,14,NAVY,false);row.setPadding(0,dp(9),0,dp(9));card.addView(row);}
    }
    void addStoredAlertList(String title,String sql,String[] args,String empty){
        LinearLayout list=panel(page);list.addView(label(title,18,NAVY,true));
        try(Store helper=new Store(this);Cursor rows=helper.getReadableDatabase().rawQuery(sql,args)){
            if(!rows.moveToFirst()){list.addView(label(empty,14,MUTED,false));return;}
            do{
                String due=rows.getColumnCount()>6?" · "+rows.getString(6):"";
                TextView row=label(rows.getString(3)+" · "+money(rows.getLong(4))+"\n"+display(rows.getString(0),rows.getString(1),rows.getString(2))+" · "+date(rows.getLong(5),"d MMM yyyy")+due,14,NAVY,false);
                row.setPadding(0,dp(10),0,dp(10));list.addView(row);
                View divider=new View(this);divider.setBackgroundColor(0xffe8eef0);list.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
            }while(rows.moveToNext());
        }catch(RuntimeException e){list.addView(label("Local alert history is unavailable. Try reopening the app.",14,MUTED,false));}
    }

    void ask(){
        new AlertDialog.Builder(this).setTitle("Allow bank SMS access?")
            .setMessage("RupeeBook needs Android SMS access to find supported bank alerts in existing and new messages. It ignores personal messages and OTPs, saves only extracted details on this phone, and never sends messages or uses the internet. Your current Messages app stays the default.")
            .setNegativeButton("Not now",null).setPositiveButton("Continue",(d,w)->{
                getPreferencesFile().edit().putBoolean("enabled",true).apply();
                if(!granted(READ)||!granted(RECEIVE))requestPermissions(new String[]{READ,RECEIVE},ASK);else importSms();
            }).show();
    }
    void askNotificationAccess(){
        new AlertDialog.Builder(this).setTitle("Allow bank app notification access?")
            .setMessage("Android notification access can expose notification content from apps on this phone to a listener. RupeeBook filters for the official Axis Mobile and SBI Card app packages before reading text, parses supported alerts on this device, and stores only extracted transaction details. It does not save or send notification text. Continue to Android settings to choose whether to enable RupeeBook; you can turn access off there at any time.")
            .setNegativeButton("Not now",null).setPositiveButton("Open Android settings",(d,w)->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))).show();
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){
        super.onRequestPermissionsResult(code,names,results);
        if(code==ASK){showStatus();if(granted(READ))importSms();else{importNote="Android didn’t grant inbox access. Check app permissions and try again.";if(recent!=null)recent.setText(importNote);}}
    }
    void showStatus(){
        boolean read=granted(READ),receive=granted(RECEIVE);
        if(status!=null)status.setText("Inbox import: "+(read?"allowed":"not available")+"\nNew SMS: "+(receive&&enabled()?"allowed":"not available"));
        if(live!=null){long t=getPreferencesFile().getLong("live",0);live.setText(t==0?"No live alert captured yet.":"Last live capture: "+date(t,"d MMM, h:mm a"));}
        boolean notificationAllowed=BankNotificationAccess.enabled(this);
        if(notificationStatus!=null)notificationStatus.setText("Axis Mobile and SBI Card notifications: "+(notificationAllowed?"access allowed":"access not allowed"));
        if(notificationAccessButton!=null){String text=notificationAllowed?"Manage notification access":"Enable bank notification access";if(!text.contentEquals(notificationAccessButton.getText())){notificationAccessButton.setText(text);styleButton(notificationAccessButton,!notificationAllowed);}}
        if(access!=null)access.setEnabled(!importing&&(!read||!receive||!enabled()));
        if(scan!=null)scan.setEnabled(!importing&&read&&enabled());
    }
    void importSms(){
        if(!enabled()||!granted(READ)||importing)return;
        importing=true;importNote="Scanning inbox on this device…";if(recent!=null)recent.setText(importNote);showStatus();
        new Thread(()->{
            String result;
            try{int[] n=Store.scan(getApplicationContext());result=n[0]+" SMS checked · "+n[1]+" new supported alerts saved.";}
            catch(RuntimeException e){result="Couldn’t read the SMS inbox. Check Android app permissions and try again.";}
            final String note=result;
            runOnUiThread(()->{if(isDestroyed())return;importing=false;importNote=note;renderTab(true);});
        },"inbox-import").start();
    }

    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    TextView label(String text,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setPadding(0,dp(4),0,dp(4));return t;
    }
    LinearLayout panel(LinearLayout parent){
        LinearLayout card=column();card.setPadding(dp(17),dp(15),dp(17),dp(15));GradientDrawable bg=roundShape(Color.WHITE,dp(20));card.setBackground(bg);card.setElevation(dp(2));card.setClipToOutline(true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);parent.addView(card,lp);return card;
    }
    Button button(String text){Button b=new Button(this);b.setText(text);styleButton(b,false);return b;}
    void styleButton(Button b,boolean primary){
        int fill=primary?GREEN:0xfff0f6f5;int ink=primary?Color.WHITE:NAVY;
        b.setBackground(rippleBackground(fill,primary?0:0xffd9e7e5,primary?0x44ffffff:0x220f766e,dp(15)));
        b.setTextColor(ink);b.setTextSize(14);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setAllCaps(false);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(52));b.setPadding(dp(14),0,dp(14),0);b.setElevation(primary?dp(1):0);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(4);lp.bottomMargin=dp(4);b.setLayoutParams(lp);
        b.setOnTouchListener((view,event)->{if(event.getAction()==MotionEvent.ACTION_DOWN)view.animate().scaleX(.97f).scaleY(.97f).alpha(.92f).setDuration(90).start();else if(event.getAction()==MotionEvent.ACTION_UP||event.getAction()==MotionEvent.ACTION_CANCEL)view.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(160).setInterpolator(new DecelerateInterpolator()).start();return false;});
    }
    GradientDrawable roundShape(int color,int radius){GradientDrawable shape=new GradientDrawable();shape.setColor(color);shape.setCornerRadius(radius);return shape;}
    RippleDrawable rippleBackground(int color,int stroke,int rippleColor,int radius){
        GradientDrawable shape=roundShape(color,radius);if(stroke!=0)shape.setStroke(dp(1),stroke);GradientDrawable mask=roundShape(Color.WHITE,radius);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor),shape,mask);
    }
    void revealChildren(ViewGroup group){
        for(int i=0;i<group.getChildCount();i++){View child=group.getChildAt(i);child.animate().cancel();child.setAlpha(0f);child.setTranslationY(dp(10));child.setScaleX(.99f);child.setScaleY(.99f);child.animate().alpha(1f).translationY(0).scaleX(1f).scaleY(1f).setStartDelay(i*34L).setDuration(260).setInterpolator(new DecelerateInterpolator(1.3f)).start();}
    }
    String display(String bank,String instrument,String last4){return bank+" · "+(instrument.isEmpty()?"Unknown instrument":instrument)+(last4.isEmpty()?" · needs review":" •"+last4);}
    static String money(long paise){return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).format(BigDecimal.valueOf(paise,2));}
    static String date(long millis,String format){return new SimpleDateFormat(format,Locale.ENGLISH).format(new Date(millis));}
    long[] monthBounds(){Calendar c=Calendar.getInstance();c.set(Calendar.DAY_OF_MONTH,1);c.set(Calendar.HOUR_OF_DAY,0);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);long start=c.getTimeInMillis();c.add(Calendar.MONTH,1);return new long[]{start,c.getTimeInMillis()};}
    boolean granted(String permission){return checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED;}
    boolean enabled(){return getPreferencesFile().getBoolean("enabled",false);}
    SharedPreferences getPreferencesFile(){return getSharedPreferences("options",0);}

    static final class AccountFlow{
        final String bank,instrument,last4;final long inPaise,outPaise;
        AccountFlow(String bank,String instrument,String last4,long inPaise,long outPaise){this.bank=bank;this.instrument=instrument;this.last4=last4;this.inPaise=inPaise;this.outPaise=outPaise;}
    }
    final class AccountFlowChart extends View{
        final ArrayList<AccountFlow> flows;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        AccountFlowChart(ArrayList<AccountFlow> flows){super(MainActivity.this);this.flows=flows;setLayerType(View.LAYER_TYPE_SOFTWARE,null);setContentDescription(accessibleSummary(flows));}
        String accessibleSummary(ArrayList<AccountFlow> values){
            StringBuilder summary=new StringBuilder("Captured account flow. Not a live balance. ");
            for(AccountFlow f:values)summary.append(f.bank).append(" ").append(f.instrument).append(" ending ").append(f.last4).append(": incoming ").append(money(f.inPaise)).append(", spending ").append(money(f.outPaise)).append(". ");
            return summary.toString();
        }
        @Override protected void onMeasure(int widthSpec,int heightSpec){int height=dp(12+flows.size()*88);setMeasuredDimension(resolveSize(MeasureSpec.getSize(widthSpec),widthSpec),resolveSize(height,heightSpec));}
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);float max=1;for(AccountFlow f:flows)max=Math.max(max,Math.max(f.inPaise,f.outPaise));
            float width=getWidth(),labelWidth=dp(34),valueWidth=dp(94),barLeft=labelWidth+dp(5),barWidth=Math.max(dp(34),width-barLeft-valueWidth-dp(8));
            float y=dp(3),barHeight=dp(8),rowHeight=dp(68);
            for(AccountFlow f:flows){
                paint.setColor(NAVY);paint.setTextSize(dp(12));paint.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));paint.setTextAlign(Paint.Align.LEFT);
                canvas.drawText(f.bank+" · "+f.instrument+" •"+f.last4,0,y+dp(12),paint);y+=dp(20);
                drawBar(canvas,"In",f.inPaise,max,barLeft,barWidth,valueWidth,y,barHeight,GREEN);
                drawBar(canvas,"Out",f.outPaise,max,barLeft,barWidth,valueWidth,y+dp(20),barHeight,NAVY);
                y+=rowHeight;
            }
        }
        void drawBar(Canvas canvas,String label,long amount,float max,float left,float width,float valueWidth,float y,float height,int color){
            paint.setTextAlign(Paint.Align.LEFT);paint.setTextSize(dp(10));paint.setTypeface(Typeface.DEFAULT);paint.setColor(MUTED);canvas.drawText(label,0,y+height,paint);
            paint.setColor(0xffe7eef0);canvas.drawRoundRect(new RectF(left,y,left+width,y+height),height/2,height/2,paint);
            if(amount>0){paint.setColor(color);float fill=Math.max(height,Math.min(width,width*((float)amount/max)));canvas.drawRoundRect(new RectF(left,y,left+fill,y+height),height/2,height/2,paint);}
            paint.setColor(NAVY);paint.setTextSize(dp(10));paint.setTextAlign(Paint.Align.RIGHT);canvas.drawText(money(amount),getWidth(),y+height,paint);
        }
    }
}
