package com.dishii.zelda3;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.TypefaceSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Arrays;

/**
 * Compact, category-based cheat picker. An independent draft is preserved
 * between tabs; the main game continues to use the last applied mask.
 */
final class CheatMenu {
    interface Apply { boolean apply(long mask); }
    private static final String[] SHORT = {"Resources","World","Items","Pendants","Equipment","Selected"};
    private static final String[] TITLES = {"Health & resources","Movement & world","Items & abilities","Pendants","Equipment","Selected cheats"};
    // Order variants beside one another, without changing native bit indices.
    private static final int[] ORDER = {0,6,7,1,2,3,8,4,9,5,10,12,11,13,14,
        15,22,34,21,20,19,16,17,18,23,24,25,26,33,27,28,35,
        29,30,31,32,36,37,38,39,40,41,42};

    private final Activity activity;
    private final QuickControls.CheatSpec[] specs;
    private final CheatSelection draft;
    private final Apply callback;
    private final Dialog dialog;
    private final Button[] tabs = new Button[SHORT.length];
    private final CheckBox[] cards;
    private final int windowW, windowH;
    private final boolean sidebar, twoCols, compact;
    private LinearLayout list;
    private ScrollView scroll;
    private TextView selectedCount, sectionTitle, sectionCount;
    private Button applyButton, clearButton;
    private int section;
    private boolean refreshing;

