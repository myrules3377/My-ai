package com.myownai.mobile;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.SpeechRecognizer;
import android.speech.RecognizerIntent;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int AUDIO_PERMISSION_REQUEST = 41;
    private EditText commandInput;
    private TextView status;
    private SpeechRecognizer speechRecognizer;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
        status.setText("Ready. Try: Open TikTok, Open Gmail, or Open YouTube.");
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 36, 28, 28);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xFF101014);

        TextView title = new TextView(this);
        title.setText("MY OWN AI");
        title.setTextSize(28);
        title.setTextColor(0xFFFFD700);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Private phone assistant · App launcher");
        subtitle.setTextColor(0xFFE0E0E0);
        subtitle.setPadding(0, 8, 0, 28);
        root.addView(subtitle);

        commandInput = new EditText(this);
        commandInput.setSingleLine(true);
        commandInput.setHint("Type: Open TikTok");
        commandInput.setTextColor(0xFFFFFFFF);
        commandInput.setHintTextColor(0xFF999999);
        root.addView(commandInput, new LinearLayout.LayoutParams(-1, -2));

        Button run = new Button(this);
        run.setText("Run command");
        run.setOnClickListener(v -> handleCommand(commandInput.getText().toString()));
        root.addView(run, matchWidth());

        Button voice = new Button(this);
        voice.setText("Speak command");
        voice.setOnClickListener(v -> startVoiceCommand());
        root.addView(voice, matchWidth());

        status = new TextView(this);
        status.setTextColor(0xFFFFFFFF);
        status.setTextSize(16);
        status.setPadding(0, 24, 0, 0);
        root.addView(status, matchWidth());

        TextView privacy = new TextView(this);
        privacy.setText("Only approved app-opening commands are supported. No internet permission or external AI API is used.");
        privacy.setTextColor(0xFFBDBDBD);
        privacy.setPadding(0, 32, 0, 0);
        root.addView(privacy, matchWidth());

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private LinearLayout.LayoutParams matchWidth() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private void handleCommand(String raw) {
        String command = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[.!?]+$", "");
        if (command.startsWith("please ")) command = command.substring(7).trim();
        if (command.startsWith("open ")) command = command.substring(5).trim();
        else if (command.startsWith("launch ")) command = command.substring(7).trim();
        else {
            status.setText("Please use a command like: Open TikTok.");
            return;
        }
        command = command.replaceAll("\\s+app$", "").trim();
        String packageName;
        String appName;
        switch (command) {
            case "tiktok":
            case "tik tok":
                packageName = "com.zhiliaoapp.musically";
                appName = "TikTok";
                break;
            case "gmail":
            case "my gmail":
            case "google mail":
                packageName = "com.google.android.gm";
                appName = "Gmail";
                break;
            case "youtube":
            case "you tube":
                packageName = "com.google.android.youtube";
                appName = "YouTube";
                break;
            default:
                status.setText("I can currently open TikTok, Gmail, and YouTube only.");
                return;
        }
        try {
            Intent launchIntent = getPackageManager().getLaunchIntentForPackage(packageName);
            if (launchIntent == null) {
                status.setText(appName + " is not installed or has no launch screen.");
                return;
            }
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launchIntent);
            status.setText("Opening " + appName + "...");
        } catch (SecurityException ex) {
            status.setText("Android did not allow opening " + appName + ".");
        }
    }

    private void startVoiceCommand() {
        if (Build.VERSION.SDK_INT < 33 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
            status.setText("On-device voice recognition is not available on this phone. Text commands still work.");
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, AUDIO_PERMISSION_REQUEST);
            return;
        }
        if (speechRecognizer != null) speechRecognizer.destroy();
        speechRecognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) { status.setText("Listening..."); }
            @Override public void onBeginningOfSpeech() { }
            @Override public void onRmsChanged(float rmsdB) { }
            @Override public void onBufferReceived(byte[] buffer) { }
            @Override public void onEndOfSpeech() { status.setText("Processing speech on this device..."); }
            @Override public void onError(int error) { status.setText("Voice recognition failed (" + error + "). You can type the command instead."); }
            @Override public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    commandInput.setText(matches.get(0));
                    handleCommand(matches.get(0));
                } else status.setText("No speech was recognized. Try again or type the command.");
            }
            @Override public void onPartialResults(Bundle partialResults) { }
            @Override public void onEvent(int eventType, Bundle params) { }
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
        intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
        speechRecognizer.startListening(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == AUDIO_PERMISSION_REQUEST && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startVoiceCommand();
        } else if (requestCode == AUDIO_PERMISSION_REQUEST) {
            status.setText("Microphone permission was not granted. Text commands remain available.");
        }
    }

    @Override
    protected void onDestroy() {
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
        super.onDestroy();
    }
}
