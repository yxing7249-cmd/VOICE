package com.nexus.voicereceiver;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.media.AudioManager;
import org.json.JSONObject;
import java.net.*;
import java.io.*;

public class ReceiverService extends Service {
    volatile boolean running=false;
    ServerSocket server;
    @Override public int onStartCommand(Intent i,int f,int id) {
        if(!running) { running=true; new Thread(this::serve,"NexusHttpServer").start(); }
        return START_STICKY;
    }
    void serve() {
        try {
            server=new ServerSocket(8765);
            while(running) {
                Socket s=server.accept();
                new Thread(() -> handle(s)).start();
            }
        } catch(Exception e) { running=false; }
    }
    void handle(Socket s) {
        try {
            s.setSoTimeout(3000);
            BufferedReader r=new BufferedReader(new InputStreamReader(s.getInputStream(),"UTF-8"));
            String line=r.readLine(); if(line==null){s.close();return;}
            int len=0; String h;
            while((h=r.readLine())!=null && !h.isEmpty()) {
                if(h.toLowerCase().startsWith("content-length:")) len=Integer.parseInt(h.substring(15).trim());
            }
            char[] buf=new char[Math.max(0,Math.min(len,8192))];
            int got=0; while(got<buf.length){int n=r.read(buf,got,buf.length-got); if(n<0)break;got+=n;}
            String body=new String(buf,0,got);
            JSONObject j=new JSONObject(body);
            String action=j.optString("action"), value=j.optString("value");
            runOnUiThreadSafe(action,value);
            byte[] response="{\"ok\":true}".getBytes("UTF-8");
            OutputStream out=s.getOutputStream();
            out.write(("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: "+response.length+"\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
            out.write(response); out.flush(); s.close();
        } catch(Exception e) { try{s.close();}catch(Exception ignored){} }
    }
    void runOnUiThreadSafe(String a,String v) {
        android.os.Handler h=new android.os.Handler(getMainLooper());
        h.post(() -> execute(a,v));
    }
    void execute(String a,String v) {
        if(a.equals("ping")) return;
        if(a.equals("voice")) { parseVoice(v); return; }
        if(a.equals("text")) { NexusImeService.commitRemoteText(v); return; }
        if(a.equals("volume_up") || a.equals("volume_down") || a.equals("mute")) {
            AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);
            if(a.equals("volume_up")) am.adjustStreamVolume(AudioManager.STREAM_MUSIC,AudioManager.ADJUST_RAISE,0);
            else if(a.equals("volume_down")) am.adjustStreamVolume(AudioManager.STREAM_MUSIC,AudioManager.ADJUST_LOWER,0);
            else am.adjustStreamVolume(AudioManager.STREAM_MUSIC,AudioManager.ADJUST_TOGGLE_MUTE,0);
            return;
        }
        if(a.equals("assistant")) { launchAssistant(); return; }
        if(a.equals("settings")) { launch("com.android.settings"); return; }
        if(a.equals("back")) NexusAccessibilityService.perform(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK);
        if(a.equals("home")) NexusAccessibilityService.perform(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME);
        if(a.equals("up")||a.equals("down")||a.equals("left")||a.equals("right")||a.equals("ok")) {
            // Directional key injection is restricted for ordinary third-party apps.
            // Use the TV's accessibility focus or a privileged/system bridge for full D-pad injection.
            android.util.Log.i("NEXUS","D-pad command received: "+a);
        }
    }
    void parseVoice(String v) {
        String x=v.toLowerCase();
        if(x.contains("返回")||x.contains("后退")) execute("back","");
        else if(x.contains("主页")||x.contains("桌面")) execute("home","");
        else if(x.contains("音量加")||x.contains("大声")) execute("volume_up","");
        else if(x.contains("音量减")||x.contains("小声")) execute("volume_down","");
        else if(x.contains("静音")) execute("mute","");
        else if(x.contains("设置")) execute("settings","");
        else if(x.contains("assistant")||x.contains("语音助手")||x.contains("谷歌助手")) execute("assistant","");
        else if(x.startsWith("打开 ")) {
            String name=x.substring(3).trim();
            if(name.contains("youtube")) launch("com.google.android.youtube.tv");
            else if(name.contains("netflix")) launch("com.netflix.ninja");
        } else {
            String q=v.replaceFirst("^(搜索|查找)\\s*","");
            NexusImeService.commitRemoteText(q);
        }
    }
    void launch(String pkg) {
        try {
            Intent i=getPackageManager().getLaunchIntentForPackage(pkg);
            if(i!=null){i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);}
        } catch(Exception ignored){}
    }
    void launchAssistant() {
        String[] pkgs={"com.google.android.katniss","com.google.android.googlequicksearchbox"};
        for(String p:pkgs) {
            try {
                Intent i=getPackageManager().getLaunchIntentForPackage(p);
                if(i!=null){i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);return;}
            } catch(Exception ignored){}
        }
        android.util.Log.w("NEXUS","No launchable Google Assistant activity found on this firmware");
    }
    @Override public void onDestroy(){running=false;try{if(server!=null)server.close();}catch(Exception ignored){}super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
