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
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.LayerDrawable;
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
    private static final int BG=0xFF141B27, PANEL=0xE51A2431, PANEL2=0xEE1B2635;
    private static final int CYAN=Color.rgb(94,235,225), ORANGE=Color.rgb(255,174,61), WHITE=0xFFF0F5FA, MUTED=0xFF9BA9B8;
    private static final Handler HANDLER=new Handler(Looper.getMainLooper());
    private static final String[] TABS={"Styles","Renderer","Game","Performance","Java","Wallpapers","Launcher"};
    private PerformanceDashboard(){}

    public static void show(final Activity a){
        if(a==null||a.isFinishing()) return;
        try{Class.forName("net.kdt.pojavlaunch.performance.DeviceCapability").getMethod("ensureAsync",Context.class).invoke(null,a);}catch(Throwable ignored){}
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

        final String[] current={"Styles"};
        final TextView[] rightItems=new TextView[4];
        final TextView[] liveFpsValue={null},liveFrameValue={null},liveMedianValue={null},liveThermalValue={null},liveDeviceValue={null},liveRendererValue={null},liveHistoryValue={null},liveAverageValue={null},liveWorstValue={null},liveSampleCountValue={null};
        final FrameHistoryView[] liveGraph={null};
        Runnable[] render=new Runnable[1];
        render[0]=()->{
            body.removeAllViews();
            if("Styles".equals(current[0])){
                cardTitle(a,body,"Welcome to COLD Performance","Aerix-inspired game tuning and device monitor.");
                LinearLayout r1=horizontal(a);body.addView(r1);metricCard(a,r1,"RAM USED",readRam(a));metricCard(a,r1,"DISPLAY",readRefresh(a));
                LinearLayout r2=horizontal(a);body.addView(r2);metricCard(a,r2,"THERMAL",readThermal(a));metricCard(a,r2,"BATTERY",readBatteryTemp(a));
                cardTitle(a,body,"Interface style","Compact translucent cards, cyan toggles and orange selections.");
                LinearLayout styles=horizontal(a);body.addView(styles);
                String panel=prefs.getString("panel_style","Midnight");String[] styleNames={"Midnight","Frost","Aurora"};
                for(String st:styleNames){Button b=chip(a,st,st.equals(panel));b.setOnClickListener(v->{prefs.edit().putString("panel_style",st).apply();applyPanelStyle(page,st);render[0].run();});LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(a,34),1);bp.setMargins(dp(a,2),dp(a,4),dp(a,2),dp(a,3));styles.addView(b,bp);}
                applyPanelStyle(page,panel);
                infoCard(a,body,"WALLPAPER","Choose the Wallpapers tab to change the background.");
            }else if("Renderer".equals(current[0])){
                cardTitle(a,body,"Renderer & GPU","Device information and renderer availability.");
                infoCard(a,body,"ACTIVE RENDERER",readStaticString("net.kdt.pojavlaunch.Tools","LOCAL_RENDERER","Not reported"));
                infoCard(a,body,"GPU / DRIVER",readDeviceField("gpuRenderer","Not reported"));
                infoCard(a,body,"GPU VENDOR",readDeviceField("gpuVendor","Not reported"));
                infoCard(a,body,"SOC / CHIPSET",readDeviceField("socModel",Build.HARDWARE));
                infoCard(a,body,"AVAILABLE RENDERERS",readDeviceField("availableRenderers","Use the launcher's renderer selector."));
                cardTitle(a,body,"MobileGlues driver options","Only affects MobileGlues renderer. Leave options off unless you know your driver supports them.");
                optionSwitch(a,body,"OpenGL 4.3 extensions","Expose supported GL 4.3 extensions.","mg_renderer_setting_gl43exts",false);
                optionSwitch(a,body,"Compute shader extension","Enable MobileGlues compute shader extension.","mg_renderer_computeShaderext",false);
                optionSwitch(a,body,"Timer query extension","Enable GPU timer query extension.","mg_renderer_setting_timerQueryExt",false);
                optionSwitch(a,body,"Direct state access","Enable DSA extension support.","mg_renderer_dsaExt",false);
                optionSwitch(a,body,"ANGLE depth clear fix","Use the MobileGlues ANGLE depth clear fix.","mg_renderer_setting_angleDepthClearFixMode",false);
                infoCard(a,body,"NOTE","Renderer selection itself remains in the launcher's supported renderer selector.");
            }else if("Game".equals(current[0])){
                cardTitle(a,body,"Minecraft graphics","Changes go to the selected profile options.txt. Close Minecraft before editing.");
                optionCard(a,body,"Render distance","Lower values reduce world rendering work.",new String[]{"4","6","8","10","12","16"},"render_distance","8");
                optionCard(a,body,"Simulation distance","Lower values reduce nearby entity and world simulation work.",new String[]{"4","6","8","10","12"},"simulation_distance","6");
                optionCard(a,body,"Mipmap levels","Lower levels can reduce texture sampling cost.",new String[]{"0","2","4","8","16"},"mipmap_levels","4");
                optionCard(a,body,"FPS limit","260 is Minecraft's unlimited setting.",new String[]{"30","45","60","90","120","Unlimited"},"fps_limit","60");
                optionCard(a,body,"Graphics quality","Fast can reduce visual load.",new String[]{"Fast","Fancy"},"graphics_quality","Fast");
                optionSwitch(a,body,"V-Sync","Use Minecraft's own frame pacing option.","vsync",false);
                optionSwitch(a,body,"Clouds","Disable clouds to reduce some world rendering work.","clouds",true);
                optionSwitch(a,body,"Entity shadows","Disable entity shadows to reduce visual work.","entity_shadows",true);
                optionSwitch(a,body,"Smooth lighting","Toggle ambient occlusion in supported Minecraft versions.","smooth_lighting",true);
                optionCard(a,body,"Particles","Choose the particle level.",new String[]{"Minimal","Decreased","All"},"particles_level","All");
                cardTitle(a,body,"Quick optimization presets","Applies supported Minecraft options to the selected profile. Close the game first.");
                LinearLayout presets=horizontal(a);body.addView(presets);
                addPresetButton(a,presets,"Battery Saver",new String[]{"renderDistance","simulationDistance","mipmapLevels","graphicsMode","fancyGraphics","particles","clouds","entityShadows"},new String[]{"4","4","0","fast","false","2","false","false"});
                addPresetButton(a,presets,"Balanced",new String[]{"renderDistance","simulationDistance","mipmapLevels","graphicsMode","fancyGraphics","particles","clouds","entityShadows"},new String[]{"8","6","2","fast","false","1","false","false"});
                addPresetButton(a,presets,"FPS Focus",new String[]{"renderDistance","simulationDistance","mipmapLevels","graphicsMode","fancyGraphics","particles","clouds","entityShadows"},new String[]{"6","4","0","fast","false","2","false","false"});
                cardTitle(a,body,"Advanced adaptive tuning","Chooses a conservative profile from available RAM, Android battery saver and live thermal status. Applies before the next launch.");
                LinearLayout adaptive=horizontal(a);body.addView(adaptive);
                Button autoTune=chip(a,"SMART AUTO-TUNE",true);
                LinearLayout.LayoutParams autoLp=new LinearLayout.LayoutParams(0,dp(a,38),1);autoLp.setMargins(dp(a,2),dp(a,4),dp(a,2),dp(a,4));adaptive.addView(autoTune,autoLp);
                autoTune.setOnClickListener(v->applySmartTune(a));
                Button balancedTune=chip(a,"BALANCED RESET",false);
                LinearLayout.LayoutParams resetLp=new LinearLayout.LayoutParams(0,dp(a,38),1);resetLp.setMargins(dp(a,2),dp(a,4),dp(a,2),dp(a,4));adaptive.addView(balancedTune,resetLp);
                balancedTune.setOnClickListener(v->applyBalancedTune(a));
                cardTitle(a,body,"RAM-specific smooth profiles","Choose the closest device RAM profile. Settings apply on the next game launch.");
                LinearLayout ramProfiles=horizontal(a);body.addView(ramProfiles);
                Button fourGb=chip(a,"4 GB · SMOOTH",false);
                LinearLayout.LayoutParams ramLp1=new LinearLayout.LayoutParams(0,dp(a,38),1);ramLp1.setMargins(dp(a,2),dp(a,4),dp(a,2),dp(a,4));ramProfiles.addView(fourGb,ramLp1);
                fourGb.setOnClickListener(v->applyRamTune(a,false));
                Button sixGb=chip(a,"6 GB · SMOOTH+",true);
                LinearLayout.LayoutParams ramLp2=new LinearLayout.LayoutParams(0,dp(a,38),1);ramLp2.setMargins(dp(a,2),dp(a,4),dp(a,2),dp(a,4));ramProfiles.addView(sixGb,ramLp2);
                sixGb.setOnClickListener(v->applyRamTune(a,true));
                infoCard(a,body,"ADAPTIVE TUNING","No CPU/GPU overclock or hidden system changes. Graphics and render scale are saved for the next game launch.");
                rangeCard(a,body,"Dynamic resolution","Launcher render scale; lower scale reduces pixel workload. Applies to the next game launch.",50,100,5,"resolutionRatio",100,"cslauncher_settings");
            }else if("Performance".equals(current[0])){
                cardTitle(a,body,"Performance profile","Applied by the launcher when the next Minecraft session starts.");
                LinearLayout modes=horizontal(a);body.addView(modes);
                String mode=prefs.getString("perfMode","normal");String[] names={"Balanced","Performance","Maximum"};String[] keys={"normal","performance","maximum"};
                for(int i=0;i<names.length;i++){final String k=keys[i];Button b=chip(a,names[i],k.equals(mode));b.setOnClickListener(v->{prefs.edit().putString("perfMode",k).apply();a.getSharedPreferences("cslauncher_settings",Context.MODE_PRIVATE).edit().putString("perfMode",k).apply();render[0].run();});LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(a,38),1);bp.setMargins(dp(a,2),dp(a,5),dp(a,2),dp(a,3));modes.addView(b,bp);}
                infoCard(a,body,"CURRENT PROFILE",mode.toUpperCase(Locale.ROOT));
                int fps=readLiveFps();
                liveFpsValue[0]=infoValueCard(a,body,"LIVE FPS",fps>0?fps+" FPS":"Waiting for live Minecraft renderer data.");
                liveFrameValue[0]=infoValueCard(a,body,"CURRENT FRAME TIME",fps>0?String.format(Locale.US,"%.1f ms",1000f/fps):"Unavailable until Minecraft is rendering.");
                liveMedianValue[0]=infoValueCard(a,body,"LIVE SESSION MEDIAN",readLiveMedianFps(a));
                liveAverageValue[0]=infoValueCard(a,body,"AVERAGE FPS",readLiveMetric("liveAverageFps","Waiting for samples…"));
                liveWorstValue[0]=infoValueCard(a,body,"LOWEST 1-SECOND WINDOW",readLiveMetric("liveWorstSecondFps","Not enough samples yet."));
                liveSampleCountValue[0]=infoValueCard(a,body,"SAMPLE COUNT","0 one-second windows");
                cardTitle(a,body,"Live frame-rate history","Real swap-boundary samples, one sample per second. This is not a frame-by-frame 1% low graph.");
                liveGraph[0]=new FrameHistoryView(a);
                LinearLayout graphCard=card(a);body.addView(graphCard,cardLp(a));graphCard.addView(liveGraph[0],new LinearLayout.LayoutParams(-1,dp(a,104)));
                liveThermalValue[0]=infoValueCard(a,body,"THERMAL",readThermalGovernor(a));
                infoCard(a,body,"DEVICE POLICY",readPolicyDescription(a));
                liveDeviceValue[0]=infoValueCard(a,body,"DEVICE CAPABILITIES",readDeviceProfile());
                liveRendererValue[0]=infoValueCard(a,body,"RENDERER RECOMMENDATION",readRendererRecommendation(a));
                liveHistoryValue[0]=infoValueCard(a,body,"PREVIOUS SESSION RESULTS",readRecentSessions(a,mode));
                infoCard(a,body,"SAFETY","No root access or CPU/GPU overclock. Performance requests are limited by Android and thermal protection.");
            }else if("Java".equals(current[0])){
                cardTitle(a,body,"Java runtime & memory","Memory allocation is saved to launcher settings.");
                int allocation=a.getSharedPreferences("cslauncher_settings",Context.MODE_PRIVATE).getInt("allocation",1024);
                optionCard(a,body,"RAM allocation","Choose the Java heap for the next launch.",new String[]{"512","768","1024","1536","2048","3072"},"java_ram",String.valueOf(allocation));
                infoCard(a,body,"CURRENT ALLOCATION",allocation+" MB");
                infoCard(a,body,"JAVA RUNTIME",readStaticString("net.kdt.pojavlaunch.prefs.LauncherPreferences","PREF_DEFAULT_RUNTIME","Use the selected runtime in launcher settings."));
                infoCard(a,body,"JAVA POLICY",readJvmPolicy(a));
                infoCard(a,body,"JAVA ARGUMENTS","Custom JVM arguments remain in the existing Java settings screen. Unverified experimental flags stay off.");
            }else if("Wallpapers".equals(current[0])){
                cardTitle(a,body,"Game wallpapers","Select a built-in Minecraft background.");
                String[] names={"bg_hero_minecraft","bg_plantmc_banner","cs_client_hero","img_crafting_table_large","none"};
                String[] labels={"Minecraft world","PlantMC banner","Client artwork","Crafting table","No wallpaper"};
                for(int i=0;i<names.length;i++){final String w=names[i];Button b=chip(a,labels[i],w.equals(prefs.getString("wallpaper","bg_hero_minecraft")));b.setOnClickListener(v->{prefs.edit().putString("wallpaper",w).apply();applyWallpaper(a,page,w);render[0].run();});LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(a,36));bp.topMargin=dp(a,5);body.addView(b,bp);}
                infoCard(a,body,"PREVIEW","Background sits behind the translucent cards.");
            }else if("Launcher".equals(current[0])){
                cardTitle(a,body,"Launcher settings","These switches use existing launcher preference keys.");
                optionSwitch(a,body,"Java sandbox","Use the launcher's Java sandbox preference.","java_sandbox",true);
                optionSwitch(a,body,"Alternate surface","Use the launcher's alternate surface preference.","alternate_surface",true);
                optionSwitch(a,body,"Force English","Use English for launcher UI where supported.","force_english",false);
                optionSwitch(a,body,"Verify downloads","Verify downloaded files when supported.","verifyManifest",true);
                infoCard(a,body,"PROFILE SETTINGS","Java path, renderer and game directory stay in the existing profile editor.");
                cardTitle(a,body,"Crash diagnostics","Local-only scan of Minecraft crash reports and the latest log. Nothing is uploaded.");
                infoCard(a,body,"LATEST CRASH REPORT",readCrashDiagnostics(a));
                infoCard(a,body,"LATEST LOG ERRORS",readRecentLogErrors(a));
                Button refresh=chip(a,"Refresh diagnostics",true);LinearLayout.LayoutParams refreshLp=new LinearLayout.LayoutParams(-1,dp(a,36));refreshLp.topMargin=dp(a,6);body.addView(refresh,refreshLp);refresh.setOnClickListener(v->render[0].run());
            }
        };
        for(String tab:TABS){Button b=chip(a,tab,tab.equals(current[0]));b.setOnClickListener(v->{current[0]=tab;updateNavigation(tabs,railItems,rightItems,tab,a);render[0].run();});LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-2,dp(a,36));bp.rightMargin=dp(a,6);tabs.addView(b,bp);}
        final String[] railTargets={"Styles","Renderer","Game","Performance","Java"};
        for(int i=0;i<railItems.length;i++){final String target=railTargets[i];railItems[i].setOnClickListener(v->{current[0]=target;updateNavigation(tabs,railItems,rightItems,target,a);render[0].run();});}
        String[] rightIcons={"☕","▧","⚙","♨"};
        for(int i=0;i<rightIcons.length;i++){TextView item=label(a,rightIcons[i],18,MUTED,true);item.setGravity(Gravity.CENTER);item.setBackground(shape(0x44232D3B,0x884B5968,1,dp(a,11)));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(a,40),dp(a,40));ip.bottomMargin=dp(a,10);rightRail.addView(item,ip);rightItems[i]=item;}
        final String[] rightTargets={"Java","Wallpapers","Launcher","Performance"};
        for(int i=0;i<rightItems.length;i++){final String target=rightTargets[i];rightItems[i].setOnClickListener(v->{current[0]=target;updateNavigation(tabs,railItems,rightItems,target,a);render[0].run();});}
        updateNavigation(tabs,railItems,rightItems,current[0],a);
        render[0].run();
        final AlertDialog dialog=new AlertDialog.Builder(a).create();
        dialog.setView(page,0,0,0,0);
        close.setOnClickListener(v->dialog.dismiss());
        dialog.setOnShowListener(d->{Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);WindowManager.LayoutParams at=w.getAttributes();at.dimAmount=0.22f;w.setAttributes(at);}});
        dialog.setOnDismissListener(d->HANDLER.removeCallbacksAndMessages(dialog));
        dialog.show();
        final Runnable updater=new Runnable(){public void run(){
            if(!dialog.isShowing()||a.isFinishing())return;
            if("Performance".equals(current[0])){
                int fps=readLiveFps();
                if(liveFpsValue[0]!=null)liveFpsValue[0].setText(fps>0?fps+" FPS":"Waiting for live Minecraft renderer data.");
                if(liveFrameValue[0]!=null)liveFrameValue[0].setText(fps>0?String.format(Locale.US,"%.1f ms",1000f/fps):"Unavailable until Minecraft is rendering.");
                if(liveMedianValue[0]!=null)liveMedianValue[0].setText(readLiveMedianFps(a));
                if(liveAverageValue[0]!=null)liveAverageValue[0].setText(readLiveMetric("liveAverageFps","Waiting for samples…"));
                if(liveWorstValue[0]!=null)liveWorstValue[0].setText(readLiveMetric("liveWorstSecondFps","Not enough samples yet."));
                int[] samples=readLiveSamples();
                if(liveSampleCountValue[0]!=null)liveSampleCountValue[0].setText(samples.length+" one-second windows");
                if(liveGraph[0]!=null)liveGraph[0].setSamples(samples);
                if(liveThermalValue[0]!=null)liveThermalValue[0].setText(readThermalGovernor(a));
                if(liveDeviceValue[0]!=null)liveDeviceValue[0].setText(readDeviceProfile());
                if(liveRendererValue[0]!=null)liveRendererValue[0].setText(readRendererRecommendation(a));
                if(liveHistoryValue[0]!=null)liveHistoryValue[0].setText(readRecentSessions(a,prefs.getString("perfMode","normal")));
            }
            HANDLER.postAtTime(this,dialog,android.os.SystemClock.uptimeMillis()+1000);
        }};
        HANDLER.postAtTime(updater,dialog,android.os.SystemClock.uptimeMillis()+1500);
    }

    private static void updateNavigation(LinearLayout tabs,TextView[] railItems,TextView[] rightItems,String selected,Activity a){
        for(int i=0;i<tabs.getChildCount();i++){
            Button b=(Button)tabs.getChildAt(i); boolean on=b.getText().toString().equals(selected);
            b.setBackground(shape(on?0xCC15323A:0x77232D3B,on?CYAN:0x994B5968,1,dp(a,16)));
            b.setTextColor(on?CYAN:WHITE);
        }
        String[] targets={"Styles","Renderer","Game","Performance","Java"};
        for(int i=0;i<railItems.length;i++){
            boolean on=targets[i].equals(selected); TextView item=railItems[i];
            item.setTextColor(on?CYAN:MUTED);
            item.setBackground(shape(on?0xCC15323A:0x44232D3B,on?CYAN:0x884B5968,1,dp(a,11)));
        }
        String[] rightTargets={"Java","Wallpapers","Launcher","Performance"};
        for(int i=0;i<rightItems.length;i++){
            boolean on=rightTargets[i].equals(selected);TextView item=rightItems[i];
            item.setTextColor(on?CYAN:MUTED);
            item.setBackground(shape(on?0xCC15323A:0x44232D3B,on?CYAN:0x884B5968,1,dp(a,11)));
        }
    }
    private static void cardTitle(Activity a,LinearLayout root,String title,String desc){TextView t=label(a,title,13,WHITE,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(a,7);root.addView(t,p);TextView d=label(a,desc,9,MUTED,false);root.addView(d);}
    private static void infoCard(Activity a,LinearLayout root,String title,String value){infoValueCard(a,root,title,value);}
    private static TextView infoValueCard(Activity a,LinearLayout root,String title,String value){LinearLayout c=card(a);root.addView(c,cardLp(a));c.addView(label(a,title,8,CYAN,true));TextView v=label(a,value,11,WHITE,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(a,4);c.addView(v,p);return v;}
    private static String readThermalGovernor(Activity a){try{Class<?> c=Class.forName("net.kdt.pojavlaunch.performance.ThermalGovernor");Object v=c.getMethod("describe",Context.class).invoke(null,a);return String.valueOf(v);}catch(Throwable ignored){return readThermal(a);}}
    private static void metricCard(Activity a,LinearLayout row,String title,String value){LinearLayout c=card(a);row.addView(c,new LinearLayout.LayoutParams(0,dp(a,64),1));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-1);c.setPadding(dp(a,8),dp(a,6),dp(a,6),dp(a,5));c.addView(label(a,title,8,CYAN,true));TextView v=label(a,value,11,WHITE,true);LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,-2);vp.topMargin=dp(a,5);c.addView(v,vp);}
    private static void optionSwitch(Activity a,LinearLayout root,String title,String desc,String key,boolean def){
        LinearLayout c=card(a);root.addView(c,cardLp(a));LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);c.addView(row);
        LinearLayout tx=new LinearLayout(a);tx.setOrientation(LinearLayout.VERTICAL);row.addView(tx,new LinearLayout.LayoutParams(0,-2,1));
        tx.addView(label(a,title,11,WHITE,true));tx.addView(label(a,desc,8,MUTED,false));
        Switch sw=new Switch(a);sw.setButtonTintList(null);
        boolean initial=a.getSharedPreferences("cl_performance",0).getBoolean(key,def);
        if("vsync".equals(key))initial="true".equals(readOption(a,"vsync","false"));
        if("clouds".equals(key))initial="true".equals(readOption(a,"clouds","true"));
        if("entity_shadows".equals(key))initial="true".equals(readOption(a,"entityShadows","true"));
        if("smooth_lighting".equals(key))initial=!"false".equalsIgnoreCase(readOption(a,"ao","true"))&&!"0".equals(readOption(a,"ao","true"));
        if("low_particles".equals(key))initial=!"0".equals(readOption(a,"particles","1"));
        if("java_sandbox".equals(key)||"alternate_surface".equals(key)||"force_english".equals(key)||"verifyManifest".equals(key)||key.startsWith("mg_renderer_"))initial=a.getSharedPreferences("cslauncher_settings",Context.MODE_PRIVATE).getBoolean(key,def);
        sw.setChecked(initial);
        sw.setOnCheckedChangeListener((v,on)->{
            a.getSharedPreferences("cl_performance",0).edit().putBoolean(key,on).apply();
            if("vsync".equals(key))writeOption(a,"vsync",on?"true":"false");
            if("clouds".equals(key))writeOption(a,"clouds",on?"true":"false");
            if("entity_shadows".equals(key))writeOption(a,"entityShadows",on?"true":"false");
            if("smooth_lighting".equals(key))writeOption(a,"ao",on?"true":"false");
            if("low_particles".equals(key))writeOption(a,"particles",on?"2":"0");
            if("java_sandbox".equals(key)||"alternate_surface".equals(key)||"force_english".equals(key)||"verifyManifest".equals(key)||key.startsWith("mg_renderer_")){a.getSharedPreferences("cslauncher_settings",Context.MODE_PRIVATE).edit().putBoolean(key,on).apply();if(key.startsWith("mg_renderer_"))writeRendererConfig();}
        });row.addView(sw);
    }
    private static void optionCard(Activity a,LinearLayout root,String title,String desc,String[] values,String key,String def){
        LinearLayout c=card(a);root.addView(c,cardLp(a));c.addView(label(a,title,11,WHITE,true));c.addView(label(a,desc,8,MUTED,false));
        LinearLayout choices=horizontal(a);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(a,34));p.topMargin=dp(a,6);c.addView(choices,p);
        String selected=a.getSharedPreferences("cl_performance",0).getString(key,def);
        if("render_distance".equals(key))selected=readOption(a,"renderDistance",def);
        if("simulation_distance".equals(key))selected=readOption(a,"simulationDistance",def);
        if("mipmap_levels".equals(key))selected=readOption(a,"mipmapLevels",def);
        if("fps_limit".equals(key)){String fps=readOption(a,"maxFps","260");selected="260".equals(fps)?"Unlimited":fps;}
        if("graphics_quality".equals(key)){String g=readOption(a,"graphicsMode","fast");selected=("fancy".equalsIgnoreCase(g)||"fabulous".equalsIgnoreCase(g)||"true".equalsIgnoreCase(readOption(a,"fancyGraphics","false")))?"Fancy":"Fast";}
        if("particles_level".equals(key)){String particleValue=readOption(a,"particles","0");selected=("minimal".equalsIgnoreCase(particleValue)||"2".equals(particleValue))?"Minimal":(("decreased".equalsIgnoreCase(particleValue)||"1".equals(particleValue))?"Decreased":"All");}
        if("java_ram".equals(key))selected=String.valueOf(a.getSharedPreferences("cslauncher_settings",Context.MODE_PRIVATE).getInt("allocation",1024));
        for(String value:values){
            Button b=chip(a,value,value.equals(selected));
            if(value.equals(selected)){b.setBackground(shape(0xFF4B321B,ORANGE,1,dp(a,13)));b.setTextColor(ORANGE);}
            b.setOnClickListener(v->{
                a.getSharedPreferences("cl_performance",0).edit().putString(key,value).apply();
                if("render_distance".equals(key))writeOption(a,"renderDistance",value);
                if("simulation_distance".equals(key))writeOption(a,"simulationDistance",value);
                if("mipmap_levels".equals(key))writeOption(a,"mipmapLevels",value);
                if("fps_limit".equals(key))writeOption(a,"maxFps","Unlimited".equals(value)?"260":value);
                if("particles_level".equals(key))writeOption(a,"particles","Minimal".equals(value)?"2":("Decreased".equals(value)?"1":"0"));
                if("java_ram".equals(key)){try{int mb=Integer.parseInt(value);a.getSharedPreferences("cslauncher_settings",Context.MODE_PRIVATE).edit().putInt("allocation",mb).apply();Class.forName("net.kdt.pojavlaunch.prefs.LauncherPreferences").getField("PREF_RAM_ALLOCATION").setInt(null,mb);}catch(Throwable ignored){}}
                if("graphics_quality".equals(key)){writeOption(a,"fancyGraphics","Fancy".equals(value)?"true":"false");writeOption(a,"graphicsMode","Fancy".equals(value)?"fancy":"fast");}
                for(int i=0;i<choices.getChildCount();i++){Button x=(Button)choices.getChildAt(i);boolean on=x.getText().toString().equals(value);x.setBackground(shape(on?0xFF4B321B:0xFF18202B,on?ORANGE:0xFF344353,1,dp(a,13)));x.setTextColor(on?ORANGE:WHITE);}
            });
            LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(a,32),1);bp.setMargins(dp(a,2),0,dp(a,2),0);choices.addView(b,bp);
        }
    }
    private static void applySmartTune(Activity a){
        long totalMb=0L;
        try{ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();((ActivityManager)a.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(info);totalMb=info.totalMem/1048576L;}catch(Throwable ignored){}
        boolean saver=false,hot=false;
        try{saver=((PowerManager)a.getSystemService(Context.POWER_SERVICE)).isPowerSaveMode();}catch(Throwable ignored){}
        if(Build.VERSION.SDK_INT>=29){try{int status=((PowerManager)a.getSystemService(Context.POWER_SERVICE)).getCurrentThermalStatus();hot=status>=3;}catch(Throwable ignored){}}
        String[] keys={"renderDistance","simulationDistance","mipmapLevels","graphicsMode","fancyGraphics","particles","clouds","entityShadows","maxFps"};
        String[] values;int scale;String profile;
        if(totalMb>0L&&totalMb<=4096L||saver||hot){
            values=new String[]{"4","4","0","fast","false","2","false","false","60"};scale=70;profile="Conservative";
        }else if(totalMb>0L&&totalMb<=6144L){
            values=new String[]{"6","4","2","fast","false","1","false","false","60"};scale=85;profile="FPS Focus";
        }else{
            values=new String[]{"8","6","4","fast","false","1","false","false","90"};scale=100;profile="Balanced";
        }
        LinkedHashMap<String,String> changes=new LinkedHashMap<>();for(int i=0;i<keys.length;i++)changes.put(keys[i],values[i]);
        writeOptions(a,changes);
        saveRenderScale(a,scale);
        Toast.makeText(a,"Smart Auto-Tune: "+profile+" · "+scale+"% render scale · saved for next launch",Toast.LENGTH_LONG).show();
    }
    private static void applyRamTune(Activity a,boolean sixGb){
        int refresh=60;
        try{float hz=a.getWindowManager().getDefaultDisplay().getRefreshRate();if(hz>=50f)refresh=Math.min(120,Math.round(hz));}catch(Throwable ignored){}
        int fps=sixGb?Math.min(90,refresh):Math.min(60,refresh);
        String[] keys={"renderDistance","simulationDistance","mipmapLevels","graphicsMode","fancyGraphics","particles","clouds","entityShadows","maxFps","enableVsync"};
        String[] values=sixGb
            ?new String[]{"6","4","2","fast","false","1","false","false",String.valueOf(fps),"false"}
            :new String[]{"4","4","0","fast","false","2","false","false",String.valueOf(fps),"false"};
        LinkedHashMap<String,String> changes=new LinkedHashMap<>();for(int i=0;i<keys.length;i++)changes.put(keys[i],values[i]);
        writeOptions(a,changes);int scale=sixGb?85:70;saveRenderScale(a,scale);
        Toast.makeText(a,(sixGb?"6 GB Smooth+":"4 GB Smooth")+" profile saved · "+fps+" FPS cap · "+scale+"% render scale · next launch",Toast.LENGTH_LONG).show();
    }
    private static void applyBalancedTune(Activity a){
        LinkedHashMap<String,String> changes=new LinkedHashMap<>();
        changes.put("renderDistance","8");changes.put("simulationDistance","6");changes.put("mipmapLevels","2");
        changes.put("graphicsMode","fast");changes.put("fancyGraphics","false");changes.put("particles","1");
        changes.put("clouds","false");changes.put("entityShadows","false");changes.put("maxFps","90");
        writeOptions(a,changes);saveRenderScale(a,100);
        Toast.makeText(a,"Balanced settings restored for next launch.",Toast.LENGTH_SHORT).show();
    }
    private static void saveRenderScale(Activity a,int scale){
        a.getSharedPreferences("cslauncher_settings",Context.MODE_PRIVATE).edit().putInt("resolutionRatio",scale).apply();
        try{Class.forName("net.kdt.pojavlaunch.prefs.LauncherPreferences").getField("PREF_SCALE_FACTOR").setFloat(null,scale/100f);}catch(Throwable ignored){}
    }
    private static void addPresetButton(Activity a,LinearLayout row,String name,String[] keys,String[] values){
        Button b=chip(a,name,false);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(a,34),1);lp.setMargins(dp(a,2),dp(a,4),dp(a,2),dp(a,4));row.addView(b,lp);
        b.setOnClickListener(v->{LinkedHashMap<String,String> changes=new LinkedHashMap<>();for(int i=0;i<keys.length;i++)changes.put(keys[i],values[i]);writeOptions(a,changes);Toast.makeText(a,name+" preset saved for next launch",Toast.LENGTH_SHORT).show();});
    }
    private static void writeOptions(Activity a,Map<String,String> changes){
        String activityName=a.getClass().getName().toLowerCase(Locale.ROOT);
        if(activityName.contains("gameactivity")){Toast.makeText(a,"Close Minecraft before changing graphics options.",Toast.LENGTH_SHORT).show();return;}
        File dir=gameDirectory(a),f=new File(dir,"options.txt"),tmp=new File(dir,"options.txt.cltmp");BufferedReader r=null;
        try{
            if(!dir.exists()&&!dir.mkdirs())throw new java.io.IOException("Game directory unavailable");
            ArrayList<String> output=new ArrayList<>();HashSet<String> written=new HashSet<>();
            if(f.isFile()){
                r=new BufferedReader(new InputStreamReader(new FileInputStream(f),"UTF-8"));String line;
                while((line=r.readLine())!=null){
                    int ix=line.indexOf(':');
                    if(ix<=0){output.add(line);continue;}
                    String key=line.substring(0,ix);
                    if(changes.containsKey(key)){if(written.add(key))output.add(key+":"+changes.get(key));}
                    else output.add(line);
                }
            }
            for(Map.Entry<String,String> e:changes.entrySet())if(written.add(e.getKey()))output.add(e.getKey()+":"+e.getValue());
            FileOutputStream out=new FileOutputStream(tmp);StringBuilder data=new StringBuilder();
            for(String line:output)data.append(line).append('\n');
            out.write(data.toString().getBytes("UTF-8"));out.flush();out.getFD().sync();out.close();
            if(f.exists()&&!f.delete())throw new java.io.IOException("Cannot replace options.txt");
            if(!tmp.renameTo(f))throw new java.io.IOException("Cannot commit options.txt");
        }catch(Throwable t){try{tmp.delete();}catch(Throwable ignored){}Toast.makeText(a,"Could not save game options: "+t.getClass().getSimpleName(),Toast.LENGTH_SHORT).show();}
        finally{try{if(r!=null)r.close();}catch(Throwable ignored){}}
    }

    private static String readCrashDiagnostics(Activity a){
        File dir=new File(gameDirectory(a),"crash-reports");
        File[] files=dir.listFiles((d,n)->n!=null&&n.endsWith(".txt"));
        if(files==null||files.length==0)return "No crash report found in this game profile.";
        Arrays.sort(files,(x,y)->Long.compare(y.lastModified(),x.lastModified()));
        File latest=files[0];String title=latest.getName();String first="";
        BufferedReader r=null;
        try{r=new BufferedReader(new InputStreamReader(new FileInputStream(latest),"UTF-8"));String line;int count=0;while((line=r.readLine())!=null&&count++<120){String t=line.trim();if(t.startsWith("Description:")||t.startsWith("Exception")||t.startsWith("---- Minecraft Crash Report")){first=t;if(t.length()>180)first=t.substring(0,180);if(!first.isEmpty())break;}}}
        catch(Throwable ignored){}finally{try{if(r!=null)r.close();}catch(Throwable ignored){}}
        return title+(first.isEmpty()?"":"\\n"+first);
    }
    private static String readRecentLogErrors(Activity a){
        File log=new File(new File(gameDirectory(a),"logs"),"latest.log");
        if(!log.isFile())return "No latest.log found for this profile.";
        ArrayList<String> hits=new ArrayList<>();BufferedReader r=null;
        try{r=new BufferedReader(new InputStreamReader(new FileInputStream(log),"UTF-8"));String line;while((line=r.readLine())!=null){String lower=line.toLowerCase(Locale.ROOT);if(lower.contains("[error]")||lower.contains(" exception")||lower.contains("failed to")){hits.add(line.trim());if(hits.size()>5)hits.remove(0);}}}
        catch(Throwable ignored){}finally{try{if(r!=null)r.close();}catch(Throwable ignored){}}
        if(hits.isEmpty())return "No obvious ERROR / Exception / failed-to lines found in latest.log.";
        StringBuilder out=new StringBuilder();for(String hit:hits){if(out.length()>0)out.append("\n");String safe=hit.length()>220?hit.substring(0,220):hit;out.append(safe);}return out.toString();
    }

    private static int[] readLiveSamples(){
        try{Object v=Class.forName("net.kdt.pojavlaunch.performance.FrameSampleCollector").getMethod("liveSamplesCopy").invoke(null);return v instanceof int[]?(int[])v:new int[0];}
        catch(Throwable ignored){return new int[0];}
    }
    private static String readLiveMetric(String method,String fallback){
        try{Object v=Class.forName("net.kdt.pojavlaunch.performance.FrameSampleCollector").getMethod(method).invoke(null);int n=v instanceof Integer?(Integer)v:-1;return n>0?n+" FPS":fallback;}
        catch(Throwable ignored){return fallback;}
    }
    private static final class FrameHistoryView extends View{
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private int[] samples=new int[0];
        FrameHistoryView(Context context){super(context);setMinimumHeight(dp(context,96));}
        void setSamples(int[] values){samples=values==null?new int[0]:values.clone();invalidate();}
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
            paint.setStrokeWidth(dp(getContext(),1));paint.setColor(0x553B5365);
            for(int i=1;i<=3;i++){float y=h*i/4f;canvas.drawLine(0,y,w,y,paint);}
            if(samples.length<2){paint.setColor(MUTED);paint.setTextSize(dp(getContext(),10));canvas.drawText("Waiting for real frame samples…",dp(getContext(),8),h/2f,paint);return;}
            int max=1;for(int v:samples)if(v>max)max=v;
            float left=dp(getContext(),5),right=w-dp(getContext(),5),top=dp(getContext(),8),bottom=h-dp(getContext(),8);
            paint.setColor(CYAN);paint.setStrokeWidth(dp(getContext(),2));paint.setStyle(Paint.Style.STROKE);
            float step=(right-left)/(samples.length-1);
            for(int i=1;i<samples.length;i++){
                float x1=left+(i-1)*step,x2=left+i*step;
                float y1=bottom-(Math.min(samples[i-1],max)/(float)max)*(bottom-top);
                float y2=bottom-(Math.min(samples[i],max)/(float)max)*(bottom-top);
                canvas.drawLine(x1,y1,x2,y2,paint);
            }
            paint.setStyle(Paint.Style.FILL);
        }
    }
    private static String readLiveMedianFps(Activity a){try{Class<?> c=Class.forName("net.kdt.pojavlaunch.performance.FrameSampleCollector");Object v=c.getMethod("liveMedianFps").invoke(null);int fps=v instanceof Integer?(Integer)v:-1;return fps>0?fps+" FPS median (live session)":"Collecting real frame samples…";}catch(Throwable ignored){return "Live sample unavailable until Minecraft starts rendering.";}}
    private static String readRecentSessions(Activity a,String mode){try{Class<?> c=Class.forName("net.kdt.pojavlaunch.performance.SessionStats");String renderer=readStaticString("net.kdt.pojavlaunch.Tools","LOCAL_RENDERER","");Object v=c.getMethod("describeRecent",Context.class,String.class,String.class).invoke(null,a,renderer,mode);String value=String.valueOf(v);return value.isEmpty()?"No completed 30-second session recorded yet.":value;}catch(Throwable ignored){return "Session history unavailable in this build.";}}
    private static String readRendererRecommendation(Activity a){try{Class<?> d=Class.forName("net.kdt.pojavlaunch.performance.DeviceCapability");Object cap=d.getMethod("current").invoke(null);Class<?> r=Class.forName("net.kdt.pojavlaunch.performance.RendererPolicy");return String.valueOf(r.getMethod("recommendationText",Context.class,d).invoke(null,a,cap));}catch(Throwable ignored){return "No device-specific renderer recommendation available yet.";}}
    private static String readDeviceProfile(){try{Class<?> d=Class.forName("net.kdt.pojavlaunch.performance.DeviceCapability");Object cap=d.getMethod("current").invoke(null);return String.valueOf(d.getMethod("describe").invoke(cap));}catch(Throwable ignored){return "Device profile unavailable.";}}
    private static String readJvmPolicy(Activity a){try{Class<?> p=Class.forName("net.kdt.pojavlaunch.performance.PerformancePolicy");Object policy=p.getMethod("current").invoke(null);if(policy==null)return "Policy is resolved when Minecraft starts.";Class<?> j=Class.forName("net.kdt.pojavlaunch.performance.JvmPolicy");Object flags=j.getMethod("flagsFor",p).invoke(null,policy);return "Resolved JVM arguments: "+String.valueOf(flags);}catch(Throwable ignored){return "JVM policy details appear after launch policy is resolved.";}}
    private static File gameDirectory(Activity a){
        try{
            Class<?> profiles=Class.forName("net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles");
            Object profile=profiles.getMethod("getCurrentProfile").invoke(null);
            if(profile!=null){Object dir=profile.getClass().getMethod("resolveGameDir").invoke(profile);if(dir instanceof File)return (File)dir;}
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
        LinkedHashMap<String,String> change=new LinkedHashMap<>();change.put(key,value);writeOptions(a,change);
    }
    private static int readLiveFps(){
        try{Class<?> c=Class.forName("net.kdt.pojavlaunch.utils.FpsCounter");Object v=c.getMethod("getFps").invoke(null);return v instanceof Integer?(Integer)v:-1;}catch(Throwable ignored){return -1;}
    }
    private static void rangeCard(Activity a,LinearLayout root,String title,String desc,int min,int max,int step,String key,int def,String prefName){
        LinearLayout c=card(a);root.addView(c,cardLp(a));c.addView(label(a,title,11,WHITE,true));c.addView(label(a,desc,8,MUTED,false));
        android.content.SharedPreferences p=a.getSharedPreferences(prefName,Context.MODE_PRIVATE);int current=p.getInt(key,def);
        TextView value=label(a,current+"%",10,CYAN,true);LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,-2);vp.topMargin=dp(a,4);c.addView(value,vp);
        SeekBar bar=new SeekBar(a);bar.setMax((max-min)/step);bar.setProgress(Math.max(0,Math.min(bar.getMax(),(current-min)/step)));c.addView(bar,new LinearLayout.LayoutParams(-1,dp(a,30)));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int n,boolean user){int v=min+n*step;value.setText(v+"%");if(user){p.edit().putInt(key,v).apply();if("resolutionRatio".equals(key)){try{Class.forName("net.kdt.pojavlaunch.prefs.LauncherPreferences").getField("PREF_SCALE_FACTOR").setFloat(null,v/100f);}catch(Throwable ignored){}}}}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
    }
    private static void applyPanelStyle(LinearLayout page,String style){
        // Keep the opaque base and wallpaper layer intact; styles are expressed by the cards and accents.
        page.setBackground(page.getBackground());
    }
    private static void applyWallpaper(Activity a,LinearLayout page,String name){
        Drawable base=new ColorDrawable(0xFF141B27);
        if("none".equals(name)){page.setBackground(base);return;}
        int id=a.getResources().getIdentifier(name,"drawable",a.getPackageName());
        if(id==0){page.setBackground(base);return;}
        try{
            Drawable art=a.getResources().getDrawable(id).mutate();
            art.setAlpha(42);
            page.setBackground(new LayerDrawable(new Drawable[]{base,art}));
        }catch(Throwable t){page.setBackground(base);}
    }
    private static void writeRendererConfig(){
        try{Class.forName("net.kdt.pojavlaunch.prefs.LauncherPreferences").getMethod("writeMGRendererSettings").invoke(null);}catch(Throwable ignored){}
    }
    private static String readStaticString(String className,String field,String fallback){
        try{Object v=Class.forName(className).getField(field).get(null);return v==null?fallback:String.valueOf(v);}catch(Throwable ignored){return fallback;}
    }
    private static String readStaticMethod(String className,String method,String fallback){
        try{Object v=Class.forName(className).getMethod(method).invoke(null);return v==null?fallback:String.valueOf(v);}catch(Throwable ignored){return fallback;}
    }
    private static String readDeviceField(String field,String fallback){
        try{Object d=Class.forName("net.kdt.pojavlaunch.performance.DeviceCapability").getMethod("current").invoke(null);Object v=d.getClass().getField(field).get(d);return v==null?fallback:String.valueOf(v);}catch(Throwable ignored){return fallback;}
    }
    private static String readPolicyDescription(Activity a){
        try{Class<?> p=Class.forName("net.kdt.pojavlaunch.performance.PerformancePolicy");Class<?> mc=Class.forName("net.kdt.pojavlaunch.performance.McContext");Object policy=p.getMethod("resolve",Context.class,android.content.SharedPreferences.class,mc).invoke(null,a,a.getSharedPreferences("cslauncher_settings",0),null);return String.valueOf(p.getMethod("describe").invoke(policy));}catch(Throwable ignored){return "Policy details are unavailable in this APK build.";}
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
