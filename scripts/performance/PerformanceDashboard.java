package com.craftstudio.cslauncher.game;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.io.*;
import java.util.*;

public final class PerformanceDashboard {
    private static final int BG=0x8610141B, PANEL=0x7A151B27, PANEL2=0x8C1B2432;
    private static final int CYAN=Color.rgb(94,235,225), ORANGE=Color.rgb(255,174,61), WHITE=0xFFF0F5FA, MUTED=0xFF9BA9B8;
    private static final Handler HANDLER=new Handler(Looper.getMainLooper());
    private static final String[] TABS={"Styles","Renderer","Game","Performance","Java","Wallpapers","Launcher"};
    private PerformanceDashboard(){}

    public static void show(final Activity a){
        if(a==null||a.isFinishing()) return;
        final android.content.SharedPreferences prefs=a.getSharedPreferences("cl_performance",Context.MODE_PRIVATE);
        final LinearLayout page=new LinearLayout(a); page.setOrientation(LinearLayout.HORIZONTAL);
        page.setBackgroundColor(BG);
        applyWallpaper(a,page,prefs.getString("wallpaper","bg_hero_minecraft"));
        LinearLayout rail=new LinearLayout(a); rail.setOrientation(LinearLayout.VERTICAL);
        rail.setGravity(Gravity.TOP|Gravity.CENTER_HORIZONTAL); rail.setPadding(dp(a,4),dp(a,10),dp(a,4),dp(a,8));
        rail.setBackgroundColor(0xFF0D131D);
        LinearLayout.LayoutParams railLp=new LinearLayout.LayoutParams(dp(a,48),-1); page.addView(rail,railLp);
        String[] icons={"CL","⌂","◈","▤","⚙"};
        final TextView[] railItems=new TextView[icons.length];
        for(int i=0;i<icons.length;i++){
            TextView ic=label(a,icons[i],i==0?12:18,i==0?CYAN:MUTED,true); ic.setGravity(Gravity.CENTER);
            ic.setBackground(shape(i==0?0xFF17323A:0x44232D3B,i==0?CYAN:0x884B5968,1,dp(a,11)));
            ic.setClickable(true); ic.setFocusable(true);
            LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(a,40),dp(a,40)); ip.bottomMargin=dp(a,10); rail.addView(ic,ip);
            railItems[i]=ic;
        }
        View spacer=new View(a); rail.addView(spacer,new LinearLayout.LayoutParams(1,0,1));
        TextView dot=label(a,"●",13,CYAN,true); dot.setGravity(Gravity.CENTER); rail.addView(dot,new LinearLayout.LayoutParams(dp(a,36),dp(a,32)));