    CheatMenu(Activity activity, QuickControls.CheatSpec[] specs, long mask, Apply callback) {
        this.activity=activity;
        this.specs=specs;
        this.callback=callback;
        cards=new CheckBox[specs.length];
        int[] groups=new int[specs.length], sections=new int[specs.length];
        for(int i=0;i<specs.length;i++){groups[i]=specs[i].group;sections[i]=specs[i].section;}
        draft=new CheatSelection(groups,sections,ORDER,mask);
        // Actual dialog space, rather than hard-coding a specific handheld.
        int screenW=activity.getResources().getDisplayMetrics().widthPixels;
        int screenH=activity.getResources().getDisplayMetrics().heightPixels;
        windowW=Math.max(dp(240),Math.min(dp(980),screenW-dp(20)));
        windowH=Math.max(dp(200),Math.min(dp(620),screenH-dp(20)));
        float density=activity.getResources().getDisplayMetrics().density;
        float widthDp=windowW/density, heightDp=windowH/density;
        compact=heightDp<370;
        sidebar=widthDp>=455;
        twoCols=widthDp-(sidebar?(widthDp>=750?170:132):0)>=620;
        section=draft.count()>0 ? CheatSelection.SELECTED : 0;
        dialog=new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);
        build(widthDp);
    }
    Dialog dialog(){return dialog;}
    void afterShow() {
        Window w=dialog.getWindow();
        if(w!=null){
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(.76f);
            w.setLayout(windowW,windowH);
        }
        tabs[section].requestFocus();
    }

    private int dp(float n){return MenuStyle.dp(activity,n);}
    private LinearLayout column(){LinearLayout x=new LinearLayout(activity);x.setOrientation(LinearLayout.VERTICAL);return x;}
    private LinearLayout.LayoutParams margin(int w,int h,int left,int top,int right,int bottom){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h);
        p.setMargins(dp(left),dp(top),dp(right),dp(bottom));return p;
    }
    private void build(float widthDp){
        LinearLayout root=column();
        int pad=compact?10:14;
        root.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));
        root.setBackground(MenuStyle.panel(activity,MenuStyle.BG,MenuStyle.BORDER,18));
        dialog.setContentView(root);

        LinearLayout header=new LinearLayout(activity);
        header.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(header,margin(-1,-2,0,0,0,compact?7:12));
        TextView title=MenuStyle.text(activity,"Cheats",compact?21:24,MenuStyle.TEXT,true);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        selectedCount=MenuStyle.text(activity,"",compact?11:12,MenuStyle.GREEN,true);
        selectedCount.setGravity(Gravity.CENTER);
        selectedCount.setPadding(dp(10),dp(6),dp(10),dp(6));
        selectedCount.setBackground(MenuStyle.panel(activity,0xff253c30,0xff55765e,9));
        header.addView(selectedCount,margin(-2,-2,0,0,8,0));
        Button info=MenuStyle.action(activity,"Info",false);
        info.setContentDescription("Cheat limitations and save safety");
        info.setOnClickListener(v->showInfo());
        header.addView(info,margin(dp(58),dp(compact?34:38),0,0,6,0));
        Button cancel=MenuStyle.action(activity,"Close",false);
        cancel.setContentDescription("Close without applying changes");
        cancel.setOnClickListener(v->dialog.dismiss());
        header.addView(cancel,new LinearLayout.LayoutParams(dp(69),dp(compact?34:38)));

        LinearLayout body=new LinearLayout(activity);
        body.setOrientation(sidebar?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        if(sidebar){
            ScrollView navScroll=new ScrollView(activity);
            navScroll.setFillViewport(true);
            navScroll.setVerticalScrollBarEnabled(false);
            navScroll.setBackground(MenuStyle.panel(activity,0xff15221c,MenuStyle.BORDER,12));
            body.addView(navScroll,margin(dp(widthDp>=750?164:126),-1,0,0,8,0));
            LinearLayout nav=column();
            nav.setPadding(dp(6),dp(6),dp(6),dp(6));
            navScroll.addView(nav,new ScrollView.LayoutParams(-1,-2));
            for(int i=0;i<tabs.length;i++)nav.addView(tab(i),margin(-1,dp(compact?36:42),0,0,0,5));
        }else{
            HorizontalScrollView navScroll=new HorizontalScrollView(activity);
            navScroll.setHorizontalScrollBarEnabled(false);
            body.addView(navScroll,margin(-1,-2,0,0,0,6));
            LinearLayout nav=new LinearLayout(activity);
            navScroll.addView(nav,new HorizontalScrollView.LayoutParams(-2,-2));
            for(int i=0;i<tabs.length;i++)nav.addView(tab(i),margin(dp(108),dp(38),0,0,5,0));
        }
        LinearLayout pane=column();
        pane.setPadding(dp(9),dp(8),dp(9),dp(7));
        pane.setBackground(MenuStyle.panel(activity,0xff14201b,MenuStyle.BORDER,12));
        body.addView(pane,sidebar?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout top=new LinearLayout(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        pane.addView(top,margin(-1,-2,0,0,0,7));
        sectionTitle=MenuStyle.text(activity,"",compact?15:17,MenuStyle.TEXT,true);
        sectionTitle.setSingleLine(true);
        sectionTitle.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(sectionTitle,new LinearLayout.LayoutParams(0,-2,1));
        sectionCount=MenuStyle.text(activity,"",11,MenuStyle.MUTED,false);
        top.addView(sectionCount,margin(-2,-2,6,0,0,0));
        scroll=new ScrollView(activity);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setFillViewport(false);
        pane.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        list=column();
        list.setPadding(0,0,dp(2),0);
        scroll.addView(list,new ScrollView.LayoutParams(-1,-2));

        LinearLayout footer=new LinearLayout(activity);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(footer,margin(-1,-2,0,compact?7:11,0,0));
        TextView hint=MenuStyle.text(activity,"Back up saves before changing progress.",11,MenuStyle.GOLD,false);
        hint.setMaxLines(2);
        if(sidebar)footer.addView(hint,new LinearLayout.LayoutParams(0,-2,1));
        clearButton=MenuStyle.action(activity,"Disable all",false);
        clearButton.setContentDescription("Immediately disable all active cheats");
        clearButton.setOnClickListener(v->{if(callback.apply(0))dialog.dismiss();});
        if(sidebar)footer.addView(clearButton,margin(dp(compact?105:120),dp(compact?40:44),8,0,6,0));
        else footer.addView(clearButton,margin(0,dp(40),0,0,6,0));
        if(!sidebar)((LinearLayout.LayoutParams)clearButton.getLayoutParams()).weight=1;
        applyButton=MenuStyle.action(activity,"Apply",true);
        applyButton.setContentDescription("Apply the selected cheats");
        applyButton.setOnClickListener(v->{if(callback.apply(draft.mask()))dialog.dismiss();});
        if(sidebar)footer.addView(applyButton,new LinearLayout.LayoutParams(dp(compact?120:140),dp(compact?40:44)));
        else footer.addView(applyButton,new LinearLayout.LayoutParams(0,dp(40),1));

        renderSection();
    }

    private Button tab(int i){
        Button b=MenuStyle.action(activity,SHORT[i],false);
        tabs[i]=b;
        b.setId(View.generateViewId());
        b.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP,compact?12:13);
        b.setPadding(dp(9),dp(4),dp(8),dp(4));
        b.setSingleLine(true);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x28719b78),tabBackground(),null));
        b.setOnClickListener(v->{if(section!=i){section=i;renderSection();}});
        return b;
    }

    private StateListDrawable tabBackground(){
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused,android.R.attr.state_selected},
                MenuStyle.panel(activity,0xff38513d,MenuStyle.GOLD,8));
        states.addState(new int[]{android.R.attr.state_focused},MenuStyle.panel(activity,0xff2a3a30,MenuStyle.GOLD,8));
        states.addState(new int[]{android.R.attr.state_selected},MenuStyle.panel(activity,0xff304a38,0xff64846a,8));
        states.addState(new int[]{},MenuStyle.panel(activity,0xff1b2a23,0,8));
        return states;
    }

    private StateListDrawable cardBackground(){
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused,android.R.attr.state_checked},
                MenuStyle.panel(activity,0xff304b38,MenuStyle.GOLD,10));
        states.addState(new int[]{android.R.attr.state_focused},
                MenuStyle.panel(activity,0xff263a2e,MenuStyle.GOLD,10));
        states.addState(new int[]{android.R.attr.state_checked},
                MenuStyle.panel(activity,0xff294432,0xff78a680,10));
        states.addState(new int[]{},MenuStyle.panel(activity,MenuStyle.PANEL,MenuStyle.BORDER,10));
        return states;
    }

    private CheckBox card(int i){
        QuickControls.CheatSpec spec=specs[i];
        CheckBox b=new CheckBox(activity);
        b.setId(View.generateViewId());
        String value=spec.label+"\n"+spec.code;
        SpannableString text=new SpannableString(value);
        int stamp=spec.label.length()+1;
        text.setSpan(new RelativeSizeSpan(.80f),stamp,value.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new ForegroundColorSpan(MenuStyle.MUTED),stamp,value.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new TypefaceSpan("monospace"),stamp,value.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.setText(text);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP,compact?13:14);
        b.setTextColor(MenuStyle.TEXT);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setIncludeFontPadding(false);
        b.setPadding(dp(6),dp(9),dp(8),dp(9));
        b.setCompoundDrawablePadding(dp(5));
        b.setMinHeight(dp(compact?54:62));
        b.setButtonTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},
                new int[]{MenuStyle.GREEN,0xff8fa99a}));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x286f9b7b),cardBackground(),null));
        b.setFocusable(true);
        b.setChecked(draft.checked(i));
        b.setContentDescription(spec.label+", "+spec.code);
        b.setOnCheckedChangeListener((v,on)->{
            if(refreshing)return;
            draft.set(i,on);
            if(section==CheatSelection.SELECTED && !on){
                renderSection();
                // Keep controller navigation anchored after removing a selected row.
                int[] visible=draft.visible(section);
                if(visible.length>0)cards[visible[Math.min(visible.length-1,positionFor(i,visible))]].requestFocus();
                else tabs[section].requestFocus();
            }else refreshChecks();
        });
        return b;
    }

    private int positionFor(int removed,int[] visible){
        int removedAt=0;
        for(int i=0;i<ORDER.length;i++)if(ORDER[i]==removed){removedAt=i;break;}
        int before=0;
        for(int i:visible)for(int j=0;j<removedAt;j++)if(ORDER[j]==i)before++;
        return before;
    }

    private void refreshChecks(){
        refreshing=true;
        for(int i=0;i<cards.length;i++)if(cards[i]!=null)cards[i].setChecked(draft.checked(i));
        for(int i=0;i<tabs.length;i++){
            int count=draft.count(i);
            tabs[i].setText(SHORT[i]+(count>0?"  ·  "+count:""));
            tabs[i].setContentDescription(SHORT[i]+", "+count+" selected");
            tabs[i].setSelected(i==section);
            tabs[i].setTextColor(i==section?MenuStyle.GREEN:MenuStyle.TEXT);
        }
        selectedCount.setText(draft.count()+" selected");
        sectionTitle.setText(TITLES[section]);
        int total=draft.visible(section).length;
        sectionCount.setText(total+" option"+(total==1?"":"s"));
        applyButton.setText("Apply"+(draft.count()>0?" ("+draft.count()+")":""));
        refreshing=false;
    }

    private void renderSection(){
        refreshing=true;
        Arrays.fill(cards,null);
        list.removeAllViews();
        int[] visible=draft.visible(section);
        int columns=twoCols?2:1;
        if(visible.length==0){
            TextView empty=MenuStyle.text(activity,"No cheats selected. Choose a category to add cheats.",13,MenuStyle.MUTED,false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(12),dp(22),dp(12),dp(22));
            empty.setBackground(MenuStyle.panel(activity,MenuStyle.PANEL,MenuStyle.BORDER,10));
            list.addView(empty,new LinearLayout.LayoutParams(-1,-2));
        }else{
            for(int j=0;j<visible.length;){
                LinearLayout row=new LinearLayout(activity);
                row.setGravity(Gravity.TOP);
                list.addView(row,margin(-1,-2,0,0,0,6));
                for(int c=0;c<columns;c++,j++){
                    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);
                    if(c>0)p.leftMargin=dp(6);
                    if(j>=visible.length){row.addView(new View(activity),p);continue;}
                    int i=visible[j];
                    CheckBox b=card(i);
                    cards[i]=b;
                    row.addView(b,p);
                    if(c==0 && sidebar)b.setNextFocusLeftId(tabs[section].getId());
                }
            }
        }
        if(sidebar){
            for(Button tab:tabs)tab.setNextFocusRightId(visible.length==0?View.NO_ID:cards[visible[0]].getId());
        }
        scroll.scrollTo(0,0);
        refreshChecks();
    }

    private void showInfo(){
        Dialog details=new Dialog(activity);
        details.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel=column();
        panel.setPadding(dp(16),dp(14),dp(16),dp(14));
        panel.setBackground(MenuStyle.panel(activity,MenuStyle.BG,MenuStyle.BORDER,14));
        panel.addView(MenuStyle.text(activity,"Using cheats",20,MenuStyle.TEXT,true));
        TextView message=MenuStyle.text(activity,
                "Select cheats, then Apply. Choosing another version of the same item replaces the first. Disable all stops cheat writes immediately.\n\n"+
                "Item, chest and story changes may remain in your save. Fixed hearts may exceed capacity, and early sword or forced Cape codes can cause glitches. Back up saves before experimenting.",
                13,MenuStyle.MUTED,false);
        ScrollView detailScroll=new ScrollView(activity);
        detailScroll.addView(message,new ScrollView.LayoutParams(-1,-2));
        panel.addView(detailScroll,margin(-1,0,0,10,0,12));
        ((LinearLayout.LayoutParams)detailScroll.getLayoutParams()).weight=1;
        Button ok=MenuStyle.action(activity,"OK",true);
        panel.addView(ok,new LinearLayout.LayoutParams(-1,dp(42)));
        ok.setOnClickListener(v->details.dismiss());
        details.setContentView(panel);
        details.show();
        if(details.getWindow()!=null){
            details.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            details.getWindow().setLayout(Math.min(dp(465),windowW),Math.min(dp(300),windowH));
        }
        ok.requestFocus();
    }
}
