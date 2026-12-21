package com.nexvary.smartcleaner;
import android.app.*;import android.os.*;import android.widget.*;import java.util.*;
public class ScamAcademyActivity extends BaseActivity{
 LinearLayout list;
 @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_scam_academy);list=findViewById(R.id.scenarioList);for(ScamScenarioEngine.Scenario s:ScamScenarioEngine.all()){TextView t=new TextView(this);t.setText(getString(R.string.scenario157,s.title,s.signal,s.action));t.setTextColor(getColor(R.color.white));t.setTextSize(15);t.setPadding(18,18,18,18);t.setBackgroundResource(R.drawable.bg_panel);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,0,0,10);t.setLayoutParams(lp);list.addView(t);}}}
