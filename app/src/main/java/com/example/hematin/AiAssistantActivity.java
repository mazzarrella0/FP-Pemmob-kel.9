
package com.example.hematin;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.view.View;
import io.noties.markwon.Markwon;
import android.content.Intent;

import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.type.GenerativeBackend;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;

import java.util.concurrent.Executor;

public class AiAssistantActivity extends Activity {

    private EditText etAiQuestion;
    private LinearLayout chatContainer;
    private ScrollView aiScrollView;
    private TextView loadingMessage;
    private Button btnSendQuestion;
    private TextView navHome, navTrip, navMonitor, navProfile;
    private Markwon markwon;

    private GenerativeModelFutures model;
    private TripHistoryDatabase historyDatabase;

    private final StringBuilder conversationHistory =
            new StringBuilder();

    private boolean isGenerating = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_assistant);

        setupFiveButtonNavigation(R.id.navAI);
        historyDatabase = new TripHistoryDatabase(this);
        markwon = Markwon.create(this);

        etAiQuestion = findViewById(R.id.etAiQuestion);
        chatContainer = findViewById(R.id.chatContainer);
        aiScrollView = findViewById(R.id.aiScrollView);

        addChatMessage(
                "Halo! Saya HEMATIN AI. Ada yang bisa saya bantu seputar BBM dan perjalananmu?",
                false
        );
        btnSendQuestion = findViewById(R.id.btnSendQuestion);

        Button btnPromptFuel = findViewById(R.id.btnPromptFuel);
        Button btnPromptDriving = findViewById(R.id.btnPromptDriving);
        Button btnPromptCalculation = findViewById(R.id.btnPromptCalculation);

        initializeGemini();

        btnPromptFuel.setOnClickListener(v ->
                etAiQuestion.setText(
                        "Bagaimana cara menghemat BBM saat berkendara?"
                )
        );

        btnPromptDriving.setOnClickListener(v ->
                etAiQuestion.setText(
                        "Apa kebiasaan berkendara yang menyebabkan pemborosan BBM?"
                )
        );

        btnPromptCalculation.setOnClickListener(v ->
                etAiQuestion.setText(
                        "Bagaimana cara menghitung konsumsi BBM kendaraan?"
                )
        );

        btnSendQuestion.setOnClickListener(v ->
                sendQuestion()
        );
    }

    private void initializeGemini() {

        GenerativeModel firebaseAI =
                FirebaseAI.getInstance(
                        GenerativeBackend.googleAI()
                ).generativeModel("gemini-3.5-flash-lite");

        model = GenerativeModelFutures.from(firebaseAI);
    }


    // AI ASSISTANT: validasi pertanyaan -> gabungkan konteks riwayat -> minta jawaban Firebase AI -> tampilkan di chat.
    private void sendQuestion() {

        if (isGenerating) {
            return;
        }

        String question =
                etAiQuestion.getText().toString().trim();

        if (question.isEmpty()) {
            etAiQuestion.setError("Pertanyaan tidak boleh kosong");
            return;
        }

        if (model == null) {
            addChatMessage("AI belum siap. Silakan buka ulang halaman.", false);
            return;
        }

        isGenerating = true;
        btnSendQuestion.setEnabled(false);

        // Tampilkan pertanyaan pengguna
        addChatMessage(question, true);

        etAiQuestion.setText("");

        // Tampilkan indikator loading
        loadingMessage = addChatMessage(
                "HEMATIN AI sedang berpikir...",
                false
        );

        String applicationData = historyDatabase.getAiContext();

        String prompt =
                "Kamu adalah HEMATIN AI, asisten cerdas dalam aplikasi "
                        + "HEMATIN (Hitung Estimasi dan Manajemen Bensin).\n\n"

                        + "Bantu pengguna memahami konsumsi BBM, efisiensi kendaraan, "
                        + "estimasi biaya perjalanan, dan kebiasaan berkendara hemat.\n\n"

                        + "Gunakan bahasa Indonesia yang ramah, jelas, dan mudah dipahami.\n"
                        + "Berikan jawaban praktis dan terstruktur.\n"
                        + "Gunakan Markdown untuk format judul, daftar, dan teks tebal.\n"
                        + "Jangan mengarang data kendaraan atau hasil pengukuran.\n\n"

                        + "DATA NYATA DARI APLIKASI HEMATIN:\n"
                        + applicationData
                        + "\n"

                        + "RIWAYAT PERCAKAPAN:\n"
                        + conversationHistory
                        + "\nPERTANYAAN PENGGUNA:\n"
                        + question;

        Content content = new Content.Builder()
                .addText(prompt)
                .build();

        ListenableFuture<GenerateContentResponse> response =
                model.generateContent(content);

        Executor executor = MoreExecutors.directExecutor();

        Futures.addCallback(
                response,
                new FutureCallback<GenerateContentResponse>() {

                    @Override
                    public void onSuccess(GenerateContentResponse result) {

                        String answer = result.getText();

                        runOnUiThread(() -> {

                            isGenerating = false;
                            btnSendQuestion.setEnabled(true);

                            if (loadingMessage != null) {
                                chatContainer.removeView(loadingMessage);
                                loadingMessage = null;
                            }

                            if (answer == null || answer.trim().isEmpty()) {
                                addChatMessage(
                                        "Maaf, AI belum menghasilkan jawaban. Silakan coba lagi.",
                                        false
                                );
                                return;
                            }

                            addChatMessage(answer, false);

                            conversationHistory
                                    .append("Pengguna: ")
                                    .append(question)
                                    .append("\nHEMATIN AI: ")
                                    .append(answer)
                                    .append("\n\n");
                        });
                    }

                    @Override
                    public void onFailure(Throwable error) {

                        Log.e(
                                "HEMATIN_AI",
                                "Gagal mendapatkan jawaban Gemini",
                                error
                        );

                        runOnUiThread(() -> {

                            isGenerating = false;
                            btnSendQuestion.setEnabled(true);

                            if (loadingMessage != null) {
                                chatContainer.removeView(loadingMessage);
                                loadingMessage = null;
                            }

                            addChatMessage(
                                    "Maaf, terjadi kesalahan saat menghubungi HEMATIN AI. Periksa koneksi internet dan coba lagi.",
                                    false
                            );
                        });
                    }
                },
                executor
        );
    }



    private TextView addChatMessage(String message, boolean isUser) {

        TextView messageView = new TextView(this);

        // Pesan AI menggunakan Markdown, pesan pengguna menggunakan teks biasa
        if (isUser) {
            messageView.setText(message);
        } else {
            markwon.setMarkdown(messageView, message);
        }

        messageView.setTextSize(15);
        messageView.setTextColor(isUser
                ? getColor(R.color.text_on_accent)
                : getColor(R.color.text_primary));
        messageView.setLineSpacing(3f, 1f);
        messageView.setPadding(16, 12, 16, 12);

        // Lebar maksimum bubble
        messageView.setMaxWidth(
                (int) (getResources().getDisplayMetrics().widthPixels * 0.82f)
        );

        GradientDrawable background = new GradientDrawable();
        float density = getResources().getDisplayMetrics().density;
        float cornerRadius = 20 * density;

        if (isUser) {
            // Bubble pengguna
            background.setColor(getColor(R.color.accent_lime));
            background.setCornerRadii(new float[]{
                    cornerRadius, cornerRadius, cornerRadius, cornerRadius,
                    5 * density, 5 * density, cornerRadius, cornerRadius
            });

        } else {
            // Bubble AI
            background.setColor(getColor(R.color.glass_surface_solid));
            background.setStroke(
                    Math.round(density),
                    getColor(R.color.glass_border_green)
            );
            background.setCornerRadii(new float[]{
                    5 * density, 5 * density, cornerRadius, cornerRadius,
                    cornerRadius, cornerRadius, cornerRadius, cornerRadius
            });
        }

        messageView.setBackground(background);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(4, 7, 4, 7);

        if (isUser) {
            params.gravity = Gravity.END;
        } else {
            params.gravity = Gravity.START;
        }

        messageView.setLayoutParams(params);

        chatContainer.addView(messageView);

        // Otomatis menggulir ke pesan terbaru
        aiScrollView.post(() ->
                aiScrollView.fullScroll(View.FOCUS_DOWN)
        );

        return messageView;
    }


    private void setupFiveButtonNavigation(int selectedId) {

        TextView navHome = findViewById(R.id.navHome);
        TextView navTrip = findViewById(R.id.navTrip);
        TextView navAI = findViewById(R.id.navAI);
        TextView navMonitor = findViewById(R.id.navMonitor);
        TextView navProfile = findViewById(R.id.navProfile);

        TextView[] navItems = {
                navHome, navTrip, navAI, navMonitor, navProfile
        };

        // Semua tombol kembali ke warna abu-abu
        for (TextView item : navItems) {
            boolean isAiNavigation = item.getId() == R.id.navAI;
            item.setTextColor(isAiNavigation
                    ? Color.rgb(180, 244, 58)
                    : Color.rgb(148, 163, 184));
            if (!isAiNavigation) {
                item.setCompoundDrawableTintList(
                        android.content.res.ColorStateList.valueOf(
                                Color.rgb(148, 163, 184)
                        )
                );
            }
            item.setTypeface(null, android.graphics.Typeface.NORMAL);
        }

        // Beri warna hijau pada halaman yang sedang aktif
        if (selectedId != -1) {
            TextView selected = findViewById(selectedId);

            if (selected != null) {
                selected.setTextColor(Color.rgb(180, 244, 58));
                if (selected.getId() != R.id.navAI) {
                    selected.setCompoundDrawableTintList(
                            android.content.res.ColorStateList.valueOf(
                                    Color.rgb(180, 244, 58)
                            )
                    );
                }
                selected.setTypeface(
                        null,
                        android.graphics.Typeface.BOLD
                );
            }
        }

        navHome.setOnClickListener(v ->
                navigateTo(MainActivity.class));

        navTrip.setOnClickListener(v ->
                navigateTo(TripPlannerActivity.class));

        navAI.setOnClickListener(v ->
                navigateTo(AiAssistantActivity.class));

        navMonitor.setOnClickListener(v ->
                navigateTo(DrivingMonitorActivity.class));

        navProfile.setOnClickListener(v ->
                navigateTo(ProfileActivity.class));
    }

    private void navigateTo(Class<?> destination) {

        if (destination == getClass()) {
            return;
        }

        Intent intent = new Intent(this, destination);

        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP |
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        startActivity(intent);
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (historyDatabase != null) {
            historyDatabase.close();
        }
    }
}
