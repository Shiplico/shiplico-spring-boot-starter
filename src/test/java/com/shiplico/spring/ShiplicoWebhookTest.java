package com.shiplico.spring;

import static org.assertj.core.api.Assertions.assertThat;

import com.shiplico.model.WebhookEvent;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "shiplico.webhook.secret=" + ShiplicoWebhookTest.SECRET,
            "shiplico.webhook.path=/hooks/shiplico"
        })
class ShiplicoWebhookTest {
    static final String SECRET = "whsec_MfKQ9r8GKYqrTwjUPD8ILPZIo2LaLaSw";

    @Autowired
    Listener listener;

    @Value("${local.server.port}")
    int port;

    @BeforeEach
    void reset() {
        listener.calls.clear();
        listener.fails = false;
    }

    @Test
    void aMessageReachesTheListenersOnce() throws Exception {
        assertThat(receive("msg_1", SECRET)).isEqualTo(204);
        assertThat(receive("msg_1", SECRET)).isEqualTo(204);
        assertThat(listener.calls).containsExactly("6A123");

        receive("msg_2", SECRET);
        assertThat(listener.calls).hasSize(2);
    }

    @Test
    void aMessageComesBackAfterAFailure() throws Exception {
        listener.fails = true;
        assertThat(receive("msg_3", SECRET)).isEqualTo(500);

        listener.fails = false;
        assertThat(receive("msg_3", SECRET)).isEqualTo(204);
        assertThat(listener.calls).containsExactly("6A123");
    }

    @Test
    void aBadSignatureIsRefused() throws Exception {
        assertThat(receive("msg_4", "whsec_c2VjcmV0")).isEqualTo(401);
        assertThat(listener.calls).isEmpty();
    }

    private int receive(String id, String secret) throws Exception {
        String body =
                "{\"type\":\"label.created\",\"timestamp\":\"2026-12-25T09:30:00+00:00\",\"data\":{\"trackingNumber\":\"6A123\"}}";
        long time = Instant.now().getEpochSecond();
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(Base64.getDecoder().decode(secret.substring(6)), "HmacSHA256"));
        String signature =
                Base64.getEncoder().encodeToString(mac.doFinal((id + "." + time + "." + body).getBytes("UTF-8")));

        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/hooks/shiplico"))
                .header("Content-Type", "application/json")
                .header("Webhook-Id", id)
                .header("Webhook-Timestamp", String.valueOf(time))
                .header("Webhook-Signature", "v1," + signature)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        return HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.discarding())
                .statusCode();
    }

    @SpringBootApplication
    @Import(Listener.class)
    static class Application {}

    static class Listener {
        final List<String> calls = new ArrayList<>();
        boolean fails;

        @EventListener(condition = "#event.type == 'label.created'")
        void onLabelCreated(WebhookEvent event) {
            if (fails) {
                throw new IllegalStateException("The listener fails.");
            }
            calls.add(event.data().path("trackingNumber").asText());
        }
    }
}
