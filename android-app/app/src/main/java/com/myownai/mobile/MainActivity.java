package com.myownai.mobile;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.media.AudioManager;
import android.view.KeyEvent;
import android.net.Uri;
import android.provider.MediaStore;
import android.provider.Settings;
import android.app.SearchManager;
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
    private static final int HANDSFREE_PERMISSION_REQUEST = 42;
    private static final int BG = 0xFF070A12, PANEL = 0xFF111827, BLUE = 0xFF55C8FF, SILVER = 0xFFE7F0FA, MUTED = 0xFF91A3B8;
    private EditText commandInput;
    private TextView status;
    private SpeechRecognizer speechRecognizer;
    private List<ResolveInfo> launchableApps = new ArrayList<>();
    private String recognitionLanguage = "en-PK";
    private boolean nextLanguageUrdu = false;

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
        Button voice=action("◉   SPEAK COMMAND  •  ENGLISH",false); LinearLayout.LayoutParams vp=full(dp(52)); vp.topMargin=dp(10); hero.addView(voice,vp);
        voice.setOnClickListener(v->startVoiceCommand());
        Button language=action("CHANGE VOICE LANGUAGE  •  EN / UR",false);
        LinearLayout.LayoutParams langp=full(dp(46)); langp.topMargin=dp(8); hero.addView(language,langp);
        language.setOnClickListener(v->{ nextLanguageUrdu=!nextLanguageUrdu; recognitionLanguage=nextLanguageUrdu?"ur-PK":"en-PK"; language.setText(nextLanguageUrdu?"VOICE LANGUAGE  •  URDU":"VOICE LANGUAGE  •  ENGLISH"); status.setText("VOICE LANGUAGE SET  •  "+(nextLanguageUrdu?"URDU":"ENGLISH")); });
        Button control=action("ENABLE HANDS-FREE PHONE CONTROL",false);
        LinearLayout.LayoutParams controlp=full(dp(48)); controlp.topMargin=dp(9); hero.addView(control,controlp);
        control.setOnClickListener(v->openAccessibilitySettings());
        Button handsfree=action("START HANDS-FREE MODE  •  HEY MY OWN AI",true);
        LinearLayout.LayoutParams handsfreep=full(dp(54)); handsfreep.topMargin=dp(10); hero.addView(handsfree,handsfreep);
        handsfree.setOnClickListener(v->startHandsFreeMode());
        Button stopHandsfree=action("STOP VOICE CONTROL",false);
        LinearLayout.LayoutParams stopp=full(dp(46)); stopp.topMargin=dp(7); hero.addView(stopHandsfree,stopp);
        stopHandsfree.setOnClickListener(v->{stopService(new Intent(this,VoiceControlService.class));status.setText("VOICE CONTROL STOPPED");});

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
    private String normalizeVoiceCommand(String raw) {
        String s=raw==null?"":raw.toLowerCase(Locale.ROOT);
        s=s.replace("video chrome","open chrome").replace("chrome video","open chrome");
        String[][] words={{"اگلا","next"},{"اگلی","next"},{"پچھلا","previous"},{"پچھلی","previous"},{"روکو","pause"},{"رکو","pause"},{"جاری","resume"},{"چلاؤ","play"},{"چلاو","play"},{"کھولو","open"},{"اوپن","open"},{"تصاویر","pictures"},{"تصویر","pictures"},{"گیلری","gallery"},{"ویڈیو","video"},{"ویڈیوز","videos"},{"گانا","song"},{"گانے","songs"},{"ڈھونڈو","find"},{"تلاش","search"}};
        for(String[] pair:words)s=s.replace(pair[0],pair[1]);
        s=s.replace(" agla "," next ").replace(" aglay "," next ").replace(" pichla "," previous ").replace(" pichlay "," previous ");
        s=s.replace(" kholo "," open ").replace(" khol do "," open ").replace(" chalao "," play ").replace(" chala do "," play ");
        return clean(s).replaceFirst("^(please )?(can you )?(my own ai )?","");
    }
    private void handleCommand(String raw) {
        String command=normalizeVoiceCommand(raw);
        if(command.isEmpty()){status.setText("PLEASE SAY A COMMAND");return;}
        if(command.contains("accessibility settings")||command.equals("enable phone control")){openAccessibilitySettings();return;}
        PhoneControlService control=PhoneControlService.get();
        if(command.equals("back")||command.equals("go back")||command.equals("previous page")){if(control!=null&&control.back())status.setText("GOING BACK");else status.setText("ENABLE ACCESSIBILITY PHONE CONTROL FIRST");return;}
        if(command.equals("home")||command.equals("go home")){if(control!=null&&control.home())status.setText("GOING HOME");else status.setText("ENABLE ACCESSIBILITY PHONE CONTROL FIRST");return;}
        if(command.equals("scroll down")||command.equals("page down")){if(control!=null&&control.scroll(true))status.setText("SCROLLING DOWN");else status.setText("CANNOT SCROLL THIS SCREEN");return;}
        if(command.equals("scroll up")||command.equals("page up")){if(control!=null&&control.scroll(false))status.setText("SCROLLING UP");else status.setText("CANNOT SCROLL THIS SCREEN");return;}
        if(command.startsWith("tap ")||command.startsWith("click ")){String target=command.replaceFirst("^(tap|click) ","").trim();if(control!=null&&control.clickText(target))status.setText("TAPPED "+target.toUpperCase(Locale.ROOT));else status.setText("BUTTON NOT FOUND OR NOT CLICKABLE");return;}
        if(command.startsWith("type ")){String value=raw.replaceFirst("(?i)^\\s*(please\\s+)?(my own ai\\s+)?type\\s+","");if(control!=null&&control.typeText(value))status.setText("TEXT ENTERED");else status.setText("SELECT AN EDITABLE TEXT FIELD FIRST");return;}
        if(command.equals("read screen")||command.equals("what is on screen")){if(control!=null)status.setText(control.readScreen());else status.setText("ENABLE ACCESSIBILITY PHONE CONTROL FIRST");return;}
        if(command.equals("open notifications")){if(control!=null&&control.notifications())status.setText("OPENING NOTIFICATIONS");else status.setText("ACCESSIBILITY CONTROL NOT READY");return;}
        if(command.equals("open quick settings")){if(control!=null&&control.quickSettings())status.setText("OPENING QUICK SETTINGS");else status.setText("ACCESSIBILITY CONTROL NOT READY");return;}
        if(isNext(command)){sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT,"NEXT MEDIA REQUEST SENT");return;}
        if(isPrevious(command)){sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS,"PREVIOUS MEDIA REQUEST SENT");return;}
        if(command.matches("^(pause|pause music|pause video|stop music|stop video)$")){sendMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE,"PAUSE REQUEST SENT");return;}
        if(command.matches("^(resume|continue|resume music|resume video)$")){sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY,"PLAY REQUEST SENT");return;}
        if(command.equals("play game")||command.equals("open game")){
            status.setText("SAY THE GAME NAME  •  EXAMPLE: PLAY GAME SUBWAY SURFERS");return;
        }
        if(command.startsWith("play game ")||command.startsWith("open game ")){
            command=command.replaceFirst("^(play|open) game ","").trim();
        } else if(command.startsWith("play song ")||command.startsWith("play music ")){
            String query=command.replaceFirst("^play (song|music) ","").trim();
            if(!query.isEmpty()){playMusicSearch(query);return;}
        } else if(command.equals("play")){
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY,"PLAY REQUEST SENT");return;
        }
        if(command.startsWith("find video ")||command.startsWith("search video ")||command.startsWith("find ")||command.startsWith("search ")){
            String query=command.replaceFirst("^(find|search) (video )?","").trim();
            if(!query.isEmpty()){searchVideoWeb(query);return;}
        }
        if(command.matches("^(open )?(gallery|photos|pictures|my pictures|photo gallery)$")){openMediaCollection("image");return;}
        if(command.matches("^(open )?(videos|my videos|video files|video gallery)$")){openMediaCollection("video");return;}
        if(command.matches("^(open )?(music player|songs|audio|my music)$")){openMediaCollection("audio");return;}
        String app=command.replaceFirst("^(open|launch|start|play game|open game|play) ","").trim();
        app=app.replaceFirst("^(my|the) ","").replaceFirst(" app$","").trim();
        if(app.isEmpty()){status.setText("TRY: OPEN GMAIL / PLAY A SONG / FIND VIDEO CATS");return;}
        ResolveInfo best=null; String bestName=null; int bestScore=0; boolean tie=false;
        for(ResolveInfo info:launchableApps){String name=String.valueOf(info.loadLabel(getPackageManager()));String candidate=clean(name);
            int score=candidate.equals(app)?100:candidate.startsWith(app)?80:candidate.contains(app)?60:app.contains(candidate)&&candidate.length()>2?40:0;
            if(score>bestScore){best=info;bestName=name;bestScore=score;tie=false;}else if(score>0&&score==bestScore)tie=true;}
        if(best==null){status.setText("NO MATCH  •  SAY THE FULL APP NAME");return;}
        if(tie&&bestScore<100){status.setText("MORE THAN ONE MATCH  •  SAY THE FULL NAME");return;}
        launch(best.activityInfo.packageName,bestName);
    }
    private boolean isNext(String c){return c.equals("next")||c.contains("play next")||c.contains("next song")||c.contains("next video")||c.contains("next track")||c.contains("next file");}
    private boolean isPrevious(String c){return c.equals("previous")||c.contains("previous song")||c.contains("previous video")||c.contains("previous track")||c.contains("previous file")||c.contains("play previous");}
    private void sendMediaKey(int key,String message){
        try{AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,key));am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,key));status.setText(message+"  •  ACTIVE PLAYER SUPPORT REQUIRED");}
        catch(Exception e){status.setText("NO ACTIVE MEDIA PLAYER CONTROL FOUND");}
    }
    private void playMusicSearch(String query){
        try{Intent i=new Intent("android.media.action.MEDIA_PLAY_FROM_SEARCH");i.putExtra(SearchManager.QUERY,query);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if(i.resolveActivity(getPackageManager())!=null){startActivity(i);status.setText("MUSIC REQUEST SENT  •  "+query.toUpperCase(Locale.ROOT));}
            else searchVideoWeb(query+" song");}
        catch(Exception e){searchVideoWeb(query+" song");}
    }
    private void searchVideoWeb(String query){
        try{String url="https://www.google.com/search?tbm=vid&q="+Uri.encode(query);
            Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse(url));
            try{i.setPackage("com.android.chrome");startActivity(i);}
            catch(Exception noChrome){i.setPackage(null);startActivity(i);}
            status.setText("OPENED VIDEO SEARCH  •  "+query.toUpperCase(Locale.ROOT));}
        catch(Exception e){status.setText("NO BROWSER AVAILABLE");}
    }
    private void openMediaCollection(String kind){
        try{Intent i;
            if(kind.equals("image")) i=new Intent(Intent.ACTION_VIEW,MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            else if(kind.equals("video")) i=new Intent(Intent.ACTION_VIEW,MediaStore.Video.Media.EXTERNAL_CONTENT_URI);
            else i=new Intent(Intent.ACTION_VIEW,MediaStore.Audio.Media.EXTERNAL_CONTENT_URI);
            if(i.resolveActivity(getPackageManager())==null)i=new Intent(Intent.ACTION_GET_CONTENT).setType(kind.equals("image")?"image/*":kind.equals("video")?"video/*":"audio/*");
            startActivity(i);status.setText("OPENING "+kind.toUpperCase(Locale.ROOT)+" FILES");
        }catch(Exception e){status.setText("ANDROID HAS NO APP FOR THIS MEDIA TYPE");}
    }
    private void launch(String packageName,String name) {
        try{Intent i=getPackageManager().getLaunchIntentForPackage(packageName);
            if(i==null){status.setText("ANDROID CANNOT OPEN "+name.toUpperCase(Locale.ROOT));return;}
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);status.setText("OPENING  •  "+name.toUpperCase(Locale.ROOT));
        }catch(SecurityException e){status.setText("ANDROID BLOCKED THIS APP");}
    }
    private void startHandsFreeMode(){
        if(Build.VERSION.SDK_INT<33||!SpeechRecognizer.isOnDeviceRecognitionAvailable(this)){status.setText("ON-DEVICE SPEECH RECOGNITION IS NOT AVAILABLE");return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},HANDSFREE_PERMISSION_REQUEST);return;}
        Intent service=new Intent(this,VoiceControlService.class);service.setAction(VoiceControlService.ACTION_START);service.putExtra("language",recognitionLanguage);
        try{if(Build.VERSION.SDK_INT>=26)startForegroundService(service);else startService(service);status.setText("HANDS-FREE MODE STARTED  •  SAY HEY MY OWN AI");}
        catch(Exception e){status.setText("COULD NOT START VOICE CONTROL  •  OPEN APP AND TRY AGAIN");}
    }
    private void openAccessibilitySettings(){
        try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));status.setText("ENABLE MY OWN AI UNDER DOWNLOADED APPS / ACCESSIBILITY");}
        catch(Exception e){status.setText("CANNOT OPEN ACCESSIBILITY SETTINGS");}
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
            @Override public void onResults(Bundle b){ArrayList<String> m=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(m!=null&&!m.isEmpty()){
                String selected=m.get(0); int score=-1;
                for(String candidate:m){String normalized=normalizeVoiceCommand(candidate);int value=isCommandLike(normalized)?2:1;if(value>score){selected=candidate;score=value;}}
                commandInput.setText(selected);if(isCommandLike(normalizeVoiceCommand(selected)))handleCommand(selected);else status.setText("TRANSCRIBED  •  REVIEW TEXT, THEN TAP OPEN APP");
            }else status.setText("DID NOT CATCH THAT  •  TRY AGAIN");}
            private boolean isCommandLike(String s){return s.startsWith("open ")||s.startsWith("launch ")||s.startsWith("start ")||s.startsWith("play ")||s.startsWith("find ")||s.startsWith("search ")||s.startsWith("tap ")||s.startsWith("click ")||s.startsWith("type ")||isNext(s)||isPrevious(s)||s.equals("pause")||s.equals("resume")||s.equals("back")||s.equals("go back")||s.equals("go home")||s.startsWith("scroll ")||s.equals("read screen")||s.equals("what is on screen");}
            @Override public void onPartialResults(Bundle b){ArrayList<String> p=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(p!=null&&!p.isEmpty())commandInput.setText(p.get(0));} @Override public void onEvent(int e,Bundle b){}
        });
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,recognitionLanguage);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,recognitionLanguage);
        i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,5);i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);speechRecognizer.startListening(i);
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED){if(r==AUDIO_PERMISSION_REQUEST)startVoiceCommand();else if(r==HANDSFREE_PERMISSION_REQUEST)startHandsFreeMode();}else if(r==AUDIO_PERMISSION_REQUEST||r==HANDSFREE_PERMISSION_REQUEST)status.setText("MICROPHONE DENIED  •  VOICE CONTROL NEEDS THIS PERMISSION");}
    @Override protected void onDestroy(){if(speechRecognizer!=null){speechRecognizer.destroy();speechRecognizer=null;}super.onDestroy();}
}
