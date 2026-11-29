package com.nexus.voicereceiver;

import android.inputmethodservice.InputMethodService;
import android.view.View;
import android.view.inputmethod.InputConnection;

public class NexusImeService extends InputMethodService {
    static volatile NexusImeService instance;
    @Override public void onCreate(){super.onCreate();instance=this;}
    @Override public void onDestroy(){instance=null;super.onDestroy();}
    @Override public View onCreateInputView(){return new View(this);}
    public static void commitRemoteText(String text) {
        NexusImeService s=instance;
        if(s!=null) {
            InputConnection ic=s.getCurrentInputConnection();
            if(ic!=null) ic.commitText(text,1);
        }
    }
}
