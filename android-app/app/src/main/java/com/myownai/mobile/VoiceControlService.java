package com.myownai.mobile;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.*;

public final class VoiceControlService extends Service {
    public static final String ACTION_START="com.myownai.mobile.VOICE_START";
    public static final String ACTION_STOP="com.myownai.mobile.VOICE_STOP";
    private static final int NOTIFICATION_ID=731;
    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private Handler handler;
    private boolean running=false, armed=false, ttsReady=false, restarting=false;
    private String language="en-PK";\n    private int emailStep=0;\n    private String emailTo="", emailSubject="", emailBody="";

    @Override public void onCreate(){
        super.onCreate();
        handler=new Handler(Looper.getMainLooper());
        tts=new TextToSpeech(this,status->{ttsReady=status==TextToSpeech.SUCCESS;if(ttsReady)tts.setLanguage(Locale.forLanguageTag(language));});
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        String action=intent==null?ACTION_START:intent.getAction();
        if(ACTION_STOP.equals(action)){stopListening();stopSelf();return START_NOT_STICKY;}
        if(intent!=null)language=intent.getStringExtra("language")==null?"en-PK":intent.getStringExtra("language");
        if(Build.VERSION.SDK_INT<33||!SpeechRecognizer.isOnDeviceRecognitionAvailable(this)){
            stopSelf();return START_NOT_STICKY;
        }
        createChannel();
        Notification notification=new Notification.Builder(this,"myownai_voice")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("MY OWN AI is listening")
                .setContentText("Say: Hey MY OWN AI, then your command. Tap Stop in the app to end.")
                .setOngoing(true).build();
        try{
            if(Build.VERSION.SDK_INT>=29)startForeground(NOTIFICATION_ID,notification,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
            else startForeground(NOTIFICATION_ID,notification);
        }catch(SecurityException e){stopSelf();return START_NOT_STICKY;}
        if(!running){running=true;armed=false;startRecognizer();}
        return START_STICKY;
    }
    private void createChannel(){
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel c=new NotificationChannel("myownai_voice","MY OWN AI voice control",NotificationManager.IMPORTANCE_LOW);
            c.setDescription("Persistent notification while hands-free voice control is active.");
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }
    private void startRecognizer(){
        if(!running||restarting)return;
        restarting=true;
        handler.postDelayed(()->{
            restarting=false;
            if(!running)return;
            try{
                if(recognizer!=null){recognizer.destroy();recognizer=null;}
                recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
                recognizer.setRecognitionListener(new RecognitionListener(){
                    public void onReadyForSpeech(Bundle b){}
                    public void onBeginningOfSpeech(){}
                    public void onRmsChanged(float v){}
                    public void onBufferReceived(byte[] b){}
                    public void onEndOfSpeech(){}
                    public void onError(int e){scheduleRestart(500);}
                    public void onResults(Bundle b){
                        ArrayList<String> results=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                        if(results!=null&&!results.isEmpty())handleRecognized(results.get(0));
                        else scheduleRestart(400);
                    }
                    public void onPartialResults(Bundle b){}
                    public void onEvent(int e,Bundle b){}
                });
                Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,language);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,language);
                i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
                i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3);
                recognizer.startListening(i);
            }catch(Exception e){scheduleRestart(1200);}
        },250);
    }
    private void scheduleRestart(long delay){
        if(!running)return;
        handler.postDelayed(()->startRecognizer(),delay);
    }
    private String clean(String s){
        return (s==null?"":s.toLowerCase(Locale.ROOT))
                .replace("اگلا","next").replace("اگلی","next")
                .replace("پچھلا","previous").replace("پچھلی","previous")
                .replace("کھولو","open").replace("اوپن","open")
                .replace("واپس","back").replace("روکو","pause")
                .replaceAll("[^\\p{L}\\p{N}]+"," ").trim().replaceAll("\\s+"," ");
    }
    private void handleRecognized(String heard){
        String c=clean(heard);
        int wake=c.indexOf("hey my own ai");
        if(wake<0)wake=c.indexOf("my own ai");
        if(wake>=0){
            c=c.substring(wake+(c.startsWith("hey my own ai",wake)?13:9)).trim();
            armed=true;
            if(c.isEmpty()){speak("I am listening. Tell me what to do.");return;}
        }else if(!armed){scheduleRestart(350);return;}
        armed=false;
        execute(c,heard);
    }
    private void speak(String words){
        if(ttsReady){tts.setLanguage(Locale.forLanguageTag(language));tts.speak(words,TextToSpeech.QUEUE_FLUSH,null,"myownai_reply");}
        scheduleRestart(1400);
    }
    private void execute(String c,String original){
        PhoneControlService p=PhoneControlService.get();
        if(c.equals("back")||c.equals("go back")){speak(p!=null&&p.back()?"Going back.":"Phone control permission is not enabled.");return;}
        if(c.equals("home")||c.equals("go home")){speak(p!=null&&p.home()?"Going home.":"Phone control permission is not enabled.");return;}
        if(c.equals("scroll down")||c.equals("page down")){speak(p!=null&&p.scroll(true)?"Scrolling down.":"Cannot scroll this screen.");return;}
        if(c.equals("scroll up")||c.equals("page up")){speak(p!=null&&p.scroll(false)?"Scrolling up.":"Cannot scroll this screen.");return;}
        if(c.startsWith("tap ")||c.startsWith("click ")){
            String target=c.replaceFirst("^(tap|click) ","");
            speak(p!=null&&p.clickText(target)?"Tapped "+target:"I could not find that button.");return;
        }
        if(c.startsWith("type ")){
            String value=original.replaceFirst("(?i)^.*?type\\s+","");
            speak(p!=null&&p.typeText(value)?"Text entered.":"Select a text field first.");return;
        }
        if(c.equals("read screen")||c.equals("what is on screen")){
            speak(p==null?"Phone control permission is not enabled.":p.readScreen());return;
        }
        if(c.equals("open notifications")){speak(p!=null&&p.notifications()?"Opening notifications.":"Cannot open notifications.");return;}
        if(c.equals("open quick settings")){speak(p!=null&&p.quickSettings()?"Opening quick settings.":"Cannot open quick settings.");return;}
        if(c.equals("next")||c.contains("next song")||c.contains("next video")){
            media(KeyEvent.KEYCODE_MEDIA_NEXT);speak("Next media requested.");return;
        }
        if(c.equals("previous")||c.contains("previous song")||c.contains("previous video")){
            media(KeyEvent.KEYCODE_MEDIA_PREVIOUS);speak("Previous media requested.");return;
        }
        if(c.equals("pause")||c.equals("pause video")||c.equals("pause music")){media(KeyEvent.KEYCODE_MEDIA_PAUSE);speak("Pause requested.");return;}
        if(c.equals("resume")||c.equals("continue")||c.equals("play")){media(KeyEvent.KEYCODE_MEDIA_PLAY);speak("Play requested.");return;}
        if(c.startsWith("find ")||c.startsWith("search ")){
            String q=c.replaceFirst("^(find|search) ","");
            openUrl("https://www.google.com/search?q="+Uri.encode(q),"Search opened.");return;
        }
        if(c.startsWith("write an email")||c.startsWith("compose email")||c.startsWith("write email")){
            Intent mail=new Intent(Intent.ACTION_SENDTO,Uri.parse("mailto:"));
            mail.putExtra(Intent.EXTRA_SUBJECT,"");
            mail.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try{startActivity(mail);speak("Email draft opened. Recipient and message need to be entered. I will not send it without your confirmation.");}
            catch(Exception e){speak("No email app is available.");}return;
        }
        if(c.startsWith("open ")||c.startsWith("launch ")||c.startsWith("start ")){
            String app=c.replaceFirst("^(open|launch|start) ","");
            if(openApp(app)){speak("Opening "+app);return;}
        }
        speak("I did not understand that command. Say it again after Hey MY OWN AI.");
    }
    private void continueEmail(String spoken){\n        String value=spoken==null?"":spoken.trim();\n        if(emailStep==1){\n            emailTo=value.toLowerCase(Locale.ROOT).replace(" at ","@").replace(" dot ",".").replace(" ","");\n            if(!emailTo.matches("^[A-Z0-9._%+\\\\-]+@[A-Z0-9.-]+\\\\.[A-Z]{2,}$")){speak("That does not sound like a complete email address. Please say it again.");return;}\n            emailStep=2;speak("What should the email subject be?");return;\n        }\n        if(emailStep==2){emailSubject=value;emailStep=3;speak("Now dictate the email message. Say finish email when you are done.");return;}\n        if(emailStep==3){\n            String lower=value.toLowerCase(Locale.ROOT);\n            if(lower.equals("finish email")||lower.equals("finish")||lower.equals("done")){\n                try{Uri uri=Uri.parse("mailto:"+Uri.encode(emailTo)+"?subject="+Uri.encode(emailSubject)+"&body="+Uri.encode(emailBody));\n                    Intent mail=new Intent(Intent.ACTION_SENDTO,uri);mail.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(mail);\n                    emailStep=0;speak("Your email draft is ready in your email app. Please review it and press send yourself.");\n                }catch(Exception e){emailStep=0;speak("I could not open an email app.");}return;\n            }\n            emailBody+=(emailBody.isEmpty()?"":" ")+value;\n            speak("Added. Continue dictating, or say finish email.");\n        }\n    }\n    private boolean openApp(String wanted){
        Intent q=new Intent(Intent.ACTION_MAIN);q.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps;
        if(Build.VERSION.SDK_INT>=33)apps=getPackageManager().queryIntentActivities(q,PackageManager.ResolveInfoFlags.of(0));
        else apps=getPackageManager().queryIntentActivities(q,0);
        for(ResolveInfo r:apps){
            String label=r.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT);
            if(label.equals(wanted)||label.contains(wanted)||wanted.contains(label)){
                Intent launch=getPackageManager().getLaunchIntentForPackage(r.activityInfo.packageName);
                if(launch!=null){launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);try{startActivity(launch);return true;}catch(Exception ignored){}}
            }
        }
        return false;
    }
    private void openUrl(String url,String reply){
        try{Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse(url));i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);speak(reply);}
        catch(Exception e){speak("No browser is available.");}
    }
    private void media(int key){
        AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,key));
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,key));
    }
    private void stopListening(){
        running=false;handler.removeCallbacksAndMessages(null);
        if(recognizer!=null){recognizer.cancel();recognizer.destroy();recognizer=null;}
        stopForeground(true);
    }
    @Override public void onDestroy(){
        stopListening();
        if(tts!=null){tts.stop();tts.shutdown();}
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent){return null;}
}