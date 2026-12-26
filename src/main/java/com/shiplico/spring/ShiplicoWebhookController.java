package com.shiplico.spring;

import com.shiplico.Webhook;
import com.shiplico.exception.SignatureVerificationException;
import com.shiplico.model.WebhookEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** Checks a message of Shiplico, then gives it to the listeners once. */
@RestController
class ShiplicoWebhookController {
    private final ApplicationEventPublisher events;
    private final WebhookStore store;
    private final String secret;

    ShiplicoWebhookController(ApplicationEventPublisher events, WebhookStore store, String secret) {
        this.events = events;
        this.store = store;
        this.secret = secret;
    }

    @PostMapping("${shiplico.webhook.path:/shiplico/webhook}")
    ResponseEntity<String> receive(@RequestBody byte[] body, @RequestHeader HttpHeaders headers) {
        WebhookEvent event;
        try {
            event = Webhook.constructEvent(body, headers::getFirst, secret);
        } catch (SignatureVerificationException exception) {
            return ResponseEntity.status(401).body(exception.getMessage());
        }

        if (!store.contains(event.id())) {
            events.publishEvent(event);
            // After the listeners: when one of them fails, the next attempt must reach it.
            store.add(event.id());
        }

        return ResponseEntity.noContent().build();
    }
}
