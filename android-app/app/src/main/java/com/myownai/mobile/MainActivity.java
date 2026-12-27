package com.myownai.mobile;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int AUDIO_PERMISSION_REQUEST = 41;
    private static final int BG = 0xFF070A12, PANEL = 0xFF111827, BLUE = 0xFF55C8FF, SILVER = 0xFFE7F0FA, MUTED = 0xFF91A3B8;
    private EditText commandInput;
    private TextView status;
    private SpeechRecognizer speechRecognizer;
    private List<ResolveInfo> launchableApps = new ArrayList<>();

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        loadApps();
        buildScreen();
        status.setText("PRIVATE ASSISTANT  •  READY");
    }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private GradientDrawable gradient(int top, int bottom, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{top,bottom});
        d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }
    private LinearLayout.LayoutParams full(int height) { return new LinearLayout.LayoutParams(-1,height); }
    private Button action(String value, boolean primary) {
        Button b = new Button(this); b.setText(value); b.setAllCaps(false); b.setTextSize(14);
        b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        b.setTextColor(primary ? 0xFF06111D : SILVER);
        b.setBackground(gradient(primary ? 0xFFB8ECFF : 0xFF263B55, primary ? 0xFF48B9F5 : 0xFF111B2B, primary ? 0xFFB8ECFF : 0xFF42617F,16));
        b.setElevation(dp(primary ? 8 : 4));
        return b;
    }
    private void buildScreen() {
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        scroll.setBackground(gradient(0xFF0B1424,0xFF05070D,0,0));
        LinearLayout root = new LinearLayout(this); root.setOrientation(1);
        root.setPadding(dp(22),dp(22),dp(22),dp(28));
        TextView binary = text("1 0 1 0 1 0 1 0 1 0 1 0 1 0 1 0\n0 1 0 1 0 1 0 1 0 1 0 1 0 1 0 1",12,0x3355C8FF,true);
        binary.setLetterSpacing(.24f); binary.setGravity(Gravity.CENTER); root.addView(binary,full(dp(44)));

        LinearLayout brand = new LinearLayout(this); brand.setGravity(Gravity.CENTER_VERTICAL);
        TextView emblem = text("M",27,0xFF06111D,true); emblem.setGravity(Gravity.CENTER);
        emblem.setBackground(gradient(0xFFEAF8FF,0xFF4BB8F2,0xFFBDEBFF,19)); emblem.setElevation(dp(12));
        brand.addView(emblem,new LinearLayout.LayoutParams(dp(58),dp(58)));
        LinearLayout titles = new LinearLayout(this); titles.setOrientation(1); titles.setPadding(dp(14),0,0,0);
        titles.addView(text("MY OWN AI",22,SILVER,true));
        TextView sub = text("PRIVATE INTELLIGENCE  /  LOCAL FIRST",10,BLUE,true); sub.setLetterSpacing(.12f); titles.addView(sub);
        brand.addView(titles); LinearLayout.LayoutParams bp=full(-2); bp.topMargin=dp(10); root.addView(brand,bp);

        LinearLayout hero = new LinearLayout(this); hero.setOrientation(1);
        hero.setPadding(dp(20),dp(22),dp(20),dp(20));
        hero.setBackground(gradient(0xFF1B2D45,0xFF0C1422,0x6655C8FF,25)); hero.setElevation(dp(12));
        LinearLayout.LayoutParams hp=full(-2); hp.topMargin=dp(28); root.addView(hero,hp);
        TextView eyebrow=text("VOICE + TEXT CONTROL",10,BLUE,true); eyebrow.setLetterSpacing(.16f); hero.addView(eyebrow);
        TextView headline=text("Your phone.\nYour command.",29,SILVER,true);
        LinearLayout.LayoutParams hdp=full(-2); hdp.topMargin=dp(10); hero.addView(headline,hdp);
        TextView intro=text("Open an installed app by typing its name or speaking a command. Your app list stays hidden.",14,MUTED,false);
        LinearLayout.LayoutParams ip=full(-2); ip.topMargin=dp(10); hero.addView(intro,ip);

        commandInput=new EditText(this); commandInput.setSingleLine(true); commandInput.setTextSize(16);
        commandInput.setTextColor(SILVER); commandInput.setHintTextColor(0xFF71859C);
        commandInput.setHint("Say or type: Open Gmail"); commandInput.setPadding(dp(16),dp(13),dp(16),dp(13));
        commandInput.setBackground(gradient(0xFF080F1B,0xFF101D2D,0x6655C8FF,15));
        LinearLayout.LayoutParams cp=full(dp(56)); cp.topMargin=dp(22); hero.addView(commandInput,cp);

        Button open=action("OPEN APP   ↗",true); LinearLayout.LayoutParams op=full(dp(54)); op.topMargin=dp(13); hero.addView(open,op);
        open.setOnClickListener(v->handleCommand(commandInput.getText().toString()));
        Button voice=action("◉   SPEAK COMMAND",false); LinearLayout.LayoutParams vp=full(dp(52)); vp.topMargin=dp(10); hero.addView(voice,vp);
        voice.setOnClickListener(v->startVoiceCommand());

        status=text("PRIVATE ASSISTANT  •  READY",12,BLUE,true); status.setGravity(Gravity.CENTER);
        status.setPadding(0,dp(16),0,dp(2)); hero.addView(status,full(-2));

        LinearLayout chat=new LinearLayout(this); chat.setOrientation(1); chat.setPadding(dp(18),dp(17),dp(18),dp(17));
        chat.setBackground(gradient(0xFF17263B,0xFF0B1320,0x554F85B5,20)); chat.setElevation(dp(7));
        LinearLayout.LayoutParams chp=full(-2); chp.topMargin=dp(18); root.addView(chat,chp);
        chat.addView(text("LOCAL AI CORE",10,BLUE,true));
        chat.addView(text("Talk with your private AI",19,SILVER,true));
        TextView chatInfo=text("Load a compatible model to start on-device conversations.",12,MUTED,false);
        LinearLayout.LayoutParams cip=full(-2); cip.topMargin=dp(5); chat.addView(chatInfo,cip);
        Button localChat=action("OPEN LOCAL AI CHAT   →",false);
        LinearLayout.LayoutParams lp=full(dp(50)); lp.topMargin=dp(14); chat.addView(localChat,lp);
        localChat.setOnClickListener(v->startActivity(new Intent(this,LocalChatActivity.class)));

        TextView footer=text("10101010  •  PRIVATE BY DESIGN  •  NO AI SERVER",10,0xFF6F8CA8,true);
        footer.setGravity(Gravity.CENTER); footer.setLetterSpacing(.08f);
        LinearLayout.LayoutParams fp=full(-2); fp.topMargin=dp(25); root.addView(footer,fp);
        scroll.addView(root); setContentView(scroll);
    }
    private void loadApps() {
        Intent query=new Intent(Intent.ACTION_MAIN,null); query.addCategory(Intent.CATEGORY_LAUNCHER);
        if(Build.VERSION.SDK_INT>=33) launchableApps=getPackageManager().queryIntentActivities(query,PackageManager.ResolveInfoFlags.of(0));
        else launchableApps=getPackageManager().queryIntentActivities(query,0);
        List<ResolveInfo> filtered=new ArrayList<>();
        for(ResolveInfo r:launchableApps) if(r.activityInfo!=null&&!getPackageName().equals(r.activityInfo.packageName)) filtered.add(r);
        launchableApps=filtered;
        Collections.sort(launchableApps,new Comparator<ResolveInfo>() { public int compare(ResolveInfo a,ResolveInfo b) {
            return String.valueOf(a.loadLabel(getPackageManager())).compareToIgnoreCase(String.valueOf(b.loadLabel(getPackageManager()))); }});
    }
    private String clean(String s) {
        return Normalizer.normalize(s==null?"":s,Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+"," ").trim().replaceAll("\\s+"," ");
    }
    private void handleCommand(String raw) {
        String command=clean(raw).replaceFirst("^(please )?(can you )?","");
        if(command.startsWith("open ")) command=command.substring(5).trim();
        else if(command.startsWith("launch ")) command=command.substring(7).trim();
        else if(command.startsWith("start ")) command=command.substring(6).trim();
        else { status.setText("TRY: OPEN WHATSAPP"); return; }
        command=command.replaceFirst("^(my|the) ","").replaceFirst(" app$","").trim();
        if(command.isEmpty()){status.setText("TYPE AN APP NAME FIRST");return;}
        ResolveInfo best=null; String bestName=null; int bestScore=0; boolean tie=false;
        for(ResolveInfo info:launchableApps){String name=String.valueOf(info.loadLabel(getPackageManager()));String candidate=clean(name);
            int score=candidate.equals(command)?100:candidate.startsWith(command)?80:candidate.contains(command)?60:command.contains(candidate)&&candidate.length()>2?40:0;
            if(score>bestScore){best=info;bestName=name;bestScore=score;tie=false;}else if(score>0&&score==bestScore)tie=true;}
        if(best==null){status.setText("NO MATCH  •  CHECK THE APP NAME");return;}
        if(tie&&bestScore<100){status.setText("MORE THAN ONE MATCH  •  TRY A FULL NAME");return;}
        launch(best.activityInfo.packageName,bestName);
    }
    private void launch(String packageName,String name) {
        try{Intent i=getPackageManager().getLaunchIntentForPackage(packageName);
            if(i==null){status.setText("ANDROID CANNOT OPEN "+name.toUpperCase(Locale.ROOT));return;}
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);status.setText("OPENING  •  "+name.toUpperCase(Locale.ROOT));
        }catch(SecurityException e){status.setText("ANDROID BLOCKED THIS APP");}
    }
    private void startVoiceCommand() {
        if(Build.VERSION.SDK_INT<33||!SpeechRecognizer.isOnDeviceRecognitionAvailable(this)){status.setText("ON-DEVICE VOICE UNAVAILABLE  •  TYPE INSTEAD");return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},AUDIO_PERMISSION_REQUEST);return;}
        if(speechRecognizer!=null)speechRecognizer.destroy();speechRecognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener(){
            @Override public void onReadyForSpeech(Bundle b){status.setText("LISTENING…");}
            @Override public void onBeginningOfSpeech(){} @Override public void onRmsChanged(float v){}
            @Override public void onBufferReceived(byte[] b){} @Override public void onEndOfSpeech(){status.setText("RECOGNIZING ON THIS PHONE…");}
            @Override public void onError(int e){status.setText("VOICE ERROR  •  TYPE THE COMMAND");}
            @Override public void onResults(Bundle b){ArrayList<String> m=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(m!=null&&!m.isEmpty()){commandInput.setText(m.get(0));handleCommand(m.get(0));}else status.setText("DID NOT CATCH THAT  •  TRY AGAIN");}
            @Override public void onPartialResults(Bundle b){} @Override public void onEvent(int e,Bundle b){}
        });
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,Locale.getDefault());i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);speechRecognizer.startListening(i);
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==AUDIO_PERMISSION_REQUEST&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startVoiceCommand();else if(r==AUDIO_PERMISSION_REQUEST)status.setText("MICROPHONE DENIED  •  TEXT STILL WORKS");}
    @Override protected void onDestroy(){if(speechRecognizer!=null){speechRecognizer.destroy();speechRecognizer=null;}super.onDestroy();}
}
