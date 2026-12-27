package com.myownai.mobile;

import android.accessibilityservice.AccessibilityService;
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
        // Keep the manifest's minimal accessibility configuration.
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {}
    @Override public void onInterrupt() {}
    @Override public void onDestroy(){ if(instance==this)instance=null; super.onDestroy(); }

    public boolean back(){ return performGlobalAction(GLOBAL_ACTION_BACK); }
    public boolean home(){ return performGlobalAction(GLOBAL_ACTION_HOME); }
    public boolean notifications(){ return performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS); }
    public boolean quickSettings(){ return performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS); }

    private void recycleQueue(ArrayDeque<AccessibilityNodeInfo> q) {
        while(!q.isEmpty()) {
            AccessibilityNodeInfo node=q.removeFirst();
            if(node!=null) node.recycle();
        }
    }

    private AccessibilityNodeInfo clickableAncestor(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo current=AccessibilityNodeInfo.obtain(node);
        while(current!=null) {
            if(current.isClickable()) return current;
            AccessibilityNodeInfo parent=current.getParent();
            current.recycle();
            current=parent;
        }
        return null;
    }

    public boolean scroll(boolean forward){
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null)return false;
        ArrayDeque<AccessibilityNodeInfo> q=new ArrayDeque<>();
        q.add(root);
        try{
            while(!q.isEmpty()){
                AccessibilityNodeInfo n=q.removeFirst();
                try{
                    if(n.isScrollable() && n.isEnabled()){
                        if(n.performAction(forward?AccessibilityNodeInfo.ACTION_SCROLL_FORWARD:AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) return true;
                    }
                    for(int i=0;i<n.getChildCount();i++){
                        AccessibilityNodeInfo child=n.getChild(i);
                        if(child!=null)q.addLast(child);
                    }
                }finally{ n.recycle(); }
            }
        }finally{ recycleQueue(q); }
        return false;
    }

    public boolean clickText(String phrase){
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null)return false;
        String wanted=phrase==null?"":phrase.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+"," ");
        if(wanted.isEmpty()){root.recycle();return false;}
        ArrayDeque<AccessibilityNodeInfo> q=new ArrayDeque<>();
        q.add(root);
        AccessibilityNodeInfo match=null;
        int matches=0;
        try{
            while(!q.isEmpty()){
                AccessibilityNodeInfo n=q.removeFirst();
                try{
                    CharSequence t=n.getText(); CharSequence d=n.getContentDescription();
                    String text=t==null?"":t.toString().toLowerCase(Locale.ROOT).trim().replaceAll("\\s+"," ");
                    String description=d==null?"":d.toString().toLowerCase(Locale.ROOT).trim().replaceAll("\\s+"," ");
                    boolean exact=n.isVisibleToUser()&&n.isEnabled()&&(wanted.equals(text)||wanted.equals(description));
                    if(exact){
                        AccessibilityNodeInfo candidate=clickableAncestor(n);
                        if(candidate!=null){
                            matches++;
                            if(matches==1) match=candidate;
                            else candidate.recycle();
                        }
                    }
                    for(int i=0;i<n.getChildCount();i++){
                        AccessibilityNodeInfo child=n.getChild(i);
                        if(child!=null)q.addLast(child);
                    }
                }finally{n.recycle();}
            }
        }finally{recycleQueue(q);}
        if(matches!=1||match==null){if(match!=null)match.recycle();return false;}
        try{return match.performAction(AccessibilityNodeInfo.ACTION_CLICK);}
        finally{match.recycle();}
    }

    public boolean typeText(String text){
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null)return false;
        AccessibilityNodeInfo target=null;
        try{
            target=root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
            if(target==null)return false;
            Bundle args=new Bundle();args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,text);
            return target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args);
        }finally{
            if(target!=null)target.recycle();
            root.recycle();
        }
    }

    public String readScreen(){
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null)return "I cannot read this screen.";
        StringBuilder out=new StringBuilder();
        ArrayDeque<AccessibilityNodeInfo> q=new ArrayDeque<>();
        q.add(root);
        try{
            while(!q.isEmpty()&&out.length()<1800){
                AccessibilityNodeInfo n=q.removeFirst();
                try{
                    CharSequence t=n.getText();CharSequence d=n.getContentDescription();
                    String value=t!=null?t.toString():d!=null?d.toString():"";
                    if(!value.trim().isEmpty())out.append(value.trim()).append(". ");
                    for(int i=0;i<n.getChildCount();i++){
                        AccessibilityNodeInfo child=n.getChild(i);
                        if(child!=null)q.addLast(child);
                    }
                }finally{n.recycle();}
            }
        }finally{recycleQueue(q);}
        return out.length()==0?"No readable text found on this screen.":out.toString();
    }
}