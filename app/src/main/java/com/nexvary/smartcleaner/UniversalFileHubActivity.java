package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.content.*;import android.net.*;import android.view.*;import android.widget.*;import java.util.*;
public class UniversalFileHubActivity extends BaseActivity{
 static final int PICK=7001;LinearLayout recent,fav;Uri current;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_universal_file_hub);recent=findViewById(R.id.recentFiles);fav=findViewById(R.id.favoriteFiles);
 findViewById(R.id.pickAnyFile).setOnClickListener(v->pick());findViewById(R.id.openSafeFile).setOnClickListener(v->{if(current!=null){Intent i=new Intent(this,SafeOpenActivity.class);i.setData(current);startActivity(i);}});
 findViewById(R.id.favoriteCurrent).setOnClickListener(v->{if(current!=null){FileHubStore.toggleFav(this,current.toString(),FileTypeUtils.displayName(this,current));render();}});
 CheckBox reveal=new CheckBox(this);reveal.setText(UiPolish.arabic(recent)?"عرض الأسماء":"Show names");
 reveal.setChecked(getSharedPreferences("file_hub",0).getBoolean("showNames",false));
 reveal.setOnCheckedChangeListener((v,on)->{getSharedPreferences("file_hub",0).edit().putBoolean("showNames",on).apply();render();});
 ((ViewGroup)recent.getParent()).addView(reveal,2);render();
 if(b==null&&getIntent().getBooleanExtra("pick",false))pick();
 if(b!=null)current=b.getParcelable("current");}
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putParcelable("current",current);}
 void pick(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,PICK);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==PICK&&c==RESULT_OK&&d!=null&&d.getData()!=null){current=d.getData();try{persist(current,d.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}FileHubStore.recent(this,current.toString(),FileTypeUtils.displayName(this,current));render();Intent i=new Intent(this,SafeOpenActivity.class);i.setData(current);startActivity(i);}}
 void render(){
 boolean visible=getSharedPreferences("file_hub",0).getBoolean("showNames",false);
 ((View)recent.getParent()).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
 recent.setVisibility(visible?View.VISIBLE:View.GONE);fav.setVisibility(visible?View.VISIBLE:View.GONE);
 if(!visible){recent.removeAllViews();fav.removeAllViews();return;}recent.removeAllViews();fav.removeAllViews();String x=FileHubStore.recent(this);if(x.isEmpty())add(recent,getString(R.string.no_recent),null);else for(String s:x.split("\n"))row(recent,s);Set<String>fs=FileHubStore.fav(this);if(fs.isEmpty())add(fav,getString(R.string.no_favorites),null);else for(String s:fs)row(fav,s);}
 void row(LinearLayout box,String s){int k=s.indexOf('|');if(k<0)return;Uri u=Uri.parse(s.substring(0,k));String n=s.substring(k+1);add(box,n,u);}
 void add(LinearLayout box,String text,Uri u){TextView t=new TextView(this);t.setText(text);t.setTextColor(getColor(R.color.white));t.setTextSize(15);t.setMinHeight(UiPolish.dp(t,48));t.setGravity(Gravity.CENTER_VERTICAL);t.setPadding(16,16,16,16);t.setBackgroundResource(R.drawable.bg_chip);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,8);t.setLayoutParams(lp);if(u!=null)t.setOnClickListener(v->{current=u;Intent i=new Intent(this,SafeOpenActivity.class);i.setData(u);startActivity(i);});box.addView(t);}
 @Override protected void onResume(){super.onResume();if(recent!=null)render();}
}