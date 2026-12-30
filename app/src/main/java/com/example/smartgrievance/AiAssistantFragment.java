package com.example.smartgrievance;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.GravityCompat;
import androidx.core.widget.NestedScrollView;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class AiAssistantFragment extends Fragment {

    private EditText edtAIComplaint;
    private FloatingActionButton btnSend;
    private ImageButton btnMic, btnMenu, btnNewChat;
    private LinearLayout chatContainer;
    private NestedScrollView chatScrollView;
    private View jarvisOrb;
    private TextView tvStatus;
    
    private DrawerLayout drawerLayout;
    private RecyclerView rvChatHistory;
    private ChatHistoryAdapter historyAdapter;
    private List<String> chatHistoryList = new ArrayList<>();

    private final OkHttpClient client = new OkHttpClient();
    private final String OPENROUTER_KEY = "YOUR_KEY_HERE";
    private static final int SPEECH_REQUEST_CODE = 101;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_ai_assistant, container, false);

        // Sidebar elements
        drawerLayout = view.findViewById(R.id.drawerLayout);
        rvChatHistory = view.findViewById(R.id.rvChatHistory);
        btnMenu = view.findViewById(R.id.btnMenu);
        btnNewChat = view.findViewById(R.id.btnNewChat);
        
        edtAIComplaint = view.findViewById(R.id.edtAIComplaint);
        btnSend = view.findViewById(R.id.btnAIAnalyze);
        btnMic = view.findViewById(R.id.btnMic);
        chatContainer = view.findViewById(R.id.chatContainer);
        chatScrollView = view.findViewById(R.id.chatScrollView);
        jarvisOrb = view.findViewById(R.id.jarvisOrb);
        tvStatus = view.findViewById(R.id.tvJarvisStatus);

        setupHistoryList();

        btnSend.setOnClickListener(v -> sendMessage());
        btnMic.setOnClickListener(v -> startVoiceInput());
        btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        btnNewChat.setOnClickListener(v -> clearCurrentChat());
        
        view.findViewById(R.id.btnClearHistory).setOnClickListener(v -> {
            chatHistoryList.clear();
            historyAdapter.notifyDataSetChanged();
            Toast.makeText(getContext(), "Protocol logs cleared", Toast.LENGTH_SHORT).show();
        });

        startOrbAnimation();

        return view;
    }

    private void setupHistoryList() {
        // Sample history for now (could be loaded from database later)
        chatHistoryList.add("Incident Log #102 - Harassment");
        chatHistoryList.add("General Safety Inquiry");
        
        historyAdapter = new ChatHistoryAdapter(chatHistoryList, title -> {
            Toast.makeText(getContext(), "Recalling " + title, Toast.LENGTH_SHORT).show();
            clearCurrentChat();
            addChatBubble("Protocol " + title + " recalled from memory core.", false);
            drawerLayout.closeDrawer(GravityCompat.START);
        });
        
        rvChatHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        rvChatHistory.setAdapter(historyAdapter);
    }

    private void clearCurrentChat() {
        chatContainer.removeAllViews();
        tvStatus.setText("NOVA EMERGENCY PROTOCOL");
        tvStatus.setTextColor(0xFF00E5FF);
    }

    private void startOrbAnimation() {
        Animation anim = new AlphaAnimation(0.2f, 0.6f);
        anim.setDuration(2000);
        anim.setRepeatMode(Animation.REVERSE);
        anim.setRepeatCount(Animation.INFINITE);
        jarvisOrb.startAnimation(anim);
    }

    private void startVoiceInput() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "NOVA is listening for threats...");
        try {
            startActivityForResult(intent, SPEECH_REQUEST_CODE);
        } catch (Exception e) {
            Toast.makeText(getContext(), "Vocal sensors unavailable", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == SPEECH_REQUEST_CODE && resultCode == -1 && data != null) {
            ArrayList<String> result = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (result != null && !result.isEmpty()) {
                edtAIComplaint.setText(result.get(0));
                sendMessage();
            }
        }
    }

    private void sendMessage() {
        String message = edtAIComplaint.getText().toString().trim();
        if (message.isEmpty()) return;

        // Add to history if first message
        if (chatContainer.getChildCount() == 0) {
            chatHistoryList.add(0, message);
            historyAdapter.notifyItemInserted(0);
            rvChatHistory.scrollToPosition(0);
        }

        addChatBubble(message, true);
        edtAIComplaint.setText("");
        tvStatus.setText("THREAT ASSESSMENT IN PROGRESS...");
        tvStatus.setTextColor(0xFFEF4444);

        fetchAiResponse(message);
    }

    private void addChatBubble(String text, boolean isUser) {
        if (getActivity() == null) return;
        
        String cleanText = text.replaceAll("\\[ACTION:.*?\\]", "").trim();
        if (cleanText.isEmpty() && !isUser) return;

        View bubble = getLayoutInflater().inflate(
                isUser ? R.layout.item_chat_user : R.layout.item_chat_ai, chatContainer, false);
        
        TextView tv = bubble.findViewById(R.id.tvChatMessage);
        tv.setText(cleanText);
        
        chatContainer.addView(bubble);

        if (!isUser) {
            if (text.contains("[ACTION:TRIGGER_SOS]")) {
                addActionButton("SEND EMERGENCY SOS NOW", R.color.status_emergency, v -> navigateTo(R.id.nav_sos));
            } else if (text.contains("[ACTION:REPORT_HARASSMENT]")) {
                addActionButton("OPEN HARASSMENT REPORT FORM", R.color.primaryLight, v -> navigateTo(R.id.nav_submit));
            }
        }

        chatScrollView.postDelayed(() -> {
            chatScrollView.fullScroll(View.FOCUS_DOWN);
        }, 100);
    }

    private void addActionButton(String label, int colorRes, View.OnClickListener listener) {
        MaterialButton btn = new MaterialButton(requireContext());
        btn.setText(label);
        btn.setBackgroundTintList(getContext().getResources().getColorStateList(colorRes));
        btn.setTextColor(0xFFFFFFFF);
        btn.setCornerRadius(12);
        
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(40, 0, 40, 20);
        btn.setLayoutParams(lp);
        
        btn.setOnClickListener(listener);
        chatContainer.addView(btn);
        
        chatScrollView.postDelayed(() -> chatScrollView.fullScroll(View.FOCUS_DOWN), 100);
    }

    private void navigateTo(int navId) {
        if (getActivity() != null) {
            BottomNavigationView nav = getActivity().findViewById(R.id.bottom_navigation);
            if (nav == null) nav = getActivity().findViewById(R.id.admin_bottom_navigation);
            if (nav != null) nav.setSelectedItemId(navId);
        }
    }

    private void fetchAiResponse(String complaint) {
        try {
            JSONObject jsonBody = new JSONObject();
            jsonBody.put("model", "google/gemini-2.0-flash-lite-001");

            JSONArray messages = new JSONArray();
            messages.put(new JSONObject().put("role", "system").put("content", 
                "You are NOVA, a highly advanced Emergency & Survival AI. " +
                "Your ONLY purpose is to assist with emergencies, rescues, safety, and survival. " +
                "If a user is in danger, provide immediate tactical survival advice. " +
                "If asked about your developers or who made you, you must state: " +
                "'I was developed by the Team of Smart Grievance: Shreyash and Vedanth.' " +
                "You have AUTHORITY to trigger app functions. " +
                "1. If user needs SOS, include [ACTION:TRIGGER_SOS]. " +
                "2. If user reports harassment/safety, include [ACTION:REPORT_HARASSMENT]. " +
                "Be clinical, precise, and sophisticated. Refer to yourself as NOVA."));
            
            messages.put(new JSONObject().put("role", "user").put("content", complaint));
            jsonBody.put("messages", messages);

            RequestBody body = RequestBody.create(
                    MediaType.parse("application/json"), jsonBody.toString());

            Request request = new Request.Builder()
                    .url("https://openrouter.ai/api/v1/chat/completions")
                    .addHeader("Authorization", "Bearer " + OPENROUTER_KEY)
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(@NonNull Call call, @NonNull IOException e) {
                    postAiMessage("❌ NOVA Connection Interrupted.");
                }

                @Override
                public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                    String resp = response.body() != null ? response.body().string() : "";
                    try {
                        JSONObject json = new JSONObject(resp);
                        String aiReply = json.getJSONArray("choices")
                                .getJSONObject(0).getJSONObject("message").getString("content");
                        postAiMessage(aiReply.trim());
                    } catch (Exception e) {
                        postAiMessage("❌ System exception in NOVA core.");
                    }
                }
            });
        } catch (Exception e) {
            postAiMessage("❌ NOVA Core failure.");
        }
    }

    private void postAiMessage(String text) {
        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                addChatBubble(text, false);
                tvStatus.setText("NOVA SURVIVAL PROTOCOL ACTIVE");
                tvStatus.setTextColor(0xFF00E5FF);
            });
        }
    }
}