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
import java.util.*;

public final class VoiceControlService extends Service {
    public static final String ACTION_START = "com.myownai.mobile.VOICE_START";
    public static final String ACTION_STOP = "com.myownai.mobile.VOICE_STOP";
    private static final int NOTIFICATION_ID = 731;
    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private Handler handler;
    private boolean running = false, armed = false, restarting = false, ttsReady = false;
    private String language = "en-PK";
    private int emailStep = 0;
    private String emailTo = "", emailSubject = "", emailBody = "";

    @Override public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        tts = new TextToSpeech(this, status -> {
            ttsReady = status == TextToSpeech.SUCCESS;
            if (ttsReady) tts.setLanguage(Locale.forLanguageTag(language));
        });
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_START : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopListening();
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && intent.getStringExtra("language") != null) {
            language = intent.getStringExtra("language");
        }
        if (Build.VERSION.SDK_INT < 33 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        createChannel();
        Notification notification = new Notification.Builder(this, "myownai_voice")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("MY OWN AI voice control")
                .setContentText("Say Hey MY OWN AI, then give a command. Stop from the app.")
                .setOngoing(true).build();
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
        } catch (SecurityException e) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!running) {
            running = true;
            armed = false;
            startRecognizer();
        }
        return START_STICKY;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel("myownai_voice", "MY OWN AI voice control", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Persistent notification while hands-free voice control is active.");
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(channel);
        }
    }

    private void startRecognizer() {
        if (!running || restarting) return;
        restarting = true;
        handler.postDelayed(() -> {
            restarting = false;
            if (!running) return;
            try {
                if (recognizer != null) {
                    recognizer.destroy();
                    recognizer = null;
                }
                recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
                recognizer.setRecognitionListener(new RecognitionListener() {
                    public void onReadyForSpeech(Bundle params) {}
                    public void onBeginningOfSpeech() {}
                    public void onRmsChanged(float rmsdB) {}
                    public void onBufferReceived(byte[] buffer) {}
                    public void onEndOfSpeech() {}
                    public void onError(int error) { scheduleRestart(600); }
                    public void onResults(Bundle results) {
                        ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                        if (matches != null && !matches.isEmpty()) handleRecognized(matches.get(0));
                        else scheduleRestart(400);
                    }
                    public void onPartialResults(Bundle partialResults) {}
                    public void onEvent(int eventType, Bundle params) {}
                });
                Intent request = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                request.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                request.putExtra(RecognizerIntent.EXTRA_LANGUAGE, language);
                request.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language);
                request.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
                request.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
                recognizer.startListening(request);
            } catch (Exception e) {
                scheduleRestart(1200);
            }
        }, 250);
    }

    private void scheduleRestart(long delay) {
        if (running) handler.postDelayed(this::startRecognizer, delay);
    }

    private String clean(String value) {
        return (value == null ? "" : value.toLowerCase(Locale.ROOT))
                .replace("video chrome", "open chrome").replace("chrome video", "open chrome")
                .replace("اگلا", "next").replace("اگلی", "next")
                .replace("پچھلا", "previous").replace("پچھلی", "previous")
                .replace("کھولو", "open").replace("اوپن", "open")
                .replace("واپس", "back").replace("روکو", "pause")
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim().replaceAll("\\s+", " ");
    }

    private void handleRecognized(String heard) {
        if (emailStep > 0) {
            continueEmail(heard);
            return;
        }
        String command = clean(heard);
        int wake = command.indexOf("hey my own ai");
        int wakeLength = 13;
        if (wake < 0) {
            wake = command.indexOf("my own ai");
            wakeLength = 9;
        }
        if (wake >= 0) {
            command = command.substring(wake + wakeLength).trim();
            armed = true;
            if (command.isEmpty()) {
                speak("I am listening. Tell me what to do.");
                return;
            }
        } else if (!armed) {
            scheduleRestart(350);
            return;
        }
        armed = false;
        execute(command, heard);
    }

    private void speak(String words) {
        if (ttsReady) {
            tts.setLanguage(Locale.forLanguageTag(language));
            tts.speak(words, TextToSpeech.QUEUE_FLUSH, null, "myownai_reply");
        }
        scheduleRestart(1800);
    }

    private void execute(String command, String original) {
        PhoneControlService phone = PhoneControlService.get();
        if (command.equals("back") || command.equals("go back")) {
            speak(phone != null && phone.back() ? "Going back." : "Phone control permission is not enabled."); return;
        }
        if (command.equals("home") || command.equals("go home")) {
            speak(phone != null && phone.home() ? "Going home." : "Phone control permission is not enabled."); return;
        }
        if (command.equals("scroll down") || command.equals("page down")) {
            speak(phone != null && phone.scroll(true) ? "Scrolling down." : "Cannot scroll this screen."); return;
        }
        if (command.equals("scroll up") || command.equals("page up")) {
            speak(phone != null && phone.scroll(false) ? "Scrolling up." : "Cannot scroll this screen."); return;
        }
        if (command.startsWith("tap ") || command.startsWith("click ")) {
            String target = command.replaceFirst("^(tap|click) ", "");
            speak(phone != null && phone.clickText(target) ? "Tapped " + target : "I could not find that button."); return;
        }
        if (command.startsWith("type ")) {
            String value = original.replaceFirst("(?i)^.*?type\\s+", "");
            speak(phone != null && phone.typeText(value) ? "Text entered." : "Select a text field first."); return;
        }
        if (command.equals("read screen") || command.equals("what is on screen")) {
            speak(phone == null ? "Phone control permission is not enabled." : phone.readScreen()); return;
        }
        if (command.equals("open notifications")) {
            speak(phone != null && phone.notifications() ? "Opening notifications." : "Cannot open notifications."); return;
        }
        if (command.equals("open quick settings")) {
            speak(phone != null && phone.quickSettings() ? "Opening quick settings." : "Cannot open quick settings."); return;
        }
        if (command.equals("next") || command.contains("next song") || command.contains("next video")) {
            media(KeyEvent.KEYCODE_MEDIA_NEXT); speak("Next media requested."); return;
        }
        if (command.equals("previous") || command.contains("previous song") || command.contains("previous video")) {
            media(KeyEvent.KEYCODE_MEDIA_PREVIOUS); speak("Previous media requested."); return;
        }
        if (command.equals("pause") || command.equals("pause video") || command.equals("pause music")) {
            media(KeyEvent.KEYCODE_MEDIA_PAUSE); speak("Pause requested."); return;
        }
        if (command.equals("resume") || command.equals("continue") || command.equals("play")) {
            media(KeyEvent.KEYCODE_MEDIA_PLAY); speak("Play requested."); return;
        }
        if (command.equals("play game") || command.equals("open game")) {
            speak("Say the game name, for example play game Subway Surfers."); return;
        }
        if (command.startsWith("play game ") || command.startsWith("open game ")) {
            String game = command.replaceFirst("^(play|open) game ", "").trim();
            int result = openApp(game);
            if (result > 0) { speak("Opening " + game); return; }
            speak(result < 0 ? "More than one app matches. Please say the full app name." : "I could not find that installed game.");
            return;
        }
        if (command.startsWith("play song ") || command.startsWith("play music ")) {
            String query = command.replaceFirst("^play (song|music) ", "").trim();
            if (!query.isEmpty()) {
                openUrl("https://www.google.com/search?tbm=vid&q=" + Uri.encode(query + " song"), "Music search opened.");
                return;
            }
        }
        if (command.startsWith("find ") || command.startsWith("search ")) {
            String query = command.replaceFirst("^(find|search) ", "");
            openUrl("https://www.google.com/search?q=" + Uri.encode(query), "Search opened."); return;
        }
        if (command.startsWith("write an email") || command.startsWith("compose email") || command.startsWith("write email")) {
            emailStep = 1;
            emailTo = ""; emailSubject = ""; emailBody = "";
            speak("Say the recipient email address. You can say at and dot."); return;
        }
        if (command.startsWith("open ") || command.startsWith("launch ") || command.startsWith("start ") || command.startsWith("play ")) {
            String app = command.replaceFirst("^(open|launch|start|play) ", "").trim();
            int result = openApp(app);
            if (result > 0) { speak("Opening " + app); return; }
            if (result < 0) { speak("More than one app matches. Please say the full app name."); return; }
        }
        speak("I did not understand that command. Say it again after Hey MY OWN AI.");
    }

    private void continueEmail(String spoken) {
        String value = spoken == null ? "" : spoken.trim();
        if (emailStep == 1) {
            emailTo = value.toLowerCase(Locale.ROOT).replace(" at ", "@").replace(" dot ", ".").replace(" ", "");
            if (!emailTo.matches("^[a-z0-9._%+\\-]+@[a-z0-9.-]+\\.[a-z]{2,}$")) {
                speak("That does not sound like a complete email address. Please say it again."); return;
            }
            emailStep = 2;
            speak("What should the email subject be."); return;
        }
        if (emailStep == 2) {
            emailSubject = value;
            emailStep = 3;
            speak("Now dictate the email message. Say finish email when you are done."); return;
        }
        if (emailStep == 3) {
            String lower = value.toLowerCase(Locale.ROOT);
            if (lower.equals("finish email") || lower.equals("finish") || lower.equals("done")) {
                try {
                    Uri uri = Uri.parse("mailto:" + emailTo + "?subject=" + Uri.encode(emailSubject) + "&body=" + Uri.encode(emailBody));
                    Intent mail = new Intent(Intent.ACTION_SENDTO, uri);
                    mail.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(mail);
                    emailStep = 0;
                    speak("Your email draft is ready. Review it and press send yourself.");
                } catch (Exception e) {
                    emailStep = 0;
                    speak("I could not open an email app.");
                }
                return;
            }
            emailBody += (emailBody.isEmpty() ? "" : " ") + value;
            speak("Added. Continue dictating, or say finish email.");
        }
    }

    // Returns 1 when launched, 0 when no app matches, and -1 when the
    // spoken name is ambiguous. Never launch an arbitrary partial match.
    private int openApp(String wanted) {
        String target = wanted == null ? "" : wanted.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim().replaceAll("\\s+", " ");
        if (target.isEmpty()) return 0;

        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps;
        if (Build.VERSION.SDK_INT >= 33) {
            apps = getPackageManager().queryIntentActivities(query, PackageManager.ResolveInfoFlags.of(0));
        } else {
            apps = getPackageManager().queryIntentActivities(query, 0);
        }

        ResolveInfo best = null;
        int bestScore = 0;
        boolean tied = false;
        for (ResolveInfo app : apps) {
            if (app.activityInfo == null || getPackageName().equals(app.activityInfo.packageName)) continue;
            String label = app.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT)
                    .replaceAll("[^\\p{L}\\p{N}]+", " ").trim().replaceAll("\\s+", " ");
            int score = label.equals(target) ? 100
                    : label.startsWith(target) ? 80
                    : label.contains(target) ? 60
                    : target.contains(label) && label.length() > 2 ? 40 : 0;
            if (score > bestScore) {
                best = app;
                bestScore = score;
                tied = false;
            } else if (score > 0 && score == bestScore
                    && best != null && !best.activityInfo.packageName.equals(app.activityInfo.packageName)) {
                tied = true;
            }
        }
        if (best == null) return 0;
        if (tied && bestScore < 100) return -1;

        Intent launch = getPackageManager().getLaunchIntentForPackage(best.activityInfo.packageName);
        if (launch == null) return 0;
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(launch);
            return 1;
        } catch (Exception ignored) {
            return 0;
        }
    }

    private void openUrl(String url, String reply) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            speak(reply);
        } catch (Exception e) {
            speak("No browser is available.");
        }
    }

    private void media(int key) {
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (audio == null) return;
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
    }

    private void stopListening() {
        running = false;
        if (handler != null) handler.removeCallbacksAndMessages(null);
        if (recognizer != null) {
            try { recognizer.cancel(); recognizer.destroy(); } catch (Exception ignored) {}
            recognizer = null;
        }
        stopForeground(true);
    }

    @Override public void onDestroy() {
        stopListening();
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}