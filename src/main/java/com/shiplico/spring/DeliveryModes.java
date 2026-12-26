package com.shiplico.spring;

import com.shiplico.ShiplicoClient;
import com.shiplico.exception.ShiplicoException;
import com.shiplico.model.DeliveryMode;
import com.shiplico.model.WebhookEvent;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

/** Keeps the delivery modes in the memory of the process, so the checkout does not wait for the API. */
public class DeliveryModes {
    private static final Duration MAX_AGE = Duration.ofMinutes(10);
    private static final Duration RETRY_DELAY = Duration.ofMinutes(1);

    private record Copy(List<DeliveryMode> modes, Instant expiresAt) {}

    private final ShiplicoClient shiplico;
    private final Clock clock;
    private volatile @Nullable Copy copy;

    public DeliveryModes(ShiplicoClient shiplico) {
        this(shiplico, Clock.systemUTC());
    }

    DeliveryModes(ShiplicoClient shiplico, Clock clock) {
        this.shiplico = shiplico;
        this.clock = clock;
    }

    /**
     * Gives the modes that the merchant offers at the checkout. When the API does not answer, the checkout keeps the old
     * modes.
     *
     * @throws ShiplicoException when there is no copy yet and the API does not answer
     */
    public List<DeliveryMode> list() {
        Copy current = copy;
        if (current != null && clock.instant().isBefore(current.expiresAt())) {
            return current.modes();
        }

        try {
            return refresh();
        } catch (ShiplicoException exception) {
            if (current == null) {
                throw exception;
            }
            copy = new Copy(current.modes(), clock.instant().plus(RETRY_DELAY));

            return current.modes();
        }
    }

    /** Reads the modes now. The starter calls it when the message "delivery_modes.updated" arrives. */
    public List<DeliveryMode> refresh() {
        List<DeliveryMode> modes = shiplico.deliveryModes().list();
        copy = new Copy(modes, clock.instant().plus(MAX_AGE));

        return modes;
    }

    /** Before the listeners of the application, so they find the new modes. */
    @EventListener
    @Order(Ordered.HIGHEST_PRECEDENCE)
    void onWebhook(WebhookEvent event) {
        if (event.type().equals(WebhookEvent.DELIVERY_MODES_UPDATED)) {
            refresh();
        }
    }
}
