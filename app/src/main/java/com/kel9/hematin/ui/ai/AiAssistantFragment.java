package com.kel9.hematin.ui.ai;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.kel9.hematin.HematinApp;
import com.kel9.hematin.R;
import com.kel9.hematin.ai.ChatMessage;
import com.kel9.hematin.ai.GeminiAssistantService;
import com.kel9.hematin.data.AppPreferences;
import com.kel9.hematin.data.HematinDatabase;
import com.kel9.hematin.domain.FormatUtils;

public class AiAssistantFragment extends Fragment {

    private ChatAdapter chatAdapter;
    private RecyclerView rvChat;
    private EditText etPrompt;
    private ProgressBar progressBar;
    private GeminiAssistantService aiService;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_ai_assistant, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        aiService = new GeminiAssistantService(requireContext());
        TextView tvContextBanner = view.findViewById(R.id.tv_ai_context_banner);
        rvChat = view.findViewById(R.id.rv_ai_chat);
        etPrompt = view.findViewById(R.id.et_ai_prompt);
        progressBar = view.findViewById(R.id.progress_ai);

        chatAdapter = new ChatAdapter();
        rvChat.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvChat.setAdapter(chatAdapter);

        AppPreferences prefs = new AppPreferences(requireContext());
        boolean hasKey = !prefs.getEffectiveGeminiApiKey().isEmpty();

        HematinDatabase.getInstance(requireContext()).vehicleProfileDao()
                .observeActiveProfile()
                .observe(getViewLifecycleOwner(), profile -> {
                    String modeLabel = hasKey ? "Gemini API Aktif" : "Mode Kontekstual Lokal (Isi API Key di Pengaturan untuk Cloud Gemini)";
                    if (profile != null) {
                        tvContextBanner.setText("Konteks: " + profile.name + " (" + FormatUtils.formatEfficiency(profile.efficiencyKmPerLiter) + ") • " + modeLabel);
                    } else {
                        tvContextBanner.setText(modeLabel);
                    }
                });

        chatAdapter.addMessage(new ChatMessage(
                ChatMessage.ROLE_ASSISTANT,
                "Halo! Saya AI Fuel Assistant HEMATIN. Saya membaca profil kendaraan aktif, hasil estimasi rute/kalkulator, serta indikator sensor berkendara Anda untuk memberikan rekomendasi hemat BBM. Silakan pilih topik cepat di atas atau tulis pertanyaan Anda!",
                "HEMATIN Assistant",
                System.currentTimeMillis()
        ));

        view.findViewById(R.id.chip_ai_tips).setOnClickListener(v ->
                sendQuestion("Berikan tips berkendara hemat BBM yang sesuai dengan jenis kendaraan aktif saya."));
        view.findViewById(R.id.chip_ai_cost).setOnClickListener(v ->
                sendQuestion("Analisis estimasi biaya BBM dari perjalanan dan riwayat saya saat ini."));
        view.findViewById(R.id.chip_ai_routes).setOnClickListener(v ->
                sendQuestion("Bandingkan alternatif rute terakhir saya dari sisi jarak, waktu, dan efisiensi BBM."));
        view.findViewById(R.id.chip_ai_driving).setOnClickListener(v ->
                sendQuestion("Evaluasi pola berkendara saya berdasarkan data sensor terakhir di Driving Monitor."));

        view.findViewById(R.id.btn_send_ai).setOnClickListener(v -> {
            String text = etPrompt.getText() != null ? etPrompt.getText().toString().trim() : "";
            if (!text.isEmpty()) {
                etPrompt.setText("");
                sendQuestion(text);
            }
        });
    }

    private void sendQuestion(String question) {
        chatAdapter.addMessage(new ChatMessage(
                ChatMessage.ROLE_USER,
                question,
                "Anda",
                System.currentTimeMillis()
        ));
        rvChat.scrollToPosition(chatAdapter.getCount() - 1);
        progressBar.setVisibility(View.VISIBLE);

        HematinApp.IO_EXECUTOR.execute(() -> {
            GeminiAssistantService.AiReply reply = aiService.askAssistant(question);
            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    chatAdapter.addMessage(new ChatMessage(
                            ChatMessage.ROLE_ASSISTANT,
                            reply.text,
                            reply.sourceBadge,
                            System.currentTimeMillis()
                    ));
                    rvChat.scrollToPosition(chatAdapter.getCount() - 1);
                });
            }
        });
    }
}
