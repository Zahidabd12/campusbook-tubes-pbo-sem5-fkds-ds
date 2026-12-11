
package com.campusbook.service;

import com.campusbook.model.Facility;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Service untuk mengelola data fasilitas melalui PHP REST API.
 *
 * Mendukung:
 * - Mengambil seluruh fasilitas
 * - Mencari fasilitas berdasarkan nama
 * - Memfilter fasilitas berdasarkan jenis
 * - Mengambil fasilitas aktif
 * - Menambahkan fasilitas
 * - Memperbarui fasilitas
 * - Menonaktifkan fasilitas (soft delete)
 * - Mengaktifkan kembali fasilitas
 */
public class FacilityService {

    private static final String ENDPOINT = "/facilities/";

    private final ApiClient apiClient;

    /**
     * Constructor menggunakan ApiClient yang sudah dikonfigurasi.
     */
    public FacilityService(ApiClient apiClient) {
        if (apiClient == null) {
            throw new IllegalArgumentException(
                    "ApiClient tidak boleh null."
            );
        }

        this.apiClient = apiClient;
    }

    /**
     * Mengambil seluruh fasilitas dari API.
     */
    public List<Facility> getAllFacilities() {
        String response = apiClient.get(ENDPOINT);
        return parseFacilityList(response);
    }

    /**
     * Mencari fasilitas berdasarkan nama.
     */
    public List<Facility> searchFacilities(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return getAllFacilities();
        }

        String encodedKeyword = URLEncoder.encode(
                keyword.trim(),
                StandardCharsets.UTF_8
        );

        String response = apiClient.get(
                ENDPOINT + "?search=" + encodedKeyword
        );

