package com.shiplico.spring;

import static org.assertj.core.api.Assertions.assertThat;

import com.shiplico.ShiplicoClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ShiplicoAutoConfigurationTest {
    private static final AutoConfigurations CONFIGURATION = AutoConfigurations.of(ShiplicoAutoConfiguration.class);

    @Test
    void theClientNeedsAKey() {
        ApplicationContextRunner runner = new ApplicationContextRunner().withConfiguration(CONFIGURATION);

        runner.run(context -> assertThat(context).doesNotHaveBean(ShiplicoClient.class));
        runner.withPropertyValues("shiplico.api-key=shiplico_test", "shiplico.locale=fr")
                .run(context -> assertThat(context).hasSingleBean(ShiplicoClient.class));
    }
}
