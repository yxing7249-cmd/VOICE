package com.nexus.voicereceiver;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

public class NexusAccessibilityService extends AccessibilityService {
    static NexusAccessibilityService instance;
    @Override public void onServiceConnected(){instance=this;}
    @Override public void onAccessibilityEvent(AccessibilityEvent e){}
    @Override public void onInterrupt(){}
    @Override public void onDestroy(){instance=null;super.onDestroy();}
    public static boolean perform(int action) {
        return instance!=null && instance.performGlobalAction(action);
    }
}
