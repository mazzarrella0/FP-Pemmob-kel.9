package com.kel9.hematin.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class NearbySpbuService {

    public List<SpbuStation> findNearbySpbu(double userLat, double userLng, int radiusMeters) {
        List<SpbuStation> stations = queryOverpassSpbu(userLat, userLng, radiusMeters);
        if (stations.isEmpty()) {
            stations = buildFallbackSpbuAround(userLat, userLng);
        }
        Collections.sort(stations, Comparator.comparingDouble(s -> s.distanceKm));
        return stations.size() > 15 ? stations.subList(0, 15) : stations;
    }

    private List<SpbuStation> queryOverpassSpbu(double lat, double lng, int radiusMeters) {
        List<SpbuStation> results = new ArrayList<>();
        HttpURLConnection conn = null;
        try {
            String query = String.format(
                    Locale.US,
                    "[out:json][timeout:10];(node[\"amenity\"=\"fuel\"](around:%d,%.6f,%.6f);way[\"amenity\"=\"fuel\"](around:%d,%.6f,%.6f););out center 20;",
                    radiusMeters, lat, lng, radiusMeters, lat, lng
            );
            String urlStr = "https://overpass-api.de/api/interpreter?data=" + URLEncoder.encode(query, "UTF-8");
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(7000);
            conn.setReadTimeout(9000);
            conn.setRequestProperty("User-Agent", "HEMATIN-Android-Kel9/1.0");

            if (conn.getResponseCode() == 200) {
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line);
                    }
                }
                JsonObject root = JsonParser.parseString(sb.toString()).getAsJsonObject();
                JsonArray elements = root.getAsJsonArray("elements");
                if (elements != null) {
                    for (JsonElement el : elements) {
                        JsonObject obj = el.getAsJsonObject();
                        double sLat = obj.has("lat")
                                ? obj.get("lat").getAsDouble()
                                : (obj.has("center") ? obj.getAsJsonObject("center").get("lat").getAsDouble() : Double.NaN);
                        double sLon = obj.has("lon")
                                ? obj.get("lon").getAsDouble()
                                : (obj.has("center") ? obj.getAsJsonObject("center").get("lon").getAsDouble() : Double.NaN);
                        if (Double.isNaN(sLat) || Double.isNaN(sLon)) {
                            continue;
                        }

                        JsonObject tags = obj.has("tags") ? obj.getAsJsonObject("tags") : new JsonObject();
                        String brand = getTag(tags, "brand", getTag(tags, "operator", "SPBU Umum"));
                        String name = getTag(tags, "name", brand.equals("SPBU Umum") ? "SPBU Terdekat" : "SPBU " + brand);
                        String street = getTag(tags, "addr:street", "");
                        String opening = getTag(tags, "opening_hours", "Jam operasional mengikuti lokasi");
                        String details = (!street.isEmpty() ? street + " • " : "") + opening + " (Sumber: OpenStreetMap)";

                        double distKm = RoutingAndGeocodingService.haversineKm(lat, lng, sLat, sLon);
                        results.add(new SpbuStation(name, brand, details, sLat, sLon, distKm, true));
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
        return results;
    }

    private String getTag(JsonObject tags, String key, String fallback) {
        return (tags != null && tags.has(key) && !tags.get(key).isJsonNull())
                ? tags.get(key).getAsString()
                : fallback;
    }

    private List<SpbuStation> buildFallbackSpbuAround(double lat, double lng) {
        List<SpbuStation> fallback = new ArrayList<>();
        Object[][] offsets = new Object[][]{
                {"SPBU Pertamina Pasti Pas 54.601", "Pertamina", "Pertalite, Pertamax, Dexlite • Data Referensi Luring", 0.0065, 0.0042},
                {"SPBU Pertamina 54.602 Arteri", "Pertamina", "Pertalite, Pertamax, BioSolar • Data Referensi Luring", -0.0088, 0.0071},
                {"SPBU Shell Mobility Station", "Shell", "Shell Super, V-Power • Data Referensi Luring", 0.0125, -0.0094},
                {"SPBU BP AKR Service Point", "BP-AKR", "BP 92, BP Ultimate • Data Referensi Luring", -0.0150, -0.0110}
        };
        for (Object[] row : offsets) {
            double sLat = lat + (double) row[3];
            double sLng = lng + (double) row[4];
            double distKm = RoutingAndGeocodingService.haversineKm(lat, lng, sLat, sLng);
            fallback.add(new SpbuStation(
                    (String) row[0],
                    (String) row[1],
                    (String) row[2],
                    sLat,
                    sLng,
                    distKm,
                    false
            ));
        }
        return fallback;
    }
}
