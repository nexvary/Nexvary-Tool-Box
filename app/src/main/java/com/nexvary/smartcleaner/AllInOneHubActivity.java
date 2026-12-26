package com.nexvary.smartcleaner;

import android.app.AlertDialog;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;
import static com.nexvary.smartcleaner.ToolRegistry.*;

public class AllInOneHubActivity extends BaseActivity {
    private static final int PICK=7700;
    int tab;
    private int[] positions=new int[5];
    private String pending;
    private boolean ar,changing;
    private String[] labels;
    private SharedPreferences prefs;
    private LinearLayout list,bar;
    private ScrollView scroll;
    private EditText search;
    private TextView title;
    private int dp(int i){return UiPolish.dp(list,i);}
    private String tr(String a,String e){return ar?a:e;}
    private Drawable icon(int id,int size){
        Drawable d=getDrawable(id).mutate();d.setBounds(0,0,dp(size),dp(size));return d;
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);setContentView(R.layout.activity_all_in_one_hub);
        list=findViewById(R.id.toolResults);bar=findViewById(R.id.tabBar);
        scroll=findViewById(R.id.toolsScroll);search=findViewById(R.id.toolSearch);
        title=findViewById(R.id.tabTitle);ar=UiPolish.arabic(title);labels=ar?AR:EN;
        prefs=getSharedPreferences("file_hub",0);
        Configuration display=getResources().getConfiguration();
        if(display.screenWidthDp<440 || display.fontScale>1.12f) {
            TextView brand=findViewById(R.id.brandWord);
            brand.setVisibility(View.GONE);
            if(display.screenWidthDp>=320 && display.fontScale<=1.12f){
                brand.setVisibility(View.VISIBLE);
                brand.setTextSize(10);
                title.setTextSize(17);
            }
        }
        boolean night=(display.uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        findViewById(R.id.dashboard162).setOnClickListener(v->{
            dashboard=new Dashboard(this);
            dashboard.show();
        });
        findViewById(R.id.contrast162).setContentDescription(getString(night?R.string.light162:R.string.dark162));
        findViewById(R.id.contrast162).setOnClickListener(v->{
            if(!SessionGuard.unlocked)return;
            prefs.edit().putInt("appearance",night?1:2).apply();
            recreate();
        });
        if(display.fontScale>1.3f&&display.screenWidthDp<500){
            findViewById(R.id.brandWord).setVisibility(View.GONE);
            title.setTextSize(18);
        }
        if(display.screenHeightDp<400)title.setTextSize(16);
        if(ar){title.setTypeface(getResources().getFont(R.font.kufi));search.setTypeface(getResources().getFont(R.font.amiri));}
        search.setCompoundDrawablesRelative(icon(R.drawable.ic_zoom,24),null,null,null);
        search.setCompoundDrawablePadding(dp(10));
        findViewById(R.id.options).setOnClickListener(v->menu());
        if(state!=null){
            tab=state.getInt("tab");positions=state.getIntArray("positions");pending=state.getString("pending");
            search.setText(state.getString("query",""));
        }
        for(int i=0;i<5;i++){
            final int index=i;
            TextView b=tabLabel(this,i);
            b.setOnClickListener(v->select(index));
            bar.addView(b,new LinearLayout.LayoutParams(0,-1,1));
        }
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){
                if(!changing&&s.length()==0)positions[tab]=scroll.getScrollY();
            }
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable s){if(!changing)render();}
        });
        render();
        if(state!=null&&search.length()>0)scroll.post(()->scroll.scrollTo(0,state.getInt("offset")));
    }
    static TextView tabLabel(Context c,int index){
        TextView b=new TextView(c);boolean rtl=UiPolish.arabic(b);
        b.setText((rtl?AR:EN)[index]);b.setGravity(Gravity.CENTER);
        b.setFocusable(true);b.setClickable(true);b.setMinHeight(UiPolish.dp(b,62));
        b.setPadding(0,UiPolish.dp(b,4),0,UiPolish.dp(b,4));
        b.setTypeface(rtl?c.getResources().getFont(R.font.amiri_bold):Typeface.DEFAULT_BOLD);
        b.setTextSize(rtl?16:12);
        Drawable d=c.getDrawable(ICONS[index]).mutate();int size=UiPolish.dp(b,26);
        d.setBounds(0,0,size,size);b.setCompoundDrawables(null,d,null,null);
        b.setAutoSizeTextTypeUniformWithConfiguration(10,rtl?17:13,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
        b.setMaxLines(1);return b;
    }
    @Override protected void onSaveInstanceState(Bundle b){
        if(search.length()==0)positions[tab]=scroll.getScrollY();
        b.putInt("tab",tab);b.putIntArray("positions",positions);b.putString("pending",pending);
        b.putInt("offset",scroll.getScrollY());b.putString("query",search.getText().toString());
        super.onSaveInstanceState(b);
    }
    void select(int index){
        if(search.length()==0)positions[tab]=scroll.getScrollY();
        if(search.length()!=0||search.hasFocus()){
            changing=true;if(search.length()!=0)search.setText("");search.clearFocus();changing=false;
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(search.getWindowToken(),0);
        }
        tab=index;render();
    }
    private void heading(String text){
        TextView h=new TextView(this);h.setText(text);h.setTextSize(16);
        h.setTypeface(ar?getResources().getFont(R.font.kufi):Typeface.DEFAULT_BOLD);
        h.setTextColor(getColor(R.color.electric_cyan));h.setPaddingRelative(0,dp(14),0,0);
        h.setAccessibilityHeading(true);list.addView(h);
    }
    // Static sections stay local to this activity and its current density/locale.
    private final Map<Integer,View[]> sections=new HashMap<>();
    private boolean showingResults;
    private TextView spaceLabel;
    private String available;
    private boolean readingSpace;
    private void showSpace(TextView label){
        spaceLabel=label;
        if(available!=null)label.setText(available);
        if(readingSpace)return;
        readingSpace=true;
        java.util.concurrent.ForkJoinPool.commonPool().execute(()->{
            String value=null;
            try{
                long bytes=new StatFs(Environment.getDataDirectory().getPath()).getAvailableBytes();
                value=getString(R.string.free_space_label,ToolRegistry.find("main").label(ar),
                    android.text.format.Formatter.formatShortFileSize(this,bytes));
            }catch(IllegalArgumentException ignored){
                // Leave the ordinary tool label in place if the volume is unavailable.
            }
            String result=value;
            runOnUiThread(()->{
                readingSpace=false;
                if(isDestroyed()||isFinishing()||result==null)return;
                available=result;
                if(spaceLabel.getParent()==list&&!result.contentEquals(spaceLabel.getText()))spaceLabel.setText(result);
            });
        });
    }
    private final android.util.LruCache<String,TextView> results=new android.util.LruCache<>(48);
    private TextView card(Tool t,boolean result,boolean pair){
        String cacheKey=result?t.id:null;
        if(cacheKey!=null){
            TextView existing=results.get(cacheKey);
            if(existing!=null&&existing.getParent()==null)return existing;
        }
        TextView b=new TextView(this);b.setTag(t.id);b.setFocusable(true);
        b.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE);
        b.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        b.setText(result?getString(R.string.pair157,t.label(ar),labels[t.tab]):t.label(ar));
        b.setTypeface(ar?getResources().getFont(R.font.amiri_bold):Typeface.DEFAULT_BOLD);
        b.setTextSize(ar?20:16);b.setTextColor(getColor(R.color.white));
        b.setBackgroundResource(R.drawable.bg_button);b.setGravity(pair?Gravity.CENTER:Gravity.START|Gravity.CENTER_VERTICAL);
        b.setPaddingRelative(dp(14),dp(12),dp(14),dp(12));b.setMinHeight(dp(62));
        Drawable d=icon(t.icon,pair?44:34);b.setCompoundDrawablePadding(dp(pair?6:12));
        b.setCompoundDrawablesRelative(pair?null:d,pair?d:null,null,null);
        b.setOnClickListener(v->launch(t));
        if(cacheKey!=null)results.put(cacheKey,b);
        if(t.id.equals("main")&&!result){
            showSpace(b);
            b.setBackgroundResource(R.drawable.nav_active);
        }
        return b;
    }
    private void append(View v){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(12);list.addView(v,p);
    }
    private int renderedTab=-1;
    private void render(){
        if(renderedTab!=tab){
            title.setText(labels[tab]);
            updateTabs();
            renderedTab=tab;
        }
        String q=search.getText().toString().trim();
        if(!q.isEmpty()){
            if(!showingResults)list.removeAllViews();
            showingResults=true;
            reconcileSearch(ToolRegistry.normalize(q).split(" +"));
            return;
        }
        showingResults=false;
        list.removeAllViews();
        View[] cached=sections.get(tab);
        if(cached!=null){
            for(View child:cached)list.addView(child);
            restoreScroll();
            return;
        }
        renderCards();
        // Tab zero contains live frequency, recent and storage data.
        if(tab!=0){
            View[] children=new View[list.getChildCount()];
            for(int i=0;i<children.length;i++)children[i]=list.getChildAt(i);
            sections.put(tab,children);
        }
    }
    private void reconcileSearch(String[] words){
        // Both sequences follow registry order. Preserve still-matching views.
        int index=0;
        for(Tool t:ALL){
            View current=list.getChildAt(index);
            boolean here=current!=null&&t.id.equals(current.getTag());
            if(!t.matchesWords(words)){
                if(here)list.removeViewAt(index);
                continue;
            }
            if(!here){
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
                p.topMargin=dp(12);
                list.addView(card(t,true,false),index,p);
            }
            index++;
        }
        if(list.getChildCount()>index)list.removeViews(index,list.getChildCount()-index);
        if(index==0)heading(getString(R.string.no_tools));
        restoreScroll();
    }
    private final Runnable restorePosition=()->scroll.scrollTo(0,showingResults?0:positions[tab]);
    private void restoreScroll(){
        scroll.removeCallbacks(restorePosition);
        if(showingResults)scroll.scrollTo(0,0);
        else scroll.post(restorePosition);
    }
    private void updateTabs(){
        for(int i=0;i<5;i++){
            if(renderedTab!=-1&&i!=tab&&i!=renderedTab)continue;
            TextView b=(TextView)bar.getChildAt(i);b.setSelected(i==tab);
            b.setTextColor(getColor(i==tab?R.color.electric_cyan:R.color.muted));
            b.setBackgroundResource(i==tab?R.drawable.nav_active:R.drawable.nav_idle);
        }
    }
    private void renderCards(){
        Configuration cfg=getResources().getConfiguration();
        boolean compact=cfg.screenWidthDp<355||cfg.fontScale>1.2f;
        String previous="";LinearLayout row=null;
        for(Tool t:ALL){
            if(t.tab!=tab)continue;
            if(!previous.equals(t.section)){
                if(!previous.isEmpty()||tab!=0)heading(ar?t.sectionAr:t.section);
                previous=t.section;row=null;
            }
            boolean pair=!compact&&(tab==0&&t.section.equals("Access")&&!t.id.equals("main")||
                    cfg.screenWidthDp>=580&&!t.id.equals("main"));
            if(pair){
                if(row==null){row=new LinearLayout(this);row.setBaselineAligned(false);append(row);}
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);
                if(row.getChildCount()>0)p.setMarginStart(dp(12));
                row.addView(card(t,false,true),p);if(row.getChildCount()==2)row=null;
            }else append(card(t,false,false));
        }
        if(list.getChildCount()==0)heading(getString(R.string.no_tools));
        if(tab==0){
            if(prefs.getBoolean("frequency",false)){
                ArrayList<Tool> frequent=new ArrayList<>();
                for(Tool t:ALL)if(hits(t)>0&&t.tab!=0)frequent.add(t);
                frequent.sort((a,b)->Integer.compare(hits(b),hits(a)));
                if(!frequent.isEmpty())heading(getString(R.string.frequent_tools));
                for(int i=0;i<Math.min(4,frequent.size());i++)append(card(frequent.get(i),true,false));
            }
            Button recent=new Button(this);recent.setText(tr("المفضلة والحديثة","Favorites and recent"));
            recent.setOnClickListener(v->startActivity(new Intent(this,UniversalFileHubActivity.class)));
            UiPolish.styleTree(recent);append(recent);
        }
        restoreScroll();
    }
    private int hits(Tool t){return prefs.getInt("hits."+t.target.getSimpleName(),0);}
    void launch(Tool t){
        if(!SessionGuard.unlocked)return;
        if(prefs.getBoolean("frequency",false))prefs.edit().putInt("hits."+t.target.getSimpleName(),hits(t)+1).apply();
        Intent next=new Intent(this,t.target);
        if(t.id.equals("universal_file_hub"))next.putExtra("pick",true);
        if(t.mime.isEmpty()){startActivity(next);return;}
        String[] types=t.mime.split(",");
        Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType(types.length>1?"*/*":types[0])
            .addCategory(Intent.CATEGORY_OPENABLE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if(types.length>1)pick.putExtra(Intent.EXTRA_MIME_TYPES,types);
        if(t.id.equals("pdf_merge"))pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
        pending=t.id;
        try{startActivityForResult(pick,PICK);}catch(ActivityNotFoundException e){pending=null;failed();}
    }
    void failed(){Toast.makeText(this,R.string.open_failed,Toast.LENGTH_SHORT).show();}
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code!=PICK)return;
        Tool t=find(pending);pending=null;
        if(t==null||result!=RESULT_OK||data==null||!SessionGuard.unlocked)return;
        boolean merge=t.id.equals("pdf_merge");
        ClipData clip=data.getClipData();
        if(merge&&(clip==null||clip.getItemCount()<2)){failed();return;}
        Uri u=clip!=null&&clip.getItemCount()>0?clip.getItemAt(0).getUri():data.getData();
        if(u==null||!"content".equals(u.getScheme())){failed();return;}
        Intent next=new Intent(this,t.target).setData(u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if(merge){
            for(int i=0;i<clip.getItemCount();i++){
                Uri file=clip.getItemAt(i).getUri();
                if(file==null||!"content".equals(file.getScheme())){failed();return;}
            }
            next.setClipData(clip);next.putExtra("merge",true);}
        try{startActivity(next);}catch(SecurityException e){failed();}
    }
    Dashboard dashboard;
    @Override protected void onStop(){
        if(dashboard!=null) dashboard.dismiss();
        super.onStop();
    }
    AlertDialog options;
    void menu(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16),dp(10),dp(16),dp(16));
        ScrollView scroller=new ScrollView(this);scroller.addView(box);
        AlertDialog dialog=new AlertDialog.Builder(this).setView(scroller).create();
        String[] items={tr("اللغة  ·  English","Language  ·  العربية"),getString(R.string.about_button),
            tr("مسح سجل الاستخدام","Clear history"),tr("قفل وخروج","Lock and exit"),
            tr("الأمان والخصوصية","Security and privacy"),tr("قفل الآن","Lock now"),
            tr("المظهر","Appearance"),tr("حول البرنامج","About application")};
        CheckBox opt=new CheckBox(this);opt.setText(tr("تذكّر الأدوات المتكررة","Remember frequent tools"));
        opt.setChecked(prefs.getBoolean("frequency",false));box.addView(opt);
        opt.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean("frequency",on).apply();if(!on)clear(false);render();});
        for(int i=0;i<items.length;i++){
            int action=i;Button b=new Button(this);box.addView(b);b.setText(items[i]);
            if(i==3)b.setId(R.id.hubExit);
            b.setOnClickListener(v->{dialog.dismiss();
                if(action==0){prefs.edit().putString("ui_language",ar?"en":"ar").apply();recreate();}
                if(action==1)startActivity(new Intent(this,AboutActivity.class));
                if(action==2){clear(true);render();}
                if(action==3)exit();
                if(action==4)security();
                if(action==5){
                    SessionGuard.unlocked=false;
                    getWindow().getDecorView().setVisibility(View.INVISIBLE);
                    startActivity(new Intent(this,LockActivity.class));
                }
                if(action==6)appearance();
                if(action==7)ToolGuide.show(this,null);
            });
        }
        UiPolish.styleTree(box);options=dialog;dialog.show();
    }
    private void security(){
        SharedPreferences lock=getSharedPreferences("nexvary_lock",MODE_PRIVATE);
        int current=SessionGuard.seconds(lock.getInt(SessionGuard.TIMEOUT,SessionGuard.LEGACY_SECONDS));
        int[] durations={SessionGuard.LEGACY_SECONDS,300,600,SessionGuard.NEW_SECONDS,7200};
        String[] labels=ar?new String[]{"٣٠ ثانية","٥ دقائق","١٠ دقائق","٣٠ دقيقة","ساعتان"}
                :new String[]{"30 seconds","5 minutes","10 minutes","30 minutes","2 hours"};
        int selected=0;
        for(int i=0;i<durations.length;i++)if(current==durations[i])selected=i;
        new AlertDialog.Builder(this)
                .setTitle(tr("القفل التلقائي بعد مغادرة التطبيق","Auto-lock after leaving the app"))
                .setSingleChoiceItems(labels,selected,(dialog,index)->{
                    lock.edit().putInt(SessionGuard.TIMEOUT,durations[index]).apply();
                    dialog.dismiss();
                }).setNegativeButton(android.R.string.cancel,null).show();
    }
    private void appearance(){
        String[] labels=ar?new String[]{"حسب النظام","فاتح","داكن","أسود AMOLED"}
                :new String[]{"Follow system","Light","Dark","AMOLED black"};
        new AlertDialog.Builder(this).setTitle(tr("المظهر","Appearance"))
                .setSingleChoiceItems(labels,prefs.getInt("appearance",0),(dialog,index)->{
                    dialog.dismiss();
                    prefs.edit().putInt("appearance",index).apply();
                    recreate();
                }).setNegativeButton(android.R.string.cancel,null).show();
    }
    void clear(boolean recent){
        SharedPreferences.Editor e=prefs.edit();
        if(recent)e.remove("recent");
        for(String k:prefs.getAll().keySet())if(k.startsWith("hits."))e.remove(k);
        e.apply();
    }
    void exit(){SessionGuard.unlocked = false;finishAffinity();}
    @Override public void onBackPressed(){
        if(search.length()>0||search.hasFocus())select(tab);
        else if(tab!=0)select(0);
        else exit();
    }
}
