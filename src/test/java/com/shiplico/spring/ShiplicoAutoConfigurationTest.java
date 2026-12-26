package com.shiplico.spring;

import static org.assertj.core.api.Assertions.assertThat;

import com.shiplico.ShiplicoClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

class ShiplicoAutoConfigurationTest {
    private static final AutoConfigurations CONFIGURATION = AutoConfigurations.of(ShiplicoAutoConfiguration.class);

    @Test
    void theClientNeedsAKey() {
        ApplicationContextRunner runner = new ApplicationContextRunner().withConfiguration(CONFIGURATION);

        runner.run(context -> assertThat(context).doesNotHaveBean(ShiplicoClient.class));
        runner.withPropertyValues("shiplico.api-key=shiplico_test", "shiplico.locale=fr")
                .run(context -> assertThat(context).hasSingleBean(ShiplicoClient.class));
    }

    @Test
    void theApplicationCanGiveItsOwnClient() {
        ShiplicoClient client = ShiplicoClient.builder("other").build();

        new ApplicationContextRunner()
                .withConfiguration(CONFIGURATION)
                .withBean(ShiplicoClient.class, () -> client)
                .withPropertyValues("shiplico.api-key=shiplico_test")
                .run(context -> assertThat(context.getBean(ShiplicoClient.class)).isSameAs(client));
    }

    @Test
    void theRouteNeedsASecret() {
        WebApplicationContextRunner runner = new WebApplicationContextRunner().withConfiguration(CONFIGURATION);

        runner.run(context -> assertThat(context).doesNotHaveBean(ShiplicoWebhookController.class));
        runner.withPropertyValues("shiplico.webhook.secret=whsec_c2VjcmV0")
                .run(context -> assertThat(context).hasSingleBean(ShiplicoWebhookController.class));
    }
}
