package com.shiplico.spring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.NullNode;
import com.shiplico.ShiplicoClient;
import com.shiplico.exception.ShiplicoException;
import com.shiplico.model.WebhookEvent;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class DeliveryModesTest {
    private HttpServer server;
    private ShiplicoClient client;
    private String name = "Express delivery";
    private int status = 200;
    private int calls;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/delivery-modes", exchange -> {
            calls++;
            byte[] body =
                    """
                    {"totalItems": 1, "member": [{"id": "1", "name": "%s", "carrier": "ups", "carrierName": "UPS",
                     "service": "ups_standard", "currency": "EUR",
                     "prices": [{"country": "DE", "maxWeight": 1000, "amount": 990}]}]}
                    """
                            .formatted(name)
                            .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        client = ShiplicoClient.builder("shiplico_test")
                .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
                .build();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void aMessageRefreshesTheCopy() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ShiplicoAutoConfiguration.class))
                .withBean(ShiplicoClient.class, () -> client)
                .run(context -> {
                    DeliveryModes modes = context.getBean(DeliveryModes.class);
                    assertThat(modes.list().get(0).priceFor("DE", null, 800, 0)).isEqualTo(990);
                    modes.list();
                    assertThat(calls).isEqualTo(1);

                    name = "Tracked delivery";
                    context.publishEvent(new WebhookEvent(
                            "msg_1", WebhookEvent.DELIVERY_MODES_UPDATED, OffsetDateTime.now(), NullNode.instance));
                    assertThat(modes.list().get(0).name()).isEqualTo("Tracked delivery");
                    assertThat(calls).isEqualTo(2);
                });
    }

    @Test
    void theOldModesStayWhenTheApiFails() {
        MovingClock clock = new MovingClock();
        DeliveryModes modes = new DeliveryModes(client, clock);
        status = 403;
        assertThatThrownBy(modes::list).isInstanceOf(ShiplicoException.class);

        status = 200;
        modes.list();
        status = 403;
        clock.now = clock.now.plus(Duration.ofMinutes(10));

        assertThat(modes.list()).hasSize(1);
        assertThat(modes.list()).hasSize(1);
        assertThat(calls).isEqualTo(3);
    }

    private static final class MovingClock extends Clock {
        private Instant now = Instant.parse("2027-01-15T10:00:00Z");

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
