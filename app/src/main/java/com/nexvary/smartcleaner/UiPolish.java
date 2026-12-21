package com.nexvary.smartcleaner;
import android.app.*;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;

public final class UiPolish {
 static android.content.Context localized(android.content.Context base){
    String code=base.getSharedPreferences("file_hub",0).getString("ui_language","");
    if(!code.equals("ar")&&!code.equals("en"))return base;
    Configuration cfg=new Configuration(base.getResources().getConfiguration());
    cfg.setLocale(new java.util.Locale(code));return base.createConfigurationContext(cfg);
 }
 static int dp(View v,int n){return Math.round(n*v.getResources().getDisplayMetrics().density);}
 static boolean arabic(View v){return "ar".equals(v.getResources().getConfiguration().getLocales().get(0).getLanguage());}
 public static void decorate(Activity a){
    ViewGroup root=a.findViewById(android.R.id.content);
    root.setLayoutDirection(a.getResources().getConfiguration().getLayoutDirection());
    root.setOnApplyWindowInsetsListener((v,i)->{
        v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
        return i;
    });
    root.requestApplyInsets();
    if(!(a instanceof LockActivity)&&!(a instanceof AllInOneHubActivity)&&root.getChildCount()==1){
        View page=root.getChildAt(0);root.removeView(page);
        LinearLayout stack=new LinearLayout(a);stack.setOrientation(LinearLayout.VERTICAL);
        Button back=new Button(a);back.setText(R.string.back);back.setOnClickListener(v->a.onBackPressed());
        back.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_open_file_silver,0,0,0); LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-2,-2);bp.setMargins(dp(back,16),dp(back,6),dp(back,16),dp(back,6));stack.addView(back,bp);
        stack.addView(page,new LinearLayout.LayoutParams(-1,0,1));root.addView(stack);
    }
    if(!(a instanceof AllInOneHubActivity))styleTree(root);
 }
 static void styleTree(View v){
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
            t.setBackgroundResource(R.drawable.bg_button);
            t.setPaddingRelative(dp(t,16),dp(t,10),dp(t,16),dp(t,10));
            t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            t.setCompoundDrawablePadding(dp(t,12));t.setElevation(dp(t,2));
            if(!arabic(t))t.setTextSize(16);
            if(t.getId()==R.id.lockPrimary||t.getId()==R.id.vaultImport||t.getId()==R.id.createBackup){
                t.setTextColor(android.graphics.Color.WHITE);t.setBackgroundResource(R.drawable.bg_primary);t.setGravity(Gravity.CENTER);
            }
        }
    }
    if(v instanceof ViewGroup&&!(v instanceof AdapterView)){
        ViewGroup group=(ViewGroup)v;
        for(int i=0;i<group.getChildCount();i++)styleTree(group.getChildAt(i));
        if(group instanceof LinearLayout)group.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener(){
            public void onChildViewAdded(View parent,View child){styleTree(child);}
            public void onChildViewRemoved(View parent,View child){}
        });
    }
 }
}
