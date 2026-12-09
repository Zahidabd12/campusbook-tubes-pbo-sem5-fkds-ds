package com.campusbook.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * HTTP/JSON API client for communicating with the CampusBook PHP REST API.
 * Matches the Final Class Diagram signature for ApiClient.
 */
public class ApiClient {
    private String baseUrl;
    private final HttpClient httpClient;

    public ApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public String get(String url) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(buildUri(url))
                .header("Accept", "application/json")
                .GET()
                .build();
        return send(request);
    }

    public String post(String url, String data) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(buildUri(url))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(data != null ? data : "{}"))
                .build();
        return send(request);
    }

    public String put(String url, String data) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(buildUri(url))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(data != null ? data : "{}"))
                .build();
        return send(request);
    }

    public String delete(String url) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(buildUri(url))
                .header("Accept", "application/json")
                .DELETE()
                .build();
        return send(request);
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    private URI buildUri(String url) {
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return URI.create(url);
        }
        String normalizedPath = url.startsWith("/") ? url : "/" + url;
        return URI.create(baseUrl + normalizedPath);
    }

    private String send(HttpRequest request) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.body();
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new RuntimeException("Gagal menghubungi server API: " + e.getMessage(), e);
        }
    }
}