        LinearLayout main=new LinearLayout(a); main.setOrientation(LinearLayout.VERTICAL);
        main.setPadding(dp(a,10),dp(a,8),dp(a,10),dp(a,8));
        page.addView(main,new LinearLayout.LayoutParams(0,-1,1));
        LinearLayout rightRail=new LinearLayout(a); rightRail.setOrientation(LinearLayout.VERTICAL); rightRail.setGravity(Gravity.TOP|Gravity.CENTER_HORIZONTAL); rightRail.setPadding(dp(a,4),dp(a,10),dp(a,4),dp(a,8)); rightRail.setBackgroundColor(0x66101822); page.addView(rightRail,new LinearLayout.LayoutParams(dp(a,48),-1));
        LinearLayout header=new LinearLayout(a); header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=label(a,"COLD  /  PERFORMANCE",15,WHITE,true); header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView close=label(a,"✕",18,CYAN,true); close.setGravity(Gravity.CENTER);
        header.addView(close,new LinearLayout.LayoutParams(dp(a,38),dp(a,34)));
        main.addView(header);
        TextView subtitle=label(a,"GAME TUNING  •  DEVICE MONITOR",8,MUTED,true);
        LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,-2); slp.topMargin=dp(a,2); main.addView(subtitle,slp);

        HorizontalScrollView tabsScroll=new HorizontalScrollView(a); tabsScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout tabs=new LinearLayout(a); tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabsScroll.addView(tabs); LinearLayout.LayoutParams tlp=new LinearLayout.LayoutParams(-1,dp(a,42)); tlp.topMargin=dp(a,7); main.addView(tabsScroll,tlp);
        ScrollView bodyScroll=new ScrollView(a); bodyScroll.setFillViewport(false); bodyScroll.setClipToPadding(false);
        LinearLayout body=new LinearLayout(a); body.setOrientation(LinearLayout.VERTICAL); body.setPadding(0,dp(a,5),0,dp(a,8)); bodyScroll.addView(body);
        main.addView(bodyScroll,new LinearLayout.LayoutParams(-1,0,1));

        final String[] current={"Overview"};
        Runnable[] render=new Runnable[1];
        render[0]=()->{
            body.removeAllViews();
            if("Overview".equals(current[0])){
                cardTitle(a,body,"Performance profile","Choose a real launcher performance policy. It is applied on the next Minecraft launch.");
                LinearLayout profiles=horizontal(a); body.addView(profiles);
                String[] ps={"Battery","Performance","Turbo"};
                String selectedMode=a.getSharedPreferences("cslauncher_settings",Context.MODE_PRIVATE).getString("perfMode","normal");
                for(String p:ps){ boolean active=("Battery".equals(p)&&"normal".equals(selectedMode))||("Performance".equals(p)&&"performance".equals(selectedMode))||("Turbo".equals(p)&&"maximum".equals(selectedMode)); Button b=chip(a,p,active); b.setOnClickListener(v->{String mode="Battery".equals(p)?"normal":("Turbo".equals(p)?"maximum":"performance");a.getSharedPreferences("cslauncher_settings",Context.MODE_PRIVATE).edit().putString("perfMode",mode).apply();prefs.edit().putString("profile",p).apply();render[0].run();}); LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(a,35),1); bp.setMargins(dp(a,2),dp(a,5),dp(a,2),dp(a,3)); profiles.addView(b,bp); }
                cardTitle(a,body,"Live device monitor","Values read from Android while this page is open.");
                LinearLayout r1=horizontal(a); body.addView(r1); metricCard(a,r1,"RAM USED",readRam(a));
                metricCard(a,r1,"REFRESH RATE",readRefresh(a));
                LinearLayout r2=horizontal(a); body.addView(r2); metricCard(a,r2,"THERMAL",readThermal(a));
                metricCard(a,r2,"BATTERY TEMP",readBatteryTemp(a));
                cardTitle(a,body,"Live game performance","The in-game page reads the renderer's real FPS counter; the launcher home cannot read another process's live frames.");
                int liveFps=readLiveFps();
                infoCard(a,body,"LIVE FPS",liveFps>0?liveFps+" FPS":"Open this page from the in-game menu while Minecraft is running.");
                infoCard(a,body,"FRAME TIME",liveFps>0?String.format(Locale.US,"%.1f ms",1000f/liveFps):"No renderer sample available.");
            }else if("Graphics".equals(current[0])){
                cardTitle(a,body,"Graphics & frame pacing","These choices update the active Minecraft profile options.txt and apply on the next launch.");
                optionCard(a,body,"Render distance","Choose a target for Minecraft render distance.",new String[]{"6","8","10","12","16"}, "render_distance","8");
                optionCard(a,body,"FPS limit","Select a target frame cap.",new String[]{"30","60","90","120","Unlimited"},"fps_limit","60");
                optionCard(a,body,"Graphics quality","Choose a visual preset.",new String[]{"Fast","Balanced","Fancy"},"graphics_quality","Fast");
                optionSwitch(a,body,"V-Sync preference","Save your preferred frame pacing option.","vsync",false);
                optionSwitch(a,body,"Particles preference","Save a lower-particle preference.","low_particles",true);
            }else if("Thermal".equals(current[0])){
                cardTitle(a,body,"Thermal & power","Live device readings and safe session preferences.");
                infoCard(a,body,"THERMAL STATUS",readThermal(a));
                infoCard(a,body,"BATTERY TEMPERATURE",readBatteryTemp(a));
                optionSwitch(a,body,"Battery saver reminder","Show a reminder when battery is low.","battery_reminder",true);
                optionSwitch(a,body,"Thermal pause reminder","Show a reminder if Android reports severe thermal status.","thermal_reminder",true);
            }else{
                cardTitle(a,body,"Launcher tools","Settings are stored locally on this device.");
                infoCard(a,body,"PROFILE",a.getSharedPreferences("cslauncher_settings",Context.MODE_PRIVATE).getString("perfMode","normal"));
                infoCard(a,body,"FPS MONITOR","Real FPS is read from the in-game renderer counter when this page is opened in-game.");
                infoCard(a,body,"DEVICE CONTROL","No root, overclock, or unsupported system changes are attempted.");
            }
        };
        for(String tab:TABS){ Button b=chip(a,tab,tab.equals(current[0])); b.setOnClickListener(v->{current[0]=tab;updateNavigation(tabs,railItems,tab,a);render[0].run();}); LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-2,dp(a,36));bp.rightMargin=dp(a,6);tabs.addView(b,bp); }
        final String[] railTargets={"Overview","Overview","Graphics","Thermal","Tools"};
        for(int i=0;i<railItems.length;i++){ final String target=railTargets[i]; railItems[i].setOnClickListener(v->{current[0]=target;updateNavigation(tabs,railItems,target,a);render[0].run();}); }
        final TextView[] rightItems=new TextView[4];
        String[] rightIcons={"⚙","♙","▦","⌁"};
        for(int i=0;i<rightIcons.length;i++){TextView item=label(a,rightIcons[i],18,MUTED,true);item.setGravity(Gravity.CENTER);item.setBackground(shape(0x44232D3B,0x884B5968,1,dp(a,11)));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(a,40),dp(a,40));ip.bottomMargin=dp(a,10);rightRail.addView(item,ip);rightItems[i]=item;}
        final String[] rightTargets={"Tools","Overview","Graphics","Thermal"};
        for(int i=0;i<rightItems.length;i++){final String target=rightTargets[i];rightItems[i].setOnClickListener(v->{current[0]=target;updateNavigation(tabs,railItems,target,a);render[0].run();});}
        updateNavigation(tabs,railItems,current[0],a);
        render[0].run();
        final AlertDialog dialog=new AlertDialog.Builder(a).create();
        dialog.setView(page,0,0,0,0);
        close.setOnClickListener(v->dialog.dismiss());
        dialog.setOnShowListener(d->{Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);WindowManager.LayoutParams at=w.getAttributes();at.dimAmount=0.22f;w.setAttributes(at);}});
        dialog.setOnDismissListener(d->HANDLER.removeCallbacksAndMessages(dialog));
        dialog.show();
        final Runnable updater=new Runnable(){public void run(){if(!dialog.isShowing()||a.isFinishing())return;if("Overview".equals(current[0]))render[0].run();HANDLER.postAtTime(this,dialog,android.os.SystemClock.uptimeMillis()+1500);}};
        HANDLER.postAtTime(updater,dialog,android.os.SystemClock.uptimeMillis()+1500);
    }

    private static void updateNavigation(LinearLayout tabs,TextView[] railItems,String selected,Activity a){
        for(int i=0;i<tabs.getChildCount();i++){
            Button b=(Button)tabs.getChildAt(i); boolean on=b.getText().toString().equals(selected);
            b.setBackground(shape(on?0xCC15323A:0x77232D3B,on?CYAN:0x994B5968,1,dp(a,16)));
            b.setTextColor(on?CYAN:WHITE);
        }
        String[] targets={"Overview","Overview","Graphics","Thermal","Tools"};
        for(int i=1;i<railItems.length;i++){
            boolean on=targets[i].equals(selected); TextView item=railItems[i];
            item.setTextColor(on?CYAN:MUTED);
            item.setBackground(shape(on?0xCC15323A:0x44232D3B,on?CYAN:0x884B5968,1,dp(a,11)));
        }
    }
    private static void cardTitle(Activity a,LinearLayout root,String title,String desc){TextView t=label(a,title,13,WHITE,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(a,7);root.addView(t,p);TextView d=label(a,desc,9,MUTED,false);root.addView(d);}
    private static void infoCard(Activity a,LinearLayout root,String title,String value){LinearLayout c=card(a);root.addView(c,cardLp(a));c.addView(label(a,title,8,CYAN,true));TextView v=label(a,value,11,WHITE,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(a,4);c.addView(v,p);}
    private static void metricCard(Activity a,LinearLayout row,String title,String value){LinearLayout c=card(a);row.addView(c,new LinearLayout.LayoutParams(0,dp(a,64),1));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-1);c.setPadding(dp(a,8),dp(a,6),dp(a,6),dp(a,5));c.addView(label(a,title,8,CYAN,true));TextView v=label(a,value,11,WHITE,true);LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,-2);vp.topMargin=dp(a,5);c.addView(v,vp);}
    private static void optionSwitch(Activity a,LinearLayout root,String title,String desc,String key,boolean def){
        LinearLayout c=card(a);root.addView(c,cardLp(a));LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);c.addView(row);
        LinearLayout tx=new LinearLayout(a);tx.setOrientation(LinearLayout.VERTICAL);row.addView(tx,new LinearLayout.LayoutParams(0,-2,1));
        tx.addView(label(a,title,11,WHITE,true));tx.addView(label(a,desc,8,MUTED,false));
        Switch sw=new Switch(a);sw.setButtonTintList(null);
        boolean initial=a.getSharedPreferences("cl_performance",0).getBoolean(key,def);
        if("vsync".equals(key))initial="true".equals(readOption(a,"enableVsync","false"));
        if("low_particles".equals(key))initial=!"0".equals(readOption(a,"particles","1"));
        sw.setChecked(initial);
        sw.setOnCheckedChangeListener((v,on)->{
            a.getSharedPreferences("cl_performance",0).edit().putBoolean(key,on).apply();
            if("vsync".equals(key))writeOption(a,"enableVsync",on?"true":"false");
            if("low_particles".equals(key))writeOption(a,"particles",on?"2":"0");
        });row.addView(sw);
    }
    private static void optionCard(Activity a,LinearLayout root,String title,String desc,String[] values,String key,String def){
        LinearLayout c=card(a);root.addView(c,cardLp(a));c.addView(label(a,title,11,WHITE,true));c.addView(label(a,desc,8,MUTED,false));
        LinearLayout choices=horizontal(a);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(a,34));p.topMargin=dp(a,6);c.addView(choices,p);
        String selected=a.getSharedPreferences("cl_performance",0).getString(key,def);
        if("render_distance".equals(key))selected=readOption(a,"renderDistance",def);
        if("fps_limit".equals(key)){String fps=readOption(a,"maxFps","260");selected="260".equals(fps)?"Unlimited":fps;}
        if("graphics_quality".equals(key))selected="true".equals(readOption(a,"fancyGraphics","false"))?"Fancy":"Fast";
        for(String value:values){
            Button b=chip(a,value,value.equals(selected));
            b.setOnClickListener(v->{
                a.getSharedPreferences("cl_performance",0).edit().putString(key,value).apply();
                if("render_distance".equals(key))writeOption(a,"renderDistance",value);
                if("fps_limit".equals(key))writeOption(a,"maxFps","Unlimited".equals(value)?"260":value);
                if("graphics_quality".equals(key)){writeOption(a,"fancyGraphics","Fancy".equals(value)?"true":"false");writeOption(a,"graphicsMode","Fancy".equals(value)?"1":"0");}
                for(int i=0;i<choices.getChildCount();i++){Button x=(Button)choices.getChildAt(i);boolean on=x.getText().toString().equals(value);x.setBackground(shape(on?0xFF4B321B:0xFF18202B,on?ORANGE:0xFF344353,1,dp(a,13)));x.setTextColor(on?ORANGE:WHITE);}
            });
            LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(a,32),1);bp.setMargins(dp(a,2),0,dp(a,2),0);choices.addView(b,bp);
        }
    }
    private static File gameDirectory(Activity a){
        try{
            Class<?> profiles=Class.forName("net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles");
            Object profile=profiles.getMethod("getCurrentProfile").invoke(null);
            Class<?> tools=Class.forName("net.kdt.pojavlaunch.Tools");
            Object dir=tools.getMethod("getGameDirPath",profile.getClass()).invoke(null,profile);
            if(dir instanceof File)return (File)dir;
        }catch(Throwable ignored){}
        try{File root=a.getExternalFilesDir(null);if(root!=null)return new File(root,".minecraft");}catch(Throwable ignored){}
        return new File(android.os.Environment.getExternalStorageDirectory(),"games/Amethyst/.minecraft");
    }
    private static String readOption(Activity a,String key,String fallback){
        File f=new File(gameDirectory(a),"options.txt");if(!f.isFile())return fallback;
        BufferedReader r=null;try{r=new BufferedReader(new InputStreamReader(new FileInputStream(f),"UTF-8"));String line,prefix=key+":";while((line=r.readLine())!=null)if(line.startsWith(prefix))return line.substring(prefix.length()).trim();}
        catch(Throwable ignored){}finally{try{if(r!=null)r.close();}catch(Throwable ignored){}}
        return fallback;
    }
    private static void writeOption(Activity a,String key,String value){
        String activityName=a.getClass().getName().toLowerCase(Locale.ROOT);if(activityName.contains("gameactivity")||activityName.contains("mainactivity")){Toast.makeText(a,"Return to the launcher to change Minecraft graphics options.",Toast.LENGTH_SHORT).show();return;}
        File dir=gameDirectory(a),f=new File(dir,"options.txt"),tmp=new File(dir,"options.txt.cltmp");
        BufferedReader r=null;LinkedHashMap<String,String> values=new LinkedHashMap<>();boolean found=false;
        try{
            if(f.isFile()){r=new BufferedReader(new InputStreamReader(new FileInputStream(f),"UTF-8"));String line;while((line=r.readLine())!=null){int ix=line.indexOf(':');if(ix<=0)continue;String k=line.substring(0,ix);if(k.equals(key)){values.put(k,value);found=true;}else values.put(k,line.substring(ix+1));}}
            if(!found)values.put(key,value);
            FileOutputStream out=new FileOutputStream(tmp);StringBuilder data=new StringBuilder();for(Map.Entry<String,String> e:values.entrySet())data.append(e.getKey()).append(':').append(e.getValue()).append('\n');out.write(data.toString().getBytes("UTF-8"));out.flush();out.getFD().sync();out.close();
            if(f.exists()&&!f.delete())throw new java.io.IOException("Cannot replace options.txt");if(!tmp.renameTo(f))throw new java.io.IOException("Cannot commit options.txt");
        }catch(Throwable ignored){try{tmp.delete();}catch(Throwable ignored2){}}finally{try{if(r!=null)r.close();}catch(Throwable ignored){}}
    }
    private static int readLiveFps(){
        try{Class<?> c=Class.forName("net.kdt.pojavlaunch.utils.FpsCounter");Object v=c.getMethod("getFps").invoke(null);return v instanceof Integer?(Integer)v:-1;}catch(Throwable ignored){return -1;}
    }
    private static LinearLayout card(Activity a){LinearLayout c=new LinearLayout(a);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(a,9),dp(a,7),dp(a,9),dp(a,7));c.setBackground(shape(PANEL2,0xFF344353,1,dp(a,11)));return c;}
    private static LinearLayout.LayoutParams cardLp(Activity a){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(a,5);return p;}
    private static LinearLayout horizontal(Activity a){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private static Button chip(Activity a,String s,boolean selected){Button b=new Button(a);b.setText(s);b.setTextSize(8);b.setAllCaps(false);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(a,7),0,dp(a,7),0);b.setTextColor(selected?CYAN:WHITE);b.setBackground(shape(selected?0xFF15323A:0xFF18202B,selected?CYAN:0xFF344353,1,dp(a,15)));return b;}
    private static TextView label(Context c,String s,float size,int color,boolean bold){TextView t=new TextView(c);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.DEFAULT,bold?Typeface.BOLD:Typeface.NORMAL);return t;}
    private static GradientDrawable shape(int color,int stroke,int width,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);d.setStroke(width,stroke);return d;}
    private static int dp(Context c,float v){return (int)(v*c.getResources().getDisplayMetrics().density+0.5f);}
    private static String readRam(Activity a){try{ActivityManager.MemoryInfo i=new ActivityManager.MemoryInfo();((ActivityManager)a.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(i);return String.format(Locale.US,"%.1f / %.1f GB",(i.totalMem-i.availMem)/1073741824.0,i.totalMem/1073741824.0);}catch(Throwable t){return "Unavailable";}}
    private static String readRefresh(Activity a){try{return String.format(Locale.US,"%.0f Hz",((WindowManager)a.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRefreshRate());}catch(Throwable t){return "Unavailable";}}
    private static String readThermal(Activity a){if(Build.VERSION.SDK_INT<29)return "API not supported";try{int s=((PowerManager)a.getSystemService(Context.POWER_SERVICE)).getCurrentThermalStatus();String[] v={"Nominal","Light","Moderate","Severe","Critical","Emergency","Shutdown"};return v[Math.max(0,Math.min(s,v.length-1))];}catch(Throwable t){return "Unavailable";}}
    private static String readBatteryTemp(Activity a){try{Intent i=a.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));if(i==null)return "Unavailable";int t=i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1);return t<0?"Unavailable":String.format(Locale.US,"%.1f °C",t/10.0);}catch(Throwable t){return "Unavailable";}}
}