        return parseFacilityList(response);
    }

    /**
     * Memfilter fasilitas berdasarkan jenis.
     */
    public List<Facility> filterByType(String type) {
        if (type == null || type.isBlank()) {
            return getAllFacilities();
        }

        String encodedType = URLEncoder.encode(
                type.trim(),
                StandardCharsets.UTF_8
        );

        String response = apiClient.get(
                ENDPOINT + "?type=" + encodedType
        );

        return parseFacilityList(response);
    }

    /**
     * Mengambil fasilitas yang masih aktif.
     */
    public List<Facility> getActiveFacilities() {
        String response = apiClient.get(
                ENDPOINT + "?active=1"
        );

        return parseFacilityList(response);
    }

    /**
     * Menambahkan fasilitas baru.
     *
     * @return objek Facility yang dibuat,
     *         termasuk ID dari database.
     */
    public Facility addFacility(
            String name,
            String type,
            int capacity,
            String description) {

        validateFacilityData(name, type, capacity);

        String cleanName = name.trim();
        String cleanType = type.trim();
        String cleanDescription = normalizeDescription(description);

        JsonObject payload = new JsonObject();
        payload.addProperty("name", cleanName);
        payload.addProperty("type", cleanType);
        payload.addProperty("capacity", capacity);
        payload.addProperty("description", cleanDescription);

        String response = apiClient.post(
                ENDPOINT,
                payload.toString()
        );

        JsonObject result = parseResponse(response);

        if (!result.has("id") || result.get("id").isJsonNull()) {
            throw new RuntimeException(
                    "Respons API tidak menyertakan ID fasilitas baru."
            );
        }

        int id;

        try {
            id = result.get("id").getAsInt();
        } catch (RuntimeException e) {
            throw new RuntimeException(
                    "ID fasilitas dari API tidak valid.",
                    e
            );
        }

        if (id <= 0) {
            throw new RuntimeException(
                    "ID fasilitas dari API tidak valid."
            );
        }

        return new Facility(
                id,
                cleanName,
                cleanType,
                capacity,
                true,
                cleanDescription
        );
    }

    /**
     * Memperbarui data fasilitas.
     */
    public void updateFacility(Facility facility) {
        if (facility == null) {
            throw new IllegalArgumentException(
                    "Facility tidak boleh null."
            );
        }

        if (facility.getId() <= 0) {
            throw new IllegalArgumentException(
                    "ID fasilitas tidak valid."
            );
        }

        validateFacilityData(
                facility.getName(),
                facility.getType(),
                facility.getCapacity()
        );

        JsonObject payload = new JsonObject();
        payload.addProperty("name", facility.getName().trim());
        payload.addProperty("type", facility.getType().trim());
        payload.addProperty("capacity", facility.getCapacity());
        payload.addProperty("active", facility.isActive());
        payload.addProperty(
                "description",
                normalizeDescription(facility.getDescription())
        );

        String response = apiClient.put(
                ENDPOINT + "?id=" + facility.getId(),
                payload.toString()
        );

        parseResponse(response);
    }

    /**
     * Menonaktifkan fasilitas melalui soft delete.
     */
    public void deactivateFacility(int id) {
        validateFacilityId(id);

        String response = apiClient.delete(
                ENDPOINT + "?id=" + id
        );

        parseResponse(response);
    }

    /**
     * Mengaktifkan kembali fasilitas yang sebelumnya nonaktif.
     */
    public void activateFacility(int id) {
        validateFacilityId(id);

        Facility facility = getAllFacilities().stream()
                .filter(item -> item.getId() == id)
                .findFirst()
                .orElseThrow(() -> new RuntimeException(
                        "Fasilitas dengan ID " + id + " tidak ditemukan."
                ));

        if (facility.isActive()) {
            throw new IllegalArgumentException(
                    "Fasilitas tersebut sudah aktif."
            );
        }

        Facility activatedFacility = new Facility(
                facility.getId(),
                facility.getName(),
                facility.getType(),
                facility.getCapacity(),
                true,
                facility.getDescription()
        );

        updateFacility(activatedFacility);
    }

    /**
     * Mengubah respons JSON API menjadi daftar objek Facility.
     */
    private List<Facility> parseFacilityList(String response) {
        JsonObject result = parseResponse(response);

        if (!result.has("data")
                || !result.get("data").isJsonArray()) {
            throw new RuntimeException(
                    "Format respons API tidak memiliki data fasilitas yang valid."
            );
        }

        JsonArray data = result.getAsJsonArray("data");
        List<Facility> facilities = new ArrayList<>();

        for (JsonElement element : data) {
            if (!element.isJsonObject()) {
                throw new RuntimeException(
                        "Format data fasilitas tidak valid."
                );
            }

            JsonObject item = element.getAsJsonObject();

            Facility facility = new Facility(
                    getRequiredInt(item, "id"),
                    getRequiredString(item, "name"),
                    getRequiredString(item, "type"),
                    getRequiredInt(item, "capacity"),
                    parseActive(item.get("active")),
                    getOptionalString(item, "description")
            );

            facilities.add(facility);
        }

        return facilities;
    }

    /**
     * Memeriksa respons JSON API dan memastikan operasi berhasil.
     *
     * Pesan error dari API dipertahankan agar mudah ditelusuri.
     */
    private JsonObject parseResponse(String response) {
        if (response == null || response.isBlank()) {
            throw new RuntimeException(
                    "Respons API kosong."
            );
        }

        JsonElement parsed;

        try {
            parsed = JsonParser.parseString(response);
        } catch (RuntimeException e) {
            throw new RuntimeException(
                    "Respons Facility API bukan JSON yang valid.",
                    e
            );
        }

        if (!parsed.isJsonObject()) {
            throw new RuntimeException(
                    "Format respons Facility API tidak valid."
            );
        }

        JsonObject result = parsed.getAsJsonObject();

        if (!result.has("success")
                || result.get("success").isJsonNull()
                || !result.get("success").isJsonPrimitive()
                || !result.get("success").getAsJsonPrimitive().isBoolean()) {

            throw new RuntimeException(
                    "Respons API tidak memiliki status keberhasilan yang valid."
            );
        }

        if (!result.get("success").getAsBoolean()) {
            String message = getOptionalString(result, "message");

            if (message.isBlank()) {
                message = "Operasi API gagal.";
            }

            throw new RuntimeException(message);
        }

        return result;
    }

    /**
     * Mengambil nilai integer wajib dari objek JSON.
     */
    private int getRequiredInt(JsonObject item, String key) {
        if (!item.has(key)
                || item.get(key).isJsonNull()
                || !item.get(key).isJsonPrimitive()) {

            throw new RuntimeException(
                    "Data fasilitas tidak memiliki nilai " + key + " yang valid."
            );
        }

        try {
            return item.get(key).getAsInt();
        } catch (RuntimeException e) {
            throw new RuntimeException(
                    "Nilai " + key + " pada data fasilitas tidak valid.",
                    e
            );
        }
    }

    /**
     * Mengambil nilai String wajib dari objek JSON.
     */
    private String getRequiredString(JsonObject item, String key) {
        if (!item.has(key)
                || item.get(key).isJsonNull()
                || !item.get(key).isJsonPrimitive()
                || !item.get(key).getAsJsonPrimitive().isString()) {

            throw new RuntimeException(
                    "Data fasilitas tidak memiliki nilai " + key + " yang valid."
            );
        }

        return item.get(key).getAsString();
    }

    /**
     * Mengambil nilai String opsional dari objek JSON.
     */
    private String getOptionalString(JsonObject item, String key) {
        if (!item.has(key) || item.get(key).isJsonNull()) {
            return "";
        }

        return item.get(key).getAsString();
    }

    /**
     * Menangani nilai active dari MySQL yang dapat berbentuk
     * angka 0/1 maupun boolean.
     */
    private boolean parseActive(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return false;
        }

        if (!element.isJsonPrimitive()) {
            throw new RuntimeException(
                    "Format status aktif fasilitas tidak valid."
            );
        }

        if (element.getAsJsonPrimitive().isBoolean()) {
            return element.getAsBoolean();
        }

        if (element.getAsJsonPrimitive().isNumber()) {
            int value = element.getAsInt();

            if (value == 0 || value == 1) {
                return value == 1;
            }
        }

        throw new RuntimeException(
                "Nilai status aktif fasilitas harus berupa boolean atau angka 0/1."
        );
    }

    /**
     * Menormalisasi deskripsi agar tidak bernilai null.
     */
    private String normalizeDescription(String description) {
        return description == null ? "" : description.trim();
    }

    /**
     * Memvalidasi ID fasilitas.
     */
    private void validateFacilityId(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException(
                    "ID fasilitas tidak valid."
            );
        }
    }

    /**
     * Validasi data sebelum dikirim ke API.
     */
    private void validateFacilityData(
            String name,
            String type,
            int capacity) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Nama fasilitas tidak boleh kosong."
            );
        }

        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException(
                    "Jenis fasilitas tidak boleh kosong."
            );
        }

        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Kapasitas harus lebih dari 0."
            );
        }
    }
}
