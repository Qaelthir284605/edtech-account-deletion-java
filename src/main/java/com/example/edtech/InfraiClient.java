package com.example.edtech;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class InfraiClient {
    private final LayeredConfig config;
    private final HttpClient http;

    public InfraiClient(LayeredConfig config) {
        this.config = config;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public String listSessions(String userId) throws IOException, InterruptedException {
        return request("GET", "/v1/auth/session/list_for_user/" + userId, "", false);
    }

    public String revokeSession(String sessionId) throws IOException, InterruptedException {
        return request("POST", "/v1/auth/session/revoke/" + sessionId,
                "{\"session_id\":\"" + sessionId
                        + "\",\"idempotency_key\":\"account-delete-session-" + sessionId + "\"}", true);
    }

    public String revokeAccountKey(String keyId) throws IOException, InterruptedException {
        return request("DELETE", "/v1/account/keys/revoke/" + keyId, "", true);
    }

    private String request(String method, String path, String body, boolean write)
            throws IOException, InterruptedException {
        String idempotency = write ? "account-delete-" + path.replace('/', '-') : "";
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(config.baseUrl() + path))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + config.apiKey())
                    .header("Accept", "application/json")
                    .method(method, body.isEmpty() ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(body));
            if (write) builder.header("Idempotency-Key", idempotency);
            HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (envelope.contains("\"ok\":false")) {
                throw new IllegalStateException("Infrai request rejected: " + envelope);
            }
            if (response.statusCode() == 429 && attempt < 3) {
                Thread.sleep(100L * (1L << attempt));
                continue;
            }
            if (response.statusCode() >= 500) throw new IOException("Infrai transport response " + response.statusCode());
            return envelope;
        }
        throw new IOException("Infrai request retry limit reached");
    }
}
