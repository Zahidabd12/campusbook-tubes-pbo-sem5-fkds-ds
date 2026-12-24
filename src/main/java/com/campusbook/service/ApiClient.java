package com.campusbook.service;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * HTTP/JSON API client for communicating with the CampusBook PHP REST API.
 * Matches the Final Class Diagram signature for ApiClient and provides
 * Indonesian error messages, HTTP status handling, and custom request headers.
 */
public class ApiClient {
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);

    private String baseUrl;
    private final HttpClient httpClient;
    private final Duration requestTimeout;
    private final Map<String, String> defaultHeaders = new LinkedHashMap<>();
    private int lastStatusCode;

    /**
     * Representasi terstruktur dari respons HTTP (kode status dan isi body).
     */
    public static class ApiResponse {
        private final int statusCode;
        private final String body;

        public ApiResponse(int statusCode, String body) {
            this.statusCode = statusCode;
            this.body = (body != null) ? body : "";
        }

        public int getStatusCode() {
            return statusCode;
        }

        public String getBody() {
            return body;
        }

        public boolean isSuccess() {
            return statusCode >= 200 && statusCode < 300;
        }
    }

    /**
     * Unchecked exception untuk kegagalan komunikasi atau respons HTTP error dari API.
     * Mewarisi {@link RuntimeException} sehingga kompatibel dengan caller yang sudah ada
     * seperti {@link AuthService} dan {@code LoginController}.
     */
    public static class ApiException extends RuntimeException {
        private final int statusCode;
        private final String responseBody;

        public ApiException(String message, int statusCode, String responseBody) {
            super(message);
            this.statusCode = statusCode;
            this.responseBody = (responseBody != null) ? responseBody : "";
        }

        public ApiException(String message, int statusCode, String responseBody, Throwable cause) {
            super(message, cause);
            this.statusCode = statusCode;
            this.responseBody = (responseBody != null) ? responseBody : "";
        }

        public int getStatusCode() {
            return statusCode;
        }

        public String getResponseBody() {
            return responseBody;
        }
    }

    public ApiClient(String baseUrl) {
        this(baseUrl, DEFAULT_TIMEOUT);
    }

    public ApiClient(String baseUrl, Duration timeout) {
        setBaseUrl(baseUrl);
        this.requestTimeout = (timeout != null && !timeout.isNegative() && !timeout.isZero())
                ? timeout
                : DEFAULT_TIMEOUT;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(this.requestTimeout)
                .build();
    }

    public String get(String url) {
        return get(url, null);
    }

    public String get(String url, Map<String, String> headers) {
        HttpRequest request = newRequestBuilder(url, headers, false)
                .GET()
                .build();
        return sendCompat(request);
    }

    public String post(String url, String data) {
        return post(url, data, null);
    }

    public String post(String url, String data, Map<String, String> headers) {
        HttpRequest request = newRequestBuilder(url, headers, true)
                .POST(HttpRequest.BodyPublishers.ofString(data != null ? data : "{}"))
                .build();
        return sendCompat(request);
    }

    public String put(String url, String data) {
        return put(url, data, null);
    }

    public String put(String url, String data, Map<String, String> headers) {
        HttpRequest request = newRequestBuilder(url, headers, true)
                .PUT(HttpRequest.BodyPublishers.ofString(data != null ? data : "{}"))
                .build();
        return sendCompat(request);
    }

    public String delete(String url) {
        return delete(url, null);
    }

    public String delete(String url, Map<String, String> headers) {
        HttpRequest request = newRequestBuilder(url, headers, false)
                .DELETE()
                .build();
        return sendCompat(request);
    }

    // --- Method dengan inspeksi status HTTP lengkap & mode ketat ---

    public ApiResponse getResponse(String url) {
        return getResponse(url, null);
    }

    public ApiResponse getResponse(String url, Map<String, String> headers) {
        HttpRequest request = newRequestBuilder(url, headers, false)
                .GET()
                .build();
        return execute(request);
    }

    public ApiResponse postResponse(String url, String data) {
        return postResponse(url, data, null);
    }

    public ApiResponse postResponse(String url, String data, Map<String, String> headers) {
        HttpRequest request = newRequestBuilder(url, headers, true)
                .POST(HttpRequest.BodyPublishers.ofString(data != null ? data : "{}"))
                .build();
        return execute(request);
    }

    public ApiResponse putResponse(String url, String data) {
        return putResponse(url, data, null);
    }

    public ApiResponse putResponse(String url, String data, Map<String, String> headers) {
        HttpRequest request = newRequestBuilder(url, headers, true)
                .PUT(HttpRequest.BodyPublishers.ofString(data != null ? data : "{}"))
                .build();
        return execute(request);
    }

    public ApiResponse deleteResponse(String url) {
        return deleteResponse(url, null);
    }

    public ApiResponse deleteResponse(String url, Map<String, String> headers) {
        HttpRequest request = newRequestBuilder(url, headers, false)
                .DELETE()
                .build();
        return execute(request);
    }

    /**
     * Mengirim permintaan GET dan melempar {@link ApiException} untuk setiap status HTTP non-2xx.
     */
    public String getOrThrow(String url) {
        return getOrThrow(url, null);
    }

    /**
     * Mengirim permintaan GET dengan header tambahan dan melempar {@link ApiException}
     * jika status HTTP bukan 2xx.
     */
    public String getOrThrow(String url, Map<String, String> headers) {
        return requireSuccess(getResponse(url, headers));
    }

    /**
     * Mengirim permintaan POST dan melempar {@link ApiException} jika status HTTP bukan 2xx.
     */
    public String postOrThrow(String url, String data, Map<String, String> headers) {
        return requireSuccess(postResponse(url, data, headers));
    }

    /**
     * Mengirim permintaan PUT dan melempar {@link ApiException} jika status HTTP bukan 2xx.
     */
    public String putOrThrow(String url, String data, Map<String, String> headers) {
        return requireSuccess(putResponse(url, data, headers));
    }

    /**
     * Mengirim permintaan DELETE dan melempar {@link ApiException} jika status HTTP bukan 2xx.
     */
    public String deleteOrThrow(String url, Map<String, String> headers) {
        return requireSuccess(deleteResponse(url, headers));
    }

    // --- Konfigurasi Header & Base URL ---

    public void setDefaultHeader(String name, String value) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Nama header HTTP tidak boleh kosong.");
        }
        if (value == null) {
            defaultHeaders.remove(name.trim());
        } else {
            defaultHeaders.put(name.trim(), value);
        }
    }

    public void removeDefaultHeader(String name) {
        if (name != null) {
            defaultHeaders.remove(name.trim());
        }
    }

    public Map<String, String> getDefaultHeaders() {
        return Collections.unmodifiableMap(defaultHeaders);
    }

    public int getLastStatusCode() {
        return lastStatusCode;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("Base URL server API tidak boleh kosong.");
        }
        String trimmed = baseUrl.trim();
        this.baseUrl = trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    private HttpRequest.Builder newRequestBuilder(String url, Map<String, String> headers, boolean hasJsonBody) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(buildUri(url))
                .timeout(requestTimeout)
                .header("Accept", "application/json");

        if (hasJsonBody) {
            builder.header("Content-Type", "application/json; charset=utf-8");
        }
        for (Map.Entry<String, String> entry : defaultHeaders.entrySet()) {
            builder.setHeader(entry.getKey(), entry.getValue());
        }
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                if (entry.getKey() != null && !entry.getKey().isBlank() && entry.getValue() != null) {
                    builder.setHeader(entry.getKey().trim(), entry.getValue());
                }
            }
        }
        return builder;
    }

    private URI buildUri(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("URL endpoint API tidak boleh kosong.");
        }
        String trimmed = url.trim();
        String target = (trimmed.startsWith("http://") || trimmed.startsWith("https://"))
                ? trimmed
                : baseUrl + (trimmed.startsWith("/") ? trimmed : "/" + trimmed);
        try {
            return URI.create(target);
        } catch (IllegalArgumentException e) {
            throw new ApiException("URL tujuan API tidak valid: " + target, 0, "", e);
        }
    }

    /**
     * Mode kompatibel untuk method dasar get/post/put/delete:
     * - 2xx: mengembalikan body.
     * - 4xx dengan respons JSON aplikasi (memiliki field "success", misalnya HTTP 401
     *   dari login.php): mengembalikan body agar AuthService tetap memproses login gagal
     *   tanpa melempar exception.
     * - 5xx atau 4xx tanpa JSON aplikasi: melempar ApiException berbahasa Indonesia.
     */
    private String sendCompat(HttpRequest request) {
        ApiResponse response = execute(request);
        if (response.isSuccess()) {
            return response.getBody();
        }
        int status = response.getStatusCode();
        if (status >= 400 && status < 500 && isStructuredApiJson(response.getBody())) {
            return response.getBody();
        }
        throw new ApiException(buildErrorMessage(status, response.getBody()), status, response.getBody());
    }

    private String requireSuccess(ApiResponse response) {
        if (response.isSuccess()) {
            return response.getBody();
        }
        throw new ApiException(
                buildErrorMessage(response.getStatusCode(), response.getBody()),
                response.getStatusCode(),
                response.getBody()
        );
    }

    private ApiResponse execute(HttpRequest request) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            this.lastStatusCode = response.statusCode();
            return new ApiResponse(response.statusCode(), response.body());
        } catch (HttpTimeoutException e) {
            this.lastStatusCode = 0;
            throw new ApiException(
                    "Permintaan ke server API melebihi batas waktu (" + requestTimeout.toSeconds() + " detik).",
                    0, "", e
            );
        } catch (ConnectException e) {
            this.lastStatusCode = 0;
            throw new ApiException(
                    "Tidak dapat terhubung ke server API (" + baseUrl + "). Pastikan server PHP sudah berjalan.",
                    0, "", e
            );
        } catch (IOException e) {
            this.lastStatusCode = 0;
            throw new ApiException(
                    "Gagal menghubungi server API: " + e.getMessage(),
                    0, "", e
            );
        } catch (InterruptedException e) {
            this.lastStatusCode = 0;
            Thread.currentThread().interrupt();
            throw new ApiException(
                    "Permintaan ke server API terhenti sebelum selesai.",
                    0, "", e
            );
        }
    }

    private static boolean isStructuredApiJson(String body) {
        if (body == null || body.isBlank()) {
            return false;
        }
        try {
            Map<String, Object> parsed = JsonUtil.parseObject(body);
            return parsed.containsKey("success");
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Menyusun pesan kesalahan berbahasa Indonesia yang jelas berdasarkan status HTTP
     * dan pesan detail dari body JSON server (jika tersedia).
     */
    public static String buildErrorMessage(int statusCode, String responseBody) {
        String prefix = switch (statusCode) {
            case 400 -> "Permintaan tidak valid (HTTP 400)";
            case 401 -> "Autentikasi diperlukan atau kredensial tidak valid (HTTP 401)";
            case 403 -> "Akses ditolak karena peran pengguna tidak memiliki izin (HTTP 403)";
            case 404 -> "Endpoint atau data tidak ditemukan (HTTP 404)";
            case 405 -> "Metode HTTP tidak diizinkan oleh server (HTTP 405)";
            default -> (statusCode >= 500 && statusCode < 600)
                    ? "Terjadi kesalahan internal pada server API (HTTP " + statusCode + ")"
                    : "Server API mengembalikan status error (HTTP " + statusCode + ")";
        };

        String serverMessage = extractServerMessage(responseBody);
        if (serverMessage != null && !serverMessage.isBlank()) {
            return prefix + ": " + serverMessage;
        }
        return prefix + ".";
    }

    private static String extractServerMessage(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return null;
        }
        try {
            Map<String, Object> parsed = JsonUtil.parseObject(responseBody);
            String msg = JsonUtil.getString(parsed, "message", "");
            return msg.isBlank() ? null : msg;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
