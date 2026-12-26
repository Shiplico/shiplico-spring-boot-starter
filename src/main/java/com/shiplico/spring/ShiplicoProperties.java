package com.shiplico.spring;

import java.time.Duration;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * The settings of Shiplico.
 *
 * @param apiKey the key of the shop. Keep it on your server
 * @param locale the language of the problems of an order: "en" or "fr"
 * @param maxRetries the number of new attempts after a failure
 * @param timeout the time to wait for an answer
 * @param webhook the settings of the webhooks
 */
@ConfigurationProperties("shiplico")
public record ShiplicoProperties(
        @Nullable String apiKey,
        @Nullable String locale,
        @DefaultValue("2") int maxRetries,
        @DefaultValue("30s") Duration timeout,
        @DefaultValue Webhook webhook) {

    /**
     * The settings of the webhooks.
     *
     * @param secret the secret that Shiplico gives with the address. Without it, there is no route
     * @param path the path that receives the messages
     */
    public record Webhook(@Nullable String secret, @DefaultValue("/shiplico/webhook") String path) {}
}
