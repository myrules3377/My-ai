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
import android.view.ViewGroup;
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
    private static final int BG = 0xFF08090D, PANEL = 0xFF141720, GOLD = 0xFFFFC857, MUTED = 0xFF9AA3B2;
    private EditText commandInput;
    private TextView status;
    private LinearLayout appList;
    private SpeechRecognizer speechRecognizer;
    private List<ResolveInfo> launchableApps = new ArrayList<>();

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        buildScreen(); loadApps(); showApps();
        status.setText("Ready · " + launchableApps.size() + " launchable apps found");
    }
    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius);
        if (stroke != 0) d.setStroke(1, stroke); return d;
    }
    private TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private LinearLayout.LayoutParams full(int h) { return new LinearLayout.LayoutParams(-1, h); }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private Button button(String text, boolean primary) {
        Button b = new Button(this); b.setText(text); b.setAllCaps(false); b.setTextSize(14);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD); b.setTextColor(primary ? 0xFF17120A : GOLD);
        b.setBackground(shape(primary ? GOLD : 0xFF222733, primary ? 0 : 0x55FFC857, dp(14))); return b;
    }
    private void buildScreen() {
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(22), dp(24), dp(22), dp(28));
        LinearLayout brand = new LinearLayout(this); brand.setGravity(Gravity.CENTER_VERTICAL);
        TextView mark = label("✦", 30, GOLD, true); mark.setGravity(Gravity.CENTER); mark.setBackground(shape(0xFF28200F, 0x66FFC857, dp(18)));
        brand.addView(mark, new LinearLayout.LayoutParams(dp(54), dp(54)));
        LinearLayout brandText = new LinearLayout(this); brandText.setOrientation(1); brandText.setPadding(dp(13), 0, 0, 0);
        brandText.addView(label("MY OWN AI", 21, Color.WHITE, true)); brandText.addView(label("YOUR PRIVATE PHONE ASSISTANT", 10, GOLD, true)); brand.addView(brandText); root.addView(brand);
        LinearLayout hero = new LinearLayout(this); hero.setOrientation(1); hero.setPadding(dp(20), dp(22), dp(20), dp(20)); hero.setBackground(shape(0xFF171B25, 0x44FFC857, dp(22)));
        LinearLayout.LayoutParams hp = full(-2); hp.topMargin = dp(26); root.addView(hero, hp);
        hero.addView(label("One command. Any app.", 24, Color.WHITE, true));
        TextView intro = label("Tell MY OWN AI what you want to open. It searches apps available on your phone.", 14, MUTED, false);
        LinearLayout.LayoutParams ip = full(-2); ip.topMargin = dp(9); hero.addView(intro, ip);
        commandInput = new EditText(this); commandInput.setSingleLine(true); commandInput.setTextSize(16); commandInput.setTextColor(Color.WHITE);
        commandInput.setHintTextColor(0xFF788292); commandInput.setHint("Try: Open WhatsApp"); commandInput.setPadding(dp(16), dp(14), dp(16), dp(14));
        commandInput.setBackground(shape(0xFF0D1017, 0x553E4655, dp(14))); LinearLayout.LayoutParams cp = full(dp(54)); cp.topMargin = dp(22); hero.addView(commandInput, cp);
        Button open = button("OPEN APP  →", true); LinearLayout.LayoutParams op = full(dp(52)); op.topMargin = dp(12); hero.addView(open, op);
        open.setOnClickListener(v -> handleCommand(commandInput.getText().toString()));
        Button voice = button("◉   SPEAK COMMAND", false); LinearLayout.LayoutParams vp = full(dp(50)); vp.topMargin = dp(9); hero.addView(voice, vp);
        voice.setOnClickListener(v -> startVoiceCommand());
        Button localChat = button("✦   OPEN LOCAL AI CHAT", false); LinearLayout.LayoutParams lp = full(dp(50)); lp.topMargin = dp(9); hero.addView(localChat, lp);
        localChat.setOnClickListener(v -> startActivity(new Intent(this, LocalChatActivity.class)));
        status = label("Loading your apps…", 13, GOLD, false); LinearLayout.LayoutParams sp = full(-2); sp.topMargin = dp(15); hero.addView(status, sp);
        LinearLayout section = new LinearLayout(this); section.setPadding(0, dp(26), 0, dp(12)); section.addView(label("YOUR INSTALLED APPS", 13, Color.WHITE, true)); root.addView(section);
        appList = new LinearLayout(this); appList.setOrientation(1); root.addView(appList, full(-2));
        TextView privacy = label("PRIVATE BY DESIGN  ·  No external AI API  ·  App names are read on this device", 11, MUTED, false);
        privacy.setGravity(Gravity.CENTER); LinearLayout.LayoutParams pp = full(-2); pp.topMargin = dp(22); root.addView(privacy, pp);
        scroll.addView(root); setContentView(scroll);
    }
    private void loadApps() {
        Intent query = new Intent(Intent.ACTION_MAIN, null); query.addCategory(Intent.CATEGORY_LAUNCHER);
        if (Build.VERSION.SDK_INT >= 33) launchableApps = getPackageManager().queryIntentActivities(query, PackageManager.ResolveInfoFlags.of(0));
        else launchableApps = getPackageManager().queryIntentActivities(query, 0);
        List<ResolveInfo> filtered = new ArrayList<>();
        for (ResolveInfo r : launchableApps) if (r.activityInfo != null && !getPackageName().equals(r.activityInfo.packageName)) filtered.add(r);
        launchableApps = filtered;
        Collections.sort(launchableApps, new Comparator<ResolveInfo>() { public int compare(ResolveInfo a, ResolveInfo b) {
            return String.valueOf(a.loadLabel(getPackageManager())).compareToIgnoreCase(String.valueOf(b.loadLabel(getPackageManager()))); }});
    }
    private void showApps() {
        appList.removeAllViews(); int count = Math.min(launchableApps.size(), 30);
        for (int i=0; i<count; i++) { final ResolveInfo info = launchableApps.get(i); final String name = String.valueOf(info.loadLabel(getPackageManager()));
            TextView row = label("▣   " + name + "     ›", 15, Color.WHITE, false); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(dp(16),0,dp(12),0);
            row.setBackground(shape(PANEL,0x332F3745,dp(13))); LinearLayout.LayoutParams p=full(dp(52)); p.bottomMargin=dp(8); appList.addView(row,p);
            row.setOnClickListener(v -> launch(info.activityInfo.packageName,name)); }
        if (count == 0) appList.addView(label("No launchable apps were found.",13,MUTED,false));
        if (launchableApps.size() > count) appList.addView(label("Showing first 30 apps. Use the command box to open another installed app.",11,MUTED,false));
    }
    private String clean(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
            .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim().replaceAll("\\s+", " ");
    }
    private void handleCommand(String raw) {
        String command = clean(raw).replaceFirst("^(please )?(can you )?", "");
        if (command.startsWith("open ")) command=command.substring(5).trim();
        else if (command.startsWith("launch ")) command=command.substring(7).trim();
        else if (command.startsWith("start ")) command=command.substring(6).trim();
        else { status.setText("Try a command like: Open WhatsApp"); return; }
        command=command.replaceFirst("^(my|the) ", "").replaceFirst(" app$", "").trim();
        if (command.isEmpty()) { status.setText("Tell me the app name to open."); return; }
        ResolveInfo best=null; String bestName=null; int bestScore=0; boolean tie=false;
        for (ResolveInfo info : launchableApps) { String name=String.valueOf(info.loadLabel(getPackageManager())); String candidate=clean(name);
            int score=candidate.equals(command)?100:candidate.startsWith(command)?80:candidate.contains(command)?60:command.contains(candidate)&&candidate.length()>2?40:0;
            if(score>bestScore){best=info;bestName=name;bestScore=score;tie=false;} else if(score>0&&score==bestScore) tie=true; }
        if(best==null){status.setText("No installed app matched ‘"+command+"’. Check its app name.");return;}
        if(tie&&bestScore<100){status.setText("Several apps match. Choose the correct one below.");return;}
        launch(best.activityInfo.packageName,bestName);
    }
    private void launch(String packageName,String name) {
        try { Intent i=getPackageManager().getLaunchIntentForPackage(packageName);
            if(i==null){status.setText(name+" has no launcher screen or Android restricts opening it.");return;}
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); status.setText("Opening "+name+"…");
        } catch(SecurityException e){status.setText("Android blocked opening "+name+".");}
    }
    private void startVoiceCommand() {
        if(Build.VERSION.SDK_INT<33||!SpeechRecognizer.isOnDeviceRecognitionAvailable(this)){status.setText("On-device speech recognition unavailable. Type the command instead.");return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},AUDIO_PERMISSION_REQUEST);return;}
        if(speechRecognizer!=null)speechRecognizer.destroy(); speechRecognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener(){
            @Override public void onReadyForSpeech(Bundle b){status.setText("Listening…");} @Override public void onBeginningOfSpeech(){}
            @Override public void onRmsChanged(float v){} @Override public void onBufferReceived(byte[] b){}
            @Override public void onEndOfSpeech(){status.setText("Recognizing on this phone…");}
            @Override public void onError(int e){status.setText("Voice recognition failed ("+e+"). Type the app name instead.");}
            @Override public void onResults(Bundle b){ArrayList<String> m=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(m!=null&&!m.isEmpty()){commandInput.setText(m.get(0));handleCommand(m.get(0));}else status.setText("I didn't catch that. Try again.");}
            @Override public void onPartialResults(Bundle b){} @Override public void onEvent(int e,Bundle b){} });
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,Locale.getDefault());i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);speechRecognizer.startListening(i);
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==AUDIO_PERMISSION_REQUEST&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startVoiceCommand();else if(r==AUDIO_PERMISSION_REQUEST)status.setText("Microphone permission denied. Text commands still work.");}
    @Override protected void onDestroy(){if(speechRecognizer!=null){speechRecognizer.destroy();speechRecognizer=null;}super.onDestroy();}
}
