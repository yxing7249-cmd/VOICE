package com.nexus.voiceremote;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.speech.RecognizerIntent;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.OutputStream;
import java.util.*;

public class MainActivity extends Activity {
    EditText ipBox, textBox;
    TextView status;
    String host = "";
    static final int SPEECH = 41;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(22,22,22,22);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xff101820);

        TextView title = new TextView(this);
        title.setText("NEXUS VOICE REMOTE");
        title.setTextSize(24); title.setTextColor(0xffffffff);
        root.addView(title);

        ipBox = new EditText(this); ipBox.setSingleLine(true);
        ipBox.setHint("电视 IP，例如 192.168.1.20");
        ipBox.setTextColor(0xff000000); ipBox.setHintTextColor(0xff666666);
        root.addView(ipBox, new LinearLayout.LayoutParams(-1, -2));

        Button connect = button("连接电视");
        root.addView(connect);
        connect.setOnClickListener(v -> { host = ipBox.getText().toString().trim(); send("ping", ""); });

        status = new TextView(this); status.setTextColor(0xffb7d7ff);
        status.setText("请先在电视端打开 NEXUS VOICE RECEIVER");
        root.addView(status);

        GridLayout pad = new GridLayout(this); pad.setColumnCount(3);
        addKey(pad, "", ""); addKey(pad, "▲", "up"); addKey(pad, "返回", "back");
        addKey(pad, "◀", "left"); addKey(pad, "确定", "ok"); addKey(pad, "▶", "right");
        addKey(pad, "主页", "home"); addKey(pad, "▼", "down"); addKey(pad, "设置", "settings");
        root.addView(pad);

        LinearLayout row = new LinearLayout(this);
        Button volDown = button("音量 −"), mute = button("静音"), volUp = button("音量 +");
        row.addView(volDown, new LinearLayout.LayoutParams(0,-2,1));
        row.addView(mute, new LinearLayout.LayoutParams(0,-2,1));
        row.addView(volUp, new LinearLayout.LayoutParams(0,-2,1));
        root.addView(row);
        volDown.setOnClickListener(v -> send("volume_down",""));
        mute.setOnClickListener(v -> send("mute",""));
        volUp.setOnClickListener(v -> send("volume_up",""));

        Button assistant = button("唤起电视 Google Assistant");
        root.addView(assistant);
        assistant.setOnClickListener(v -> send("assistant",""));

        Button voice = button("🎙 语音命令");
        root.addView(voice);
        voice.setOnClickListener(v -> startVoice());

        textBox = new EditText(this); textBox.setSingleLine(true);
        textBox.setHint("输入要发送到电视的文字");
        root.addView(textBox);
        Button sendText = button("发送文字");
        root.addView(sendText);
        sendText.setOnClickListener(v -> send("text", textBox.getText().toString()));

        setContentView(root);
    }

    Button button(String s) {
        Button b = new Button(this); b.setText(s); return b;
    }
    void addKey(GridLayout g, String label, String action) {
        Button b = button(label.isEmpty() ? " " : label);
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = 0; p.height = -2; p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED,1f);
        g.addView(b,p);
        if (!action.isEmpty()) b.setOnClickListener(v -> send(action,""));
    }
    void startVoice() {
        try {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN");
            i.putExtra(RecognizerIntent.EXTRA_PROMPT, "请说出电视遥控命令");
            startActivityForResult(i, SPEECH);
        } catch (Exception e) { status.setText("此手机没有可用的语音识别服务"); }
    }
    @Override protected void onActivityResult(int r,int c,Intent d) {
        super.onActivityResult(r,c,d);
        if (r==SPEECH && c==RESULT_OK && d!=null) {
            ArrayList<String> a=d.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (a!=null && !a.isEmpty()) {
                String phrase=a.get(0); status.setText("识别：" + phrase);
                send("voice", phrase);
            }
        }
    }
    void send(String action, String value) {
        if (host.isEmpty()) host=ipBox.getText().toString().trim();
        if (host.isEmpty()) { status.setText("请先输入电视 IP 地址"); return; }
        final String h=host;
        new Thread(() -> {
            HttpURLConnection c=null;
            try {
                URL u=new URL("http://"+h+":8765/cmd");
                c=(HttpURLConnection)u.openConnection();
                c.setRequestMethod("POST"); c.setConnectTimeout(2500); c.setReadTimeout(2500);
                c.setDoOutput(true); c.setRequestProperty("Content-Type","application/json; charset=utf-8");
                JSONObject j=new JSONObject(); j.put("action",action); j.put("value",value);
                byte[] data=j.toString().getBytes("UTF-8");
                c.setFixedLengthStreamingMode(data.length);
                OutputStream out=c.getOutputStream(); out.write(data); out.close();
                int code=c.getResponseCode();
                runOnUiThread(() -> status.setText(code>=200 && code<300 ? "已发送：" + action : "电视返回错误：" + code));
            } catch(Exception e) {
                runOnUiThread(() -> status.setText("连接失败：请检查电视 IP、同一 Wi-Fi 和接收服务"));
            } finally { if(c!=null)c.disconnect(); }
        }).start();
    }
}
