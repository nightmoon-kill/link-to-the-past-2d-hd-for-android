package com.dishii.zelda3;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.view.*;
import android.widget.*;
import java.io.*;

final class LauncherSettings {
    private static final int[] DEFAULT = {11,12,13,14,4,6,0,1,2,3,9,10};
    private static final String[] ACTION = {"Up","Down","Left","Right","Select","Start","A","B","X","Y","L","R"};
    private static final String[] BUTTON = {"A","B","X","Y","Select","Guide","Start","L3","R3","L1","R1","D-pad Up","D-pad Down","D-pad Left","D-pad Right","L2","R2"};
    // Keep Guide, L3 (settings), R3 (turbo) reserved.
    private static final int[] AVAILABLE = {0,1,2,3,4,6,9,10,11,12,13,14,15,16};
    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("launcher_settings", Context.MODE_PRIVATE); }
    private static boolean allowed(int n) { for (int b : AVAILABLE) if (b == n) return true; return false; }
    private static int[] mapping(Context c) {
        int[] m = DEFAULT.clone();
        String[] items = prefs(c).getString("mapping", "").split(",");
        if (items.length != 12) return m;
        boolean[] used = new boolean[BUTTON.length];
        try {
            for (int i=0;i<12;i++) {
                int b = Integer.parseInt(items[i]);
                if (!allowed(b) || used[b]) return DEFAULT.clone();
                used[b] = true; m[i] = b;
            }
        } catch (NumberFormatException e) { return DEFAULT.clone(); }
        return m;
    }
    private static String serialize(int[] m, String separator) {
        StringBuilder s = new StringBuilder();
        for (int b : m) { if (s.length() != 0) s.append(separator); s.append(b); }
        return s.toString();
    }
    static void prepare(Context c, boolean thai) throws IOException {
        File root = ProfileStorage.directory(c, thai);
        if (root == null) throw new IOException("Profile storage unavailable");
        int shader = Math.max(0, Math.min(2, prefs(c).getInt("shader", 0)));
        if (shader != 0) {
            File shaders = new File(root, "quickshaders");
            if (!shaders.isDirectory() && !shaders.mkdirs()) throw new IOException("Cannot prepare shaders");
            for (String name : c.getAssets().list("quickshaders")) {
                try (InputStream in = c.getAssets().open("quickshaders/" + name);
                     OutputStream out = new FileOutputStream(new File(shaders,name))) {
                    byte[] buf = new byte[8192]; int n;
                    while ((n=in.read(buf)) != -1) out.write(buf,0,n);
                }
            }
        }
        File config = new File(root, "launcher_settings.txt"), tmp = new File(root, "launcher_settings.tmp");
        try (Writer out = new OutputStreamWriter(new FileOutputStream(tmp), java.nio.charset.StandardCharsets.UTF_8)) {
            out.write(shader + "\n");
            if (prefs(c).contains("mapping")) out.write(serialize(mapping(c), " ") + "\n");
        }
        if (!tmp.renameTo(config)) { tmp.delete(); throw new IOException("Cannot save launcher settings"); }
    }
    static void show(Activity a) { new LauncherSettings(a).open(); }
    private final Activity a;
    private final int[] map;
    private int shader;
    private final Button[] buttons = new Button[12];
    private CheckBox crt,pixel;
    private boolean updating;
    private LauncherSettings(Activity a) { this.a=a; map=mapping(a); shader=Math.max(0,Math.min(2,prefs(a).getInt("shader",0))); }
    private int dp(int n) { return MenuStyle.dp(a,n); }
    private LinearLayout vertical() { LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);return l; }
    private void add(LinearLayout p, View v, int height, int top) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,height<0?height:dp(height));lp.topMargin=dp(top);p.addView(v,lp);
    }
    private void title(LinearLayout p,String text) { add(p,MenuStyle.text(a,text,17,MenuStyle.TEXT,true),-2,8); }
    private void description(LinearLayout p,String text) { add(p,MenuStyle.text(a,text,12,MenuStyle.MUTED,false),-2,6); }
    private void refreshMapping() { for(int i=0;i<12;i++) buttons[i].setText(ACTION[i]+"   ·   "+BUTTON[map[i]]); }
    private void refreshShader() {
        updating=true;crt.setChecked(shader==1);pixel.setChecked(shader==2);updating=false;
    }
    private CheckBox effect(String text,int value) {
        CheckBox c=new CheckBox(a);c.setText(text);c.setTextSize(15);c.setTextColor(MenuStyle.TEXT);
        c.setButtonTintList(ColorStateList.valueOf(MenuStyle.GOLD));c.setPadding(dp(6),0,0,0);
        c.setFocusable(true);
        c.setOnCheckedChangeListener((v,on)->{if(!updating){shader=on?value:(shader==value?0:shader);refreshShader();}});
        return c;
    }
    private void open() {
        Dialog d=new Dialog(a);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout base=vertical();base.setPadding(dp(18),dp(14),dp(18),dp(14));
        base.setBackground(MenuStyle.panel(a,MenuStyle.BG,MenuStyle.BORDER,16));
        add(base,MenuStyle.text(a,"Settings",23,MenuStyle.TEXT,true),-2,0);
        ScrollView scroll=new ScrollView(a);scroll.setFillViewport(true);
        base.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout content=vertical();content.setPadding(0,0,0,dp(10));scroll.addView(content);
        title(content,"Controller · Button mapping");
        description(content,"Select an action, then press a button on your controller or choose it manually. Duplicate assignments swap automatically.");
        boolean wide=a.getResources().getConfiguration().screenWidthDp>=520;
        for(int i=0;i<12;){
            LinearLayout row=new LinearLayout(a);
            add(content,row,44,6);
            for(int j=0;j<(wide?2:1)&&i<12;j++,i++){
                final int index=i;
                Button b=MenuStyle.action(a,"",false);buttons[i]=b;b.setOnClickListener(v->capture(index));
                LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-1,1);
                if(j>0)bp.leftMargin=dp(8);
                row.addView(b,bp);
            }
        }
        refreshMapping();
        description(content,"L3 = in-game settings · R3 = turbo (reserved)");
        Button reset=MenuStyle.action(a,"Reset button mapping",false);
        reset.setOnClickListener(v->{System.arraycopy(DEFAULT,0,map,0,12);refreshMapping();});
        add(content,reset,38,8);
        title(content,"Display · Shader");
        description(content,"Choose one effect, or uncheck both for the original image.");
        crt=effect("zfast-crt",1);pixel=effect("Pixel Transparency 3.1",2);
        add(content,crt,42,4);description(content,"Fast CRT scanlines and shadow mask.");
        add(content,pixel,42,4);description(content,"Authentic GBC Fast preset · 6 passes · may reduce performance.");
        refreshShader();
        description(content,"Settings apply to both US and TH on the next game launch.");
        LinearLayout actions=new LinearLayout(a);
        add(base,actions,44,10);
        Button cancel=MenuStyle.action(a,"Cancel",false),save=MenuStyle.action(a,"Save settings",true);
        actions.addView(cancel,new LinearLayout.LayoutParams(0,-1,1));
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(0,-1,1);sp.leftMargin=dp(8);actions.addView(save,sp);
        cancel.setOnClickListener(v->d.dismiss());
        save.setOnClickListener(v->{prefs(a).edit().putString("mapping",serialize(map,",")).putInt("shader",shader).apply();d.dismiss();Toast.makeText(a,"Settings saved",Toast.LENGTH_SHORT).show();});
        d.setContentView(base);d.show();
        int width=Math.min(a.getResources().getDisplayMetrics().widthPixels-dp(24),dp(760));
        int height=Math.min(a.getResources().getDisplayMetrics().heightPixels-dp(24),dp(650));
        d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);d.getWindow().setLayout(width,height);
    }
    private void setButton(int index,int value) {
        if(!allowed(value))return;
        int old=map[index];
        for(int i=0;i<12;i++) if(i!=index&&map[i]==value){map[i]=old;break;}
        map[index]=value;refreshMapping();
    }
    private static int key(int k) {
        switch(k) {
            case KeyEvent.KEYCODE_BUTTON_A:return 0;
            case KeyEvent.KEYCODE_BUTTON_B:return 1;
            case KeyEvent.KEYCODE_BUTTON_X:return 2;
            case KeyEvent.KEYCODE_BUTTON_Y:return 3;
            case KeyEvent.KEYCODE_BUTTON_SELECT:return 4;
            case KeyEvent.KEYCODE_BUTTON_START:return 6;
            case KeyEvent.KEYCODE_BUTTON_L1:return 9;
            case KeyEvent.KEYCODE_BUTTON_R1:return 10;
            case KeyEvent.KEYCODE_DPAD_UP:return 11;
            case KeyEvent.KEYCODE_DPAD_DOWN:return 12;
            case KeyEvent.KEYCODE_DPAD_LEFT:return 13;
            case KeyEvent.KEYCODE_DPAD_RIGHT:return 14;
            case KeyEvent.KEYCODE_BUTTON_L2:return 15;
            case KeyEvent.KEYCODE_BUTTON_R2:return 16;
            default:return -1;
        }
    }
    private void capture(int index) {
        Dialog d=new Dialog(a) {
            @Override public boolean dispatchKeyEvent(KeyEvent e) {
                int value=key(e.getKeyCode());
                if(value>=0 && (e.isFromSource(InputDevice.SOURCE_GAMEPAD)||e.isFromSource(InputDevice.SOURCE_DPAD)||e.isFromSource(InputDevice.SOURCE_JOYSTICK))) {
                    if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0){setButton(index,value);dismiss();}
                    return true;
                }
                return super.dispatchKeyEvent(e);
            }
            @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
                if(e.isFromSource(InputDevice.SOURCE_JOYSTICK)&&e.getAction()==MotionEvent.ACTION_MOVE) {
                    float x=e.getAxisValue(MotionEvent.AXIS_HAT_X),y=e.getAxisValue(MotionEvent.AXIS_HAT_Y);
                    int value=Math.abs(x)>.6f?(x<0?13:14):Math.abs(y)>.6f?(y<0?11:12):
                        (Math.max(e.getAxisValue(MotionEvent.AXIS_LTRIGGER),e.getAxisValue(MotionEvent.AXIS_BRAKE))>.65f?15:
                        Math.max(e.getAxisValue(MotionEvent.AXIS_RTRIGGER),e.getAxisValue(MotionEvent.AXIS_GAS))>.65f?16:-1);
                    if(value>=0){setButton(index,value);dismiss();return true;}
                }
                return super.dispatchGenericMotionEvent(e);
            }
        };
        d.setTitle("Map "+ACTION[index]);LinearLayout box=vertical();box.setPadding(dp(15),dp(10),dp(15),dp(12));
        add(box,MenuStyle.text(a,"Press the desired controller button",17,MenuStyle.TEXT,true),-2,0);
        description(box,"Or select a button below.");
        Spinner picker=new Spinner(a);String[] labels=new String[AVAILABLE.length];
        for(int i=0;i<AVAILABLE.length;i++)labels[i]=BUTTON[AVAILABLE[i]];
        ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,labels);
        picker.setAdapter(adapter);
        for(int i=0;i<AVAILABLE.length;i++)if(AVAILABLE[i]==map[index])picker.setSelection(i);
        add(box,picker,48,8);
        Button choose=MenuStyle.action(a,"Assign selected button",true);add(box,choose,44,8);
        choose.setOnClickListener(v->{setButton(index,AVAILABLE[picker.getSelectedItemPosition()]);d.dismiss();});
        Button cancel=MenuStyle.action(a,"Cancel",false);add(box,cancel,40,6);cancel.setOnClickListener(v->d.dismiss());
        box.setBackgroundColor(MenuStyle.BG);d.setContentView(box);d.show();
        d.getWindow().setLayout(Math.min(a.getResources().getDisplayMetrics().widthPixels-dp(30),dp(440)),-2);
    }
}
