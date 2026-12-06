package com.kel9.hematin.ai;

import android.content.Context;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kel9.hematin.data.AppPreferences;
import com.kel9.hematin.data.HematinDatabase;
import com.kel9.hematin.data.TripRecordEntity;
import com.kel9.hematin.data.VehicleProfileEntity;
import com.kel9.hematin.domain.FormatUtils;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class GeminiAssistantService {

    public static class AiReply {
        public final String text;
        public final String sourceBadge;

        public AiReply(String text, String sourceBadge) {
            this.text = text;
            this.sourceBadge = sourceBadge;
        }
    }

    private static final String[] GEMINI_MODELS = new String[]{
            "gemini-2.5-flash",
            "gemini-2.0-flash"
    };

    private final Context context;
    private final AppPreferences prefs;
    private final HematinDatabase database;

    public GeminiAssistantService(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = new AppPreferences(this.context);
        this.database = HematinDatabase.getInstance(this.context);
    }

    public AiReply askAssistant(String userQuestion) {
        VehicleProfileEntity activeVehicle = database.vehicleProfileDao().getActiveProfileSync();
        List<TripRecordEntity> trips = database.tripRecordDao().getAllTripsSync();
        String routeSummary = prefs.getLastRouteSummary();
        String drivingSummary = prefs.getLastDrivingSummary();

        String contextBlock = buildContextPrompt(activeVehicle, trips, routeSummary, drivingSummary);
        String apiKey = prefs.getEffectiveGeminiApiKey();

        if (!apiKey.isEmpty()) {
            for (String model : GEMINI_MODELS) {
                String geminiText = callGeminiModel(model, apiKey, contextBlock, userQuestion);
                if (geminiText != null && !geminiText.trim().isEmpty()) {
                    return new AiReply(geminiText.trim(), "Gemini API (" + model + ")");
                }
            }
        }

        // Fallback asisten kontekstual lokal menggunakan data kendaraan & perjalanan nyata
        String fallback = buildContextualLocalAdvice(userQuestion, activeVehicle, trips, routeSummary, drivingSummary, apiKey.isEmpty());
        String badge = apiKey.isEmpty()
                ? "Asisten Kontekstual Lokal (API Key belum diisi)"
                : "Asisten Kontekstual Lokal (Luring/Cadangan)";
        return new AiReply(fallback, badge);
    }

    private String buildContextPrompt(VehicleProfileEntity vehicle,
                                      List<TripRecordEntity> trips,
                                      String routeSummary,
                                      String drivingSummary) {
        StringBuilder sb = new StringBuilder();
        sb.append("Anda adalah AI Fuel Assistant pada aplikasi Android HEMATIN (Hitung Estimasi & Manajemen Bensin).\n");
        sb.append("Jawab menggunakan Bahasa Indonesia yang ringkas, jelas, ramah, dan terstruktur.\n");
        sb.append("Ingatkan bila relevan bahwa perhitungan BBM bersifat estimasi dan sensor smartphone membaca gerakan perangkat, bukan aliran tangki BBM secara langsung.\n\n");

        if (vehicle != null) {
            sb.append("KONTEKS KENDARAAN AKTIF:\n")
                    .append("- Nama: ").append(vehicle.name).append(" (").append(vehicle.vehicleType).append(")\n")
                    .append("- Jenis BBM: ").append(vehicle.fuelType).append("\n")
                    .append("- Efisiensi: ").append(FormatUtils.formatEfficiency(vehicle.efficiencyKmPerLiter)).append("\n")
                    .append("- Harga per liter: ").append(FormatUtils.formatRupiah(vehicle.fuelPricePerLiter)).append("\n\n");
        }

        sb.append("RINGKASAN RUTE / KALKULATOR TERAKHIR:\n").append(routeSummary).append("\n\n");
        sb.append("RINGKASAN SENSOR BERKENDARA TERAKHIR:\n").append(drivingSummary).append("\n\n");

        if (trips != null && !trips.isEmpty()) {
            double totalKm = 0;
            double totalRp = 0;
            for (TripRecordEntity t : trips) {
                totalKm += t.distanceKm;
                totalRp += t.estimatedCostRp;
            }
            TripRecordEntity latest = trips.get(0);
            sb.append("RINGKASAN RIWAYAT LOKAL (ROOM):\n")
                    .append("- Jumlah catatan perjalanan: ").append(trips.size()).append("\n")
                    .append("- Total jarak tercatat: ").append(FormatUtils.formatDistanceKm(totalKm)).append("\n")
                    .append("- Total estimasi biaya BBM: ").append(FormatUtils.formatRupiah(totalRp)).append("\n")
                    .append("- Perjalanan terakhir: ").append(latest.originName).append(" -> ").append(latest.destinationName)
                    .append(" (").append(FormatUtils.formatDistanceKm(latest.distanceKm)).append(", ")
                    .append(FormatUtils.formatRupiah(latest.estimatedCostRp)).append(", Skor sensor: ").append(latest.drivingScore).append("/100)\n");
        }
        return sb.toString();
    }

    private String callGeminiModel(String model, String apiKey, String systemContext, String userQuestion) {
        HttpURLConnection conn = null;
        try {
            String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + model + ":generateContent?key=" + apiKey;
            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(9000);
            conn.setReadTimeout(14000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

            JsonObject part = new JsonObject();
            part.addProperty("text", systemContext + "\nPERTANYAAN PENGGUNA:\n" + userQuestion);
            JsonArray parts = new JsonArray();
            parts.add(part);
            JsonObject content = new JsonObject();
            content.add("parts", parts);
            JsonArray contents = new JsonArray();
            contents.add(content);
            JsonObject body = new JsonObject();
            body.add("contents", contents);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }

            if (conn.getResponseCode() == 200) {
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line);
                    }
                }
                JsonObject resp = JsonParser.parseString(sb.toString()).getAsJsonObject();
                JsonArray candidates = resp.getAsJsonArray("candidates");
                if (candidates != null && candidates.size() > 0) {
                    JsonObject candContent = candidates.get(0).getAsJsonObject().getAsJsonObject("content");
                    JsonArray candParts = candContent.getAsJsonArray("parts");
                    if (candParts != null && candParts.size() > 0) {
                        return candParts.get(0).getAsJsonObject().get("text").getAsString();
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
        return null;
    }

    private String buildContextualLocalAdvice(String question,
                                              VehicleProfileEntity vehicle,
                                              List<TripRecordEntity> trips,
                                              String routeSummary,
                                              String drivingSummary,
                                              boolean missingKey) {
        String q = question != null ? question.toLowerCase() : "";
        StringBuilder out = new StringBuilder();

        String vName = vehicle != null ? vehicle.name : "Kendaraan Anda";
        String vType = vehicle != null ? vehicle.vehicleType : "Kendaraan";
        double eff = vehicle != null ? vehicle.efficiencyKmPerLiter : 35.0;
        double price = vehicle != null ? vehicle.fuelPricePerLiter : 10000.0;
        double costPerKm = eff > 0 ? (price / eff) : 0;

        out.append("Analisis Kontekstual HEMATIN untuk ").append(vName).append(" (").append(vType).append("):\n");
        out.append("• Efisiensi acuan: ").append(FormatUtils.formatEfficiency(eff))
                .append(" (~").append(FormatUtils.formatRupiah(costPerKm)).append("/km).\n\n");

        if (q.contains("rute") || q.contains("banding")) {
            out.append("Perbandingan & Strategi Rute:\n")
                    .append("• ").append(routeSummary).append("\n")
                    .append("• Pilih rute dengan kombinasi jarak pendek dan arus lalu lintas stabil. Rute yang sedikit lebih jauh (misal +1–2 km) namun minim kemacetan stop-and-go sering kali lebih hemat BBM dibanding jalur pendek yang padat.\n\n");
        } else if (q.contains("sensor") || q.contains("pola") || q.contains("evaluasi") || q.contains("monitor")) {
            out.append("Evaluasi Pola Berkendara:\n")
                    .append("• Status sensor terakhir: ").append(drivingSummary).append("\n")
                    .append("• Kurangi bukaan gas mendadak dan jaga jarak aman agar tidak sering melakukan pengereman keras.\n")
                    .append("• Catatan: indikator ini dihitung dari accelerometer & gyroscope smartphone (pastikan ponsel terpasang di dudukan yang stabil), bukan sensor injektor/tangki kendaraan.\n\n");
        } else if (q.contains("biaya") || q.contains("hitung") || q.contains("estimasi")) {
            out.append("Analisis Estimasi Biaya BBM:\n")
                    .append("• Rencana terkini: ").append(routeSummary).append("\n");
            if (trips != null && !trips.isEmpty()) {
                double totalRp = 0;
                double totalKm = 0;
                for (TripRecordEntity t : trips) {
                    totalRp += t.estimatedCostRp;
                    totalKm += t.distanceKm;
                }
                out.append("• Akumulasi ").append(trips.size()).append(" perjalanan tersimpan: ")
                        .append(FormatUtils.formatDistanceKm(totalKm)).append(" dengan estimasi total ")
                        .append(FormatUtils.formatRupiah(totalRp)).append(".\n");
            }
            out.append("• Siapkan cadangan biaya sekitar 10–15% untuk mengantisipasi kemacetan atau pengalihan jalan.\n\n");
        } else {
            out.append("Rekomendasi Penghematan BBM:\n")
                    .append("1. Pertahankan kecepatan ekonomis dan stabil (sekitar 40–60 km/jam untuk motor atau 60–80 km/jam di jalan bebas hambatan untuk mobil).\n")
                    .append("2. Hindari akselerasi dan pengereman mendadak yang terdeteksi pada Driving Monitor.\n")
                    .append("3. Periksa tekanan ban secara berkala dan hindari beban berlebih di kendaraan.\n")
                    .append("4. Manfaatkan perbandingan alternatif rute di menu Trip sebelum berangkat.\n\n");
        }

        if (missingKey) {
            out.append("(Info: Anda dapat memasukkan GEMINI_API_KEY pada menu Pengaturan atau local.properties untuk mengaktifkan respons generatif langsung dari layanan Google Gemini API.)");
        }
        return out.toString();
    }
}
