package com.myownai.mobile;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayDeque;
import java.util.Locale;

public final class PhoneControlService extends AccessibilityService {
    private static volatile PhoneControlService instance;
    public static PhoneControlService get(){ return instance; }

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        instance=this;
        AccessibilityServiceInfo info=getServiceInfo();
        if(info!=null){
            info.eventTypes=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                    | AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
                    | AccessibilityEvent.TYPE_VIEW_SCROLLED;
            info.feedbackType=AccessibilityServiceInfo.FEEDBACK_GENERIC;
            info.flags=AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
                    | AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
                    | AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
            info.notificationTimeout=120;
            setServiceInfo(info);
        }
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {}
    @Override public void onInterrupt() {}
    @Override public void onDestroy(){ if(instance==this)instance=null; super.onDestroy(); }

    public boolean back(){ return performGlobalAction(GLOBAL_ACTION_BACK); }
    public boolean home(){ return performGlobalAction(GLOBAL_ACTION_HOME); }
    public boolean notifications(){ return performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS); }
    public boolean quickSettings(){ return performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS); }

    public boolean scroll(boolean forward){
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null)return false;
        try{
            ArrayDeque<AccessibilityNodeInfo> q=new ArrayDeque<>(); q.add(root);
            while(!q.isEmpty()){
                AccessibilityNodeInfo n=q.removeFirst();
                if(n.isScrollable()){
                    boolean ok=n.performAction(forward?AccessibilityNodeInfo.ACTION_SCROLL_FORWARD:AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
                    if(ok)return true;
                }
                for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo c=n.getChild(i);if(c!=null)q.addLast(c);}
            }
        }finally{root.recycle();}
        return false;
    }

    public boolean clickText(String phrase){
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null)return false;
        String wanted=phrase.toLowerCase(Locale.ROOT).trim();
        try{
            ArrayDeque<AccessibilityNodeInfo> q=new ArrayDeque<>();q.add(root);
            while(!q.isEmpty()){
                AccessibilityNodeInfo n=q.removeFirst();
                CharSequence t=n.getText(); CharSequence d=n.getContentDescription();
                String value=((t==null?"":t.toString())+" "+(d==null?"":d.toString())).toLowerCase(Locale.ROOT);
                if(!wanted.isEmpty()&&value.contains(wanted)&&n.isVisibleToUser()&&n.isEnabled()){
                    AccessibilityNodeInfo target=n;
                    while(target!=null&&!target.isClickable())target=target.getParent();
                    if(target!=null){boolean ok=target.performAction(AccessibilityNodeInfo.ACTION_CLICK);if(ok)return true;}
                }
                for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo c=n.getChild(i);if(c!=null)q.addLast(c);}
            }
        }finally{root.recycle();}
        return false;
    }

    public boolean typeText(String text){
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null)return false;
        try{
            AccessibilityNodeInfo target=root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
            if(target==null)return false;
            Bundle args=new Bundle();args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,text);
            return target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args);
        }finally{root.recycle();}
    }

    public String readScreen(){
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null)return "I cannot read this screen.";
        StringBuilder out=new StringBuilder();
        try{
            ArrayDeque<AccessibilityNodeInfo> q=new ArrayDeque<>();q.add(root);
            while(!q.isEmpty()&&out.length()<1800){
                AccessibilityNodeInfo n=q.removeFirst();
                CharSequence t=n.getText();CharSequence d=n.getContentDescription();
                String value=t!=null?t.toString():d!=null?d.toString():"";
                if(!value.trim().isEmpty())out.append(value.trim()).append(". ");
                for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo c=n.getChild(i);if(c!=null)q.addLast(c);}
            }
        }finally{root.recycle();}
        return out.length()==0?"No readable text found on this screen.":out.toString();
    }
}