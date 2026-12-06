package com.kel9.hematin.service;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kel9.hematin.data.AppPreferences;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RoutingAndGeocodingService {

    public static class GeoPlace {
        public final String displayName;
        public final double latitude;
        public final double longitude;

        public GeoPlace(String displayName, double latitude, double longitude) {
            this.displayName = displayName;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }

    private final Context context;
    private final AppPreferences prefs;

    public RoutingAndGeocodingService(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = new AppPreferences(this.context);
    }

    public GeoPlace resolveDestination(String query) {
        if (query == null || query.trim().isEmpty()) {
            return null;
        }
        String trimmed = query.trim();

        // 0. Jika pengguna memasukkan format koordinat "lat, lng"
        if (trimmed.contains(",")) {
            String[] parts = trimmed.split(",");
            if (parts.length == 2) {
                try {
                    double lat = Double.parseDouble(parts[0].trim());
                    double lng = Double.parseDouble(parts[1].trim());
                    if (Math.abs(lat) <= 90 && Math.abs(lng) <= 180) {
                        return new GeoPlace(String.format(Locale.US, "Titik Koordinat (%.4f, %.4f)", lat, lng), lat, lng);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }

        // 1. Coba Geocoder bawaan Android
        try {
            if (Geocoder.isPresent()) {
                Geocoder geocoder = new Geocoder(context, Locale.forLanguageTag("id-ID"));
                List<Address> addresses = geocoder.getFromLocationName(trimmed, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address a = addresses.get(0);
                    String label = a.getFeatureName() != null ? a.getFeatureName() : trimmed;
                    if (a.getSubAdminArea() != null) {
                        label += ", " + a.getSubAdminArea();
                    }
                    return new GeoPlace(label, a.getLatitude(), a.getLongitude());
                }
            }
        } catch (Exception ignored) {
        }

        // 2. Coba Nominatim OpenStreetMap API
        try {
            String encoded = URLEncoder.encode(trimmed, "UTF-8");
            String urlStr = "https://nominatim.openstreetmap.org/search?format=json&limit=1&countrycodes=id&q=" + encoded;
            String json = httpGet(urlStr);
            JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
            if (arr.size() > 0) {
                JsonObject obj = arr.get(0).getAsJsonObject();
                double lat = Double.parseDouble(obj.get("lat").getAsString());
                double lon = Double.parseDouble(obj.get("lon").getAsString());
                String display = obj.has("display_name") ? obj.get("display_name").getAsString() : trimmed;
                if (display.length() > 65) {
                    display = display.substring(0, 62) + "...";
                }
                return new GeoPlace(display, lat, lon);
            }
        } catch (Exception ignored) {
        }

        // 3. Kamus lokasi populer Indonesia untuk mode luring / emulator
        return lookupBuiltInIndonesianPlace(trimmed);
    }

    private GeoPlace lookupBuiltInIndonesianPlace(String query) {
        String q = query.toLowerCase(Locale.ROOT);
        if (q.contains("its") || q.contains("sukolilo") || q.contains("sepuluh nopember")) {
            return new GeoPlace("Kampus ITS Sukolilo, Surabaya", -7.2819, 112.7953);
        } else if (q.contains("unair")) {
            return new GeoPlace("Kampus C UNAIR, Surabaya", -7.2683, 112.7842);
        } else if (q.contains("tunjungan")) {
            return new GeoPlace("Tunjungan Plaza, Surabaya", -7.2624, 112.7381);
        } else if (q.contains("gubeng")) {
            return new GeoPlace("Stasiun Surabaya Gubeng", -7.2653, 112.7520);
        } else if (q.contains("juanda") || q.contains("bandara")) {
            return new GeoPlace("Bandara Internasional Juanda, Sidoarjo", -7.3798, 112.7869);
        } else if (q.contains("sidoarjo")) {
            return new GeoPlace("Alun-Alun Sidoarjo", -7.4478, 112.7183);
        } else if (q.contains("gresik")) {
            return new GeoPlace("Pusat Kota Gresik", -7.1566, 112.6555);
        } else if (q.contains("malang") || q.contains("ub")) {
            return new GeoPlace("Kota Malang (Universitas Brawijaya)", -7.9526, 112.6145);
        } else if (q.contains("monas") || q.contains("jakarta")) {
            return new GeoPlace("Monumen Nasional (Monas), Jakarta Pusat", -6.1754, 106.8272);
        } else if (q.contains("ugm") || q.contains("jogja") || q.contains("yogyakarta")) {
            return new GeoPlace("Universitas Gadjah Mada, Yogyakarta", -7.7713, 110.3775);
        } else if (q.contains("bandung") || q.contains("itb")) {
            return new GeoPlace("ITB Ganesha, Bandung", -6.8915, 107.6107);
        }
        return null;
    }

    public List<RouteOption> fetchRoutes(double originLat,
                                         double originLng,
                                         double destLat,
                                         double destLng,
                                         double efficiencyKmPerLiter,
                                         double fuelPricePerLiter) {
        List<RouteOption> routes = new ArrayList<>();

        // 1. Jika Google Maps/Routes API Key dikonfigurasi, coba Google Routes API v2 terlebih dahulu
        String mapsKey = prefs.getEffectiveMapsApiKey();
        if (!mapsKey.isEmpty()) {
            routes = tryGoogleRoutesApi(originLat, originLng, destLat, destLng, mapsKey);
        }

        // 2. Layanan rute terbuka OSRM (mendukung alternatif rute & geometri jalan nyata)
        if (routes.isEmpty()) {
            routes = tryOsrmRoutes(originLat, originLng, destLat, destLng);
        }

        // 3. Fallback estimasi koridor luring apabila jaringan tidak tersedia
        if (routes.isEmpty()) {
            routes = buildOfflineFallbackRoutes(originLat, originLng, destLat, destLng);
        }

        for (RouteOption option : routes) {
            option.applyFuelProfile(efficiencyKmPerLiter, fuelPricePerLiter);
        }
        return routes;
    }

    private List<RouteOption> tryGoogleRoutesApi(double oLat, double oLng, double dLat, double dLng, String apiKey) {
        List<RouteOption> list = new ArrayList<>();
        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://routes.googleapis.com/directions/v2:computeRoutes");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(7000);
            conn.setReadTimeout(9000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("X-Goog-Api-Key", apiKey);
            conn.setRequestProperty("X-Goog-FieldMask", "routes.distanceMeters,routes.duration,routes.description,routes.polyline.encodedPolyline");

            JsonObject payload = new JsonObject();
            payload.add("origin", makeWaypoint(oLat, oLng));
            payload.add("destination", makeWaypoint(dLat, dLng));
            payload.addProperty("travelMode", "DRIVE");
            payload.addProperty("computeAlternativeRoutes", true);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
            }

            if (conn.getResponseCode() == 200) {
                String body = readStream(conn.getInputStream());
                JsonObject root = JsonParser.parseString(body).getAsJsonObject();
                if (root.has("routes")) {
                    JsonArray arr = root.getAsJsonArray("routes");
                    for (int i = 0; i < arr.size(); i++) {
                        JsonObject r = arr.get(i).getAsJsonObject();
                        double distKm = r.get("distanceMeters").getAsDouble() / 1000.0;
                        String durStr = r.get("duration").getAsString().replace("s", "");
                        double durMin = Double.parseDouble(durStr) / 60.0;
                        String desc = r.has("description") && !r.get("description").getAsString().isEmpty()
                                ? r.get("description").getAsString()
                                : (i == 0 ? "Rute Utama" : "Rute Alternatif " + i);
                        List<double[]> poly = new ArrayList<>();
                        if (r.has("polyline") && r.getAsJsonObject("polyline").has("encodedPolyline")) {
                            poly = decodePolyline(r.getAsJsonObject("polyline").get("encodedPolyline").getAsString());
                        }
                        list.add(new RouteOption(
                                (i == 0 ? "Rute Utama: " : "Alternatif " + i + ": ") + desc,
                                "Google Routes API",
                                distKm,
                                durMin,
                                poly
                        ));
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
        return list;
    }

    private JsonObject makeWaypoint(double lat, double lng) {
        JsonObject latLng = new JsonObject();
        latLng.addProperty("latitude", lat);
        latLng.addProperty("longitude", lng);
        JsonObject loc = new JsonObject();
        loc.add("latLng", latLng);
        JsonObject wp = new JsonObject();
        wp.add("location", loc);
        return wp;
    }

    private List<RouteOption> tryOsrmRoutes(double oLat, double oLng, double dLat, double dLng) {
        List<RouteOption> list = new ArrayList<>();
        try {
            String urlStr = String.format(
                    Locale.US,
                    "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?alternatives=true&overview=full&geometries=geojson",
                    oLng, oLat, dLng, dLat
            );
            String json = httpGet(urlStr);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (root.has("routes")) {
                JsonArray routesArr = root.getAsJsonArray("routes");
                for (int i = 0; i < routesArr.size(); i++) {
                    JsonObject r = routesArr.get(i).getAsJsonObject();
                    double distKm = r.get("distance").getAsDouble() / 1000.0;
                    double durMin = r.get("duration").getAsDouble() / 60.0;
                    List<double[]> coords = new ArrayList<>();
                    if (r.has("geometry")) {
                        JsonArray geoCoords = r.getAsJsonObject("geometry").getAsJsonArray("coordinates");
                        for (JsonElement el : geoCoords) {
                            JsonArray pt = el.getAsJsonArray();
                            double lng = pt.get(0).getAsDouble();
                            double lat = pt.get(1).getAsDouble();
                            coords.add(new double[]{lat, lng});
                        }
                    }
                    String title = (i == 0)
                            ? "Rute Utama (Rekomendasi Tercepat)"
                            : "Rute Alternatif " + i;
                    list.add(new RouteOption(title, "OSRM / OpenStreetMap", distKm, durMin, coords));
                }
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private List<RouteOption> buildOfflineFallbackRoutes(double oLat, double oLng, double dLat, double dLng) {
        List<RouteOption> list = new ArrayList<>();
        double straightKm = haversineKm(oLat, oLng, dLat, dLng);
        double primaryKm = Math.max(0.5, straightKm * 1.28);
        double primaryMin = Math.max(2.0, (primaryKm / 36.0) * 60.0);

        List<double[]> primaryPath = interpolateCurvedPath(oLat, oLng, dLat, dLng, 0.0022);
        list.add(new RouteOption(
                "Rute Utama (Arteri Perkotaan)",
                "Estimasi Jarak Jalan (Mode Luring)",
                primaryKm,
                primaryMin,
                primaryPath
        ));

        if (straightKm >= 1.5) {
            double altKm = primaryKm * 1.14;
            double altMin = Math.max(2.0, (altKm / 42.0) * 60.0);
            List<double[]> altPath = interpolateCurvedPath(oLat, oLng, dLat, dLng, -0.0035);
            list.add(new RouteOption(
                    "Rute Alternatif (Jalur Lingkar)",
                    "Estimasi Jarak Jalan (Mode Luring)",
                    altKm,
                    altMin,
                    altPath
            ));
        }
        return list;
    }

    private List<double[]> interpolateCurvedPath(double oLat, double oLng, double dLat, double dLng, double bendOffset) {
        List<double[]> points = new ArrayList<>();
        int steps = 16;
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double arc = Math.sin(Math.PI * t) * bendOffset;
            double lat = oLat + (dLat - oLat) * t + arc;
            double lng = oLng + (dLng - oLng) * t - arc;
            points.add(new double[]{lat, lng});
        }
        return points;
    }

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return r * c;
    }

    private List<double[]> decodePolyline(String encoded) {
        List<double[]> poly = new ArrayList<>();
        int index = 0, len = encoded.length();
        int lat = 0, lng = 0;
        while (index < len) {
            int b, shift = 0, result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlat = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lat += dlat;
            shift = 0;
            result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlng = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lng += dlng;
            poly.add(new double[]{lat / 1E5, lng / 1E5});
        }
        return poly;
    }

    private String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(6500);
            conn.setReadTimeout(8500);
            conn.setRequestProperty("User-Agent", "HEMATIN-Android-Kel9/1.0");
            conn.setRequestProperty("Accept", "application/json");
            if (conn.getResponseCode() != 200) {
                throw new IllegalStateException("HTTP " + conn.getResponseCode());
            }
            return readStream(conn.getInputStream());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private String readStream(InputStream is) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }
}
