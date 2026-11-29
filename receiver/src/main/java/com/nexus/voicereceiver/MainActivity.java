package com.nexus.voicereceiver;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.Context;
import android.net.wifi.WifiManager;
import android.text.format.Formatter;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    TextView info;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l=new LinearLayout(this); l.setPadding(24,24,24,24);
        l.setOrientation(LinearLayout.VERTICAL); l.setGravity(Gravity.CENTER);
        l.setBackgroundColor(0xff101820);
        TextView t=new TextView(this); t.setText("NEXUS VOICE RECEIVER"); t.setTextSize(23); t.setTextColor(-1); l.addView(t);
        info=new TextView(this); info.setTextColor(0xffb7d7ff); info.setTextSize(18); l.addView(info);
        Button start=new Button(this); start.setText("启动电视接收服务"); l.addView(start);
        start.setOnClickListener(v -> { startService(new Intent(this,ReceiverService.class)); showInfo(); });
        Button acc=new Button(this); acc.setText("开启无障碍遥控权限"); l.addView(acc);
        acc.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Button ime=new Button(this); ime.setText("开启 NEXUS 文字输入法"); l.addView(ime);
        ime.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        setContentView(l); startService(new Intent(this,ReceiverService.class)); showInfo();
    }
    void showInfo() {
        String ip="请连接 Wi-Fi";
        try {
            WifiManager wm=(WifiManager)getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            ip=Formatter.formatIpAddress(wm.getConnectionInfo().getIpAddress());
            if ("0.0.0.0".equals(ip)) ip="请连接 Wi-Fi";
        } catch(Exception ignored){}
        info.setText("电视 IP： "+ip+"\n端口：8765\n请在手机端输入此 IP");
    }
}
