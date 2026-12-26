package com.nexvary.smartcleaner;
import android.app.*;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;

public final class UiPolish {
 static android.content.Context localized(android.content.Context base){
    String code=base.getSharedPreferences("file_hub",0).getString("ui_language","");
    int appearance=base.getSharedPreferences("file_hub",0).getInt("appearance",0);
    boolean language=code.equals("ar")||code.equals("en");
    if(!language&&appearance==0)return base;
    Configuration cfg=new Configuration(base.getResources().getConfiguration());
    if(language)cfg.setLocales(android.os.LocaleList.forLanguageTags(code));
    if(appearance!=0)cfg.uiMode=(cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
        | (appearance==1?Configuration.UI_MODE_NIGHT_NO:Configuration.UI_MODE_NIGHT_YES);
    return base.createConfigurationContext(cfg);
 }
 static int dp(View v,int n){return Math.round(n*v.getResources().getDisplayMetrics().density);}
 static boolean arabic(View v){return "ar".equals(v.getResources().getConfiguration().getLocales().get(0).getLanguage());}
 public static void decorate(Activity a){
    ViewGroup root=a.findViewById(android.R.id.content);
    if(a.getSharedPreferences("file_hub",0).getInt("appearance",0)==3){
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.BLACK));
        a.getWindow().setNavigationBarColor(android.graphics.Color.BLACK);
        a.getWindow().setStatusBarColor(android.graphics.Color.BLACK);
    }
    root.setLayoutDirection(a.getResources().getConfiguration().getLayoutDirection());
    root.setOnApplyWindowInsetsListener((v,i)->{
        v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
        return i;
    });
    root.requestApplyInsets();
    if(!(a instanceof LockActivity)&&!(a instanceof AllInOneHubActivity)&&root.getChildCount()==1){
        View page=root.getChildAt(0);root.removeView(page);
        LinearLayout stack=new LinearLayout(a);stack.setOrientation(LinearLayout.VERTICAL);
        LinearLayout rail=new LinearLayout(a);
        rail.setGravity(Gravity.CENTER_VERTICAL);rail.setBackgroundColor(a.getColor(R.color.panel));
        rail.setPaddingRelative(dp(root,6),0,dp(root,16),0);
        boolean ar=arabic(root);
        ImageButton back=new ImageButton(a);
        back.setImageResource(ar?R.drawable.nav_go_next:R.drawable.nav_go_previous);
        back.setContentDescription(a.getString(R.string.back));
        back.setBackgroundResource(R.drawable.nav_idle);
        back.setScaleType(ImageView.ScaleType.FIT_CENTER);int pad=dp(root,12);
        back.setPadding(pad,pad,pad,pad);back.setOnClickListener(v->a.onBackPressed());
        rail.addView(back,new LinearLayout.LayoutParams(dp(root,52),dp(root,52)));
        String name=a.getClass().getSimpleName().replace("Activity","");
        if(name.equals("ImageTools"))name="Image";
        String label="NEXVARY";int icon=R.drawable.ic_about_gold;
        ToolRegistry.Tool guideTopic=null;
        for(ToolRegistry.Tool t:ToolRegistry.ALL){
            String target=t.target.getSimpleName();
            if(target.equals(name+"Activity")||target.equals(name+"PickerActivity")){
                label=ar?t.sectionAr:t.section;icon=t.icon;guideTopic=t;break;
            }
        }
        TextView caption=new TextView(a);caption.setTag("section-title");
        caption.setText(label);caption.setTextSize(16);caption.setTextColor(a.getColor(R.color.electric_cyan));
        caption.setTypeface(ar?a.getResources().getFont(R.font.kufi):Typeface.DEFAULT_BOLD);
        rail.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
        if(guideTopic!=null){
            ToolRegistry.Tool topic=guideTopic;
            ImageButton help=new ImageButton(a);
            help.setImageResource(android.R.drawable.ic_menu_help);
            help.setColorFilter(a.getColor(R.color.electric_cyan));
            help.setBackgroundResource(R.drawable.nav_idle);
            help.setContentDescription(a.getString(R.string.guide_help160,topic.label(ar)));
            help.setOnClickListener(v->ToolGuide.show(a,topic));
            rail.addView(help,new LinearLayout.LayoutParams(dp(root,48),dp(root,48)));
        }
        ImageView art=new ImageView(a);art.setImageResource(icon);
        rail.addView(art,new LinearLayout.LayoutParams(dp(root,32),dp(root,32)));
        stack.addView(rail,new LinearLayout.LayoutParams(-1,-2));
        stack.addView(page,new LinearLayout.LayoutParams(-1,0,1));root.addView(stack);
    }
    // The lock layout has fixed controls, with no dynamic rows or horizontal groups.
    if(a instanceof LockActivity){
        if(arabic(root))styleTree(root);
        return;
    }
    if(!(a instanceof AllInOneHubActivity))styleTree(root);
 }
 static void styleTree(View v){
    if("section-title".equals(v.getTag())||"contact-row".equals(v.getTag()))return;
    if(v instanceof TextView){
        TextView t=(TextView)v;
        boolean button=t instanceof Button,field=t instanceof EditText;
        float sp=t.getTextSize()/t.getResources().getDisplayMetrics().scaledDensity;
        boolean title=!button&&!field&&sp>=19;
        if(arabic(t)&&!(t.getTransformationMethod() instanceof android.text.method.PasswordTransformationMethod)){
            t.setTypeface(t.getResources().getFont(title?R.font.kufi:button?R.font.amiri_bold:R.font.amiri));
            t.setTextSize(title?(sp>=23?24:20):button?19:18);t.setIncludeFontPadding(true);
        }
        if(button||field)t.setMinHeight(dp(t,50));
        if(button&&!(t instanceof CompoundButton)){
            t.setAllCaps(false);t.setTextColor(t.getContext().getColor(R.color.white));
            boolean primary=t.getId()==R.id.lockPrimary||t.getId()==R.id.vaultImport||t.getId()==R.id.createBackup;
            t.setBackgroundResource(primary?R.drawable.bg_primary:R.drawable.bg_button);
            t.setPaddingRelative(dp(t,16),dp(t,10),dp(t,16),dp(t,10));
            t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            t.setCompoundDrawablePadding(dp(t,12));
            t.setElevation(t.getId()==R.id.lockPrimary||t.getId()==R.id.lockForgot?0:dp(t,2));
            if(!arabic(t))t.setTextSize(16);
            if(primary){
                t.setTextColor(android.graphics.Color.WHITE);t.setGravity(Gravity.CENTER);
            }
        }
    }
    if(v instanceof ViewGroup&&!(v instanceof AdapterView)){
        ViewGroup group=(ViewGroup)v;
        if(group instanceof LinearLayout){
            LinearLayout line=(LinearLayout)group;
            Configuration cfg=line.getResources().getConfiguration();
            if(line.getOrientation()==LinearLayout.HORIZONTAL && (cfg.screenWidthDp<355||cfg.fontScale>1.2f)){
                int buttons=0;
                for(int i=0;i<line.getChildCount();i++)if(line.getChildAt(i) instanceof Button)buttons++;
                if(buttons>1){
                    line.setOrientation(LinearLayout.VERTICAL);
                    for(int i=0;i<line.getChildCount();i++){
                        View child=line.getChildAt(i);
                        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
                        lp.topMargin=dp(v,6);child.setLayoutParams(lp);
                    }
                }
            }
        }
        for(int i=0;i<group.getChildCount();i++)styleTree(group.getChildAt(i));
        if(group instanceof LinearLayout)group.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener(){
            public void onChildViewAdded(View parent,View child){styleTree(child);}
            public void onChildViewRemoved(View parent,View child){}
        });
    }
 }
}
