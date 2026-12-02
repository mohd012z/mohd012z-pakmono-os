package com.pakmono.os;
import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.os.StatFs;
import android.app.ActivityManager;
import android.graphics.Color;
import android.widget.*;
import android.view.View;
public final class MainActivity extends Activity {
 private LinearLayout panel;
 private TextView state;
 private void label(String text,int size){TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(Color.WHITE);v.setPadding(0,12,0,12);panel.addView(v);}
 private void button(String text,Runnable action){Button b=new Button(this);b.setText(text);b.setOnClickListener(v->action.run());panel.addView(b);}
 @Override public void onCreate(Bundle b){super.onCreate(b);ScrollView s=new ScrollView(this);panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(32,64,32,48);panel.setBackgroundColor(0xff101526);s.addView(panel);setContentView(s);
 label("PAKMONO OS",30);label("V0.1 • Runtime research host",16);
 ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();getSystemService(ActivityManager.class).getMemoryInfo(m);
 label("Android "+Build.VERSION.RELEASE+" | "+String.join(", ",Build.SUPPORTED_ABIS),16);
 label("Available RAM: "+m.availMem/1048576+" MiB | Storage: "+new StatFs(getFilesDir().getPath()).getAvailableBytes()/1048576+" MiB",16);
 state=new TextView(this);state.setTextColor(0xff66ddff);state.setText("Backend unavailable — guest boot disabled");panel.addView(state);
 button("Unrooted guest",()->state.setText("Unrooted configuration selected. No verified backend."));
 button("Rooted lab guest",()->state.setText("Rooted guest configuration selected. No host privileges requested; backend required."));
 button("Guardrail / Softrail",()->state.setText("Guardrail: boot blocked without backend. Softrail: no runtime to recover."));
 button("Image manager",()->state.setText("No verified compatible guest image installed."));
 }
}
