package com.gras.grasbackend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Service
public class GmailRegistrationMailer implements RegistrationMailer {
    private static final URI TOKEN_URL = URI.create("https://oauth2.googleapis.com/token");
    private static final URI SEND_URL = URI.create("https://gmail.googleapis.com/gmail/v1/users/me/messages/send");
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper json;
    private final String from;
    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;
    private volatile AccessToken accessToken;

    public GmailRegistrationMailer(ObjectMapper json,
            @Value("${GRAS_MAIL_FROM:}") String from,
            @Value("${GRAS_GMAIL_CLIENT_ID:}") String clientId,
            @Value("${GRAS_GMAIL_CLIENT_SECRET:}") String clientSecret,
            @Value("${GRAS_GMAIL_REFRESH_TOKEN:}") String refreshToken) {
        this.json = json;
        this.from = from;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.refreshToken = refreshToken;
    }

    @Override
    public void sendCode(String email, String code) {
        if (!ready() || email == null || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new MailUnavailableException();
        }
        String mime = "From: GRAS <" + from + ">\r\n"
                + "To: " + email + "\r\n"
                + "Subject: Votre code GRAS\r\n"
                + "MIME-Version: 1.0\r\n"
                + "Content-Type: text/plain; charset=UTF-8\r\n"
                + "Content-Transfer-Encoding: 8bit\r\n\r\n"
                + "Votre code de verification GRAS est " + code + ".\r\n"
                + "Il expire dans 10 minutes. Si vous n'avez pas demande l'ouverture d'une salle, ignorez ce message.\r\n";
        String raw = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mime.getBytes(StandardCharsets.UTF_8));
        try {
            HttpRequest request = HttpRequest.newBuilder(SEND_URL)
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", "Bearer " + currentAccessToken())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(Map.of("raw", raw))))
                    .build();
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new MailUnavailableException();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new MailUnavailableException();
        } catch (IOException | RuntimeException exception) {
            throw new MailUnavailableException();
        }
    }

    private boolean ready() {
        return from.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
                && !clientId.isBlank() && !clientSecret.isBlank() && !refreshToken.isBlank();
    }

    private synchronized String currentAccessToken() throws IOException, InterruptedException {
        if (accessToken != null && Instant.now().isBefore(accessToken.expiresAt())) {
            return accessToken.value();
        }
        String body = "client_id=" + encode(clientId)
                + "&client_secret=" + encode(clientSecret)
                + "&refresh_token=" + encode(refreshToken)
                + "&grant_type=refresh_token";
        HttpRequest request = HttpRequest.newBuilder(TOKEN_URL)
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new MailUnavailableException();
        var parsed = json.readTree(response.body());
        String value = parsed.path("access_token").asText("");
        long lifetime = parsed.path("expires_in").asLong(0);
        if (value.isBlank() || lifetime <= 60) throw new MailUnavailableException();
        accessToken = new AccessToken(value, Instant.now().plusSeconds(lifetime - 60));
        return value;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private record AccessToken(String value, Instant expiresAt) { }
    public static class MailUnavailableException extends RuntimeException { }
}
