package com.shiplico.spring;

import com.shiplico.ShiplicoClient;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RestController;

/** Creates the client and the route of the webhooks from the settings. */
@AutoConfiguration
@EnableConfigurationProperties(ShiplicoProperties.class)
public class ShiplicoAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty("shiplico.api-key")
    ShiplicoClient shiplicoClient(ShiplicoProperties properties) {
        ShiplicoClient.Builder builder = ShiplicoClient.builder(properties.apiKey())
                .maxRetries(properties.maxRetries())
                .timeout(properties.timeout());
        if (properties.locale() != null) {
            builder.locale(properties.locale());
        }

        return builder.build();
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean(ShiplicoClient.class)
    DeliveryModes shiplicoDeliveryModes(ShiplicoClient client) {
        return new DeliveryModes(client);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(RestController.class)
    @ConditionalOnWebApplication
    @ConditionalOnProperty("shiplico.webhook.secret")
    static class WebhookConfiguration {

        @Bean
        @ConditionalOnMissingBean
        WebhookStore shiplicoWebhookStore() {
            return new MemoryWebhookStore();
        }

        @Bean
        ShiplicoWebhookController shiplicoWebhookController(
                ApplicationEventPublisher events, WebhookStore store, ShiplicoProperties properties) {
            return new ShiplicoWebhookController(
                    events, store, properties.webhook().secret());
        }
    }
}
