# Shiplico for Spring Boot

[![CI](https://github.com/Shiplico/shiplico-spring-boot-starter/actions/workflows/ci.yml/badge.svg)](https://github.com/Shiplico/shiplico-spring-boot-starter/actions/workflows/ci.yml)
[![License](https://img.shields.io/github/license/Shiplico/shiplico-spring-boot-starter)](LICENSE)

This starter gives the client of the [Shiplico Java SDK](https://github.com/Shiplico/shiplico-sdk-java) to a Spring Boot application. It covers the two parts of a delivery:

- **At the checkout**: your buyers see the carriers of the shop, with the delay and the price for their address.
- **After the payment**: Shiplico gets the order, checks the address and makes the label.

The starter also receives the webhooks of Shiplico and turns them into Spring events.

The API cannot create a label: a person confirms each batch in Shiplico.

## Requirements

- Spring Boot 4.2 or later
- Java 17 or later
- A Shiplico plan that includes the API: Pro, Business or Scale

## Installation

With Maven:

```xml
<dependency>
    <groupId>com.shiplico</groupId>
    <artifactId>shiplico-spring-boot-starter</artifactId>
    <version>0.1.0</version>
</dependency>
```

With Gradle:

```kotlin
implementation("com.shiplico:shiplico-spring-boot-starter:0.1.0")
```

Create a key under **API keys** in Shiplico. Keep it on your server: it opens the whole shop. Then add it to `application.properties`:

```properties
shiplico.api-key=${SHIPLICO_KEY}
```

## Calls to the API

```java
@Service
class OrderSender {
    private final ShiplicoClient shiplico;

    OrderSender(ShiplicoClient shiplico) {
        this.shiplico = shiplico;
    }
}
```

The [SDK](https://github.com/Shiplico/shiplico-sdk-java) describes each call. To change the client, declare your own bean `ShiplicoClient`.

### Checkout

The merchant chooses the delivery modes, their countries and their prices under **Delivery modes** in Shiplico. Your checkout shows the ones that go to the buyer. The weight is in grams, and the amounts are in cents.

Ask for the bean `DeliveryModes` in a constructor:

```java
record Offer(String name, String carrier, @Nullable String delay, int price) {}

@GetMapping("/checkout/delivery")
List<Offer> delivery(Cart cart) {
    List<Offer> offers = new ArrayList<>();
    for (DeliveryMode mode : deliveryModes.list()) {
        Integer price = mode.priceFor(cart.country(), cart.postalCode(), cart.weight(), cart.amount());
        if (price != null) {
            offers.add(new Offer(mode.name(), mode.carrierName(), mode.description(), price));
        }
    }

    return offers;
}
```

`priceFor()` gives `null` when the mode does not go to the country, or when the cart is too heavy. The price is 0 when the goods reach the amount of the free delivery. Show only the modes in the currency of the cart. The price does not include the customs duties of the destination country.

The memory of the process keeps a copy for ten minutes, so the checkout does not wait for the API. When the API does not answer, the checkout keeps the old modes. The starter reads the modes again when the [webhook](#webhooks) `delivery_modes.updated` arrives.

When the buyer pays, send the `name` of the mode in the field `deliveryMode` of the order: Shiplico then knows the carrier and the service of the label.

### Pickup points

When the buyer chose a service with a pickup point, your page can show the points near their address. The weight is in grams.

```java
@GetMapping("/pickup-points")
List<PickupPoint> pickupPoints(@RequestParam String postalCode) {
    return shiplico.pickupPoints().list(Map.of(
            "deliveryMode", "Pickup point",
            "country", "FR",
            "postalCode", postalCode,
            "weight", 1600));
}
```

Save the choice of the buyer, then send its `id` and its `network` in the fields `pickupPoint` and `pickupNetwork` of the order. The delivery mode is the one of your shop. A delivery rule in Shiplico must link it to a service with a pickup point.

## Webhooks

1. In Shiplico, open **Webhooks** and add the address `https://<your application>/shiplico/webhook`. Copy the secret into the settings. The route exists only with a secret:

    ```properties
    shiplico.webhook.secret=${SHIPLICO_WEBHOOK_SECRET}
    ```

2. If your application uses Spring Security, allow the route without a session and without a CSRF token. The signature protects it.

3. Listen to the event:

    ```java
    @EventListener(condition = "#event.type == 'label.created'")
    void onLabelCreated(WebhookEvent event) {
        // event.data().path("trackingNumber").asText()
    }
    ```

The condition needs the compiler option `-parameters`, which the Maven parent and the Gradle plugin of Spring Boot set.

The types are `label.created`, `label.refused`, `label.cancelled`, `return.created`, `batch.completed`, `delivery_modes.updated` and `ping`.

Shiplico waits 5 seconds for the answer, so put long work in a queue. When a listener fails, the answer is an error and Shiplico sends the message again, for almost six hours. After a success, a repeat of the message is ignored for one day. A listener with `@Async` hides its errors, so Shiplico does not send the message again.

The memory of the process keeps the messages by default. If your application has several servers, declare a bean `WebhookStore` that they share.

When `simulated` is `true` in the data, the label is a specimen: do not send its number to the buyer.

## Settings

| Setting | Content |
| --- | --- |
| `shiplico.api-key` | The API key of the shop |
| `shiplico.locale` | The language of the problems of an order: `en` or `fr` |
| `shiplico.max-retries` | The number of new attempts after a failure. The default is 2 |
| `shiplico.timeout` | The time to wait for an answer. The default is `30s` |
| `shiplico.webhook.secret` | The secret of the webhook address |
| `shiplico.webhook.path` | The path of the route. The default is `/shiplico/webhook` |

## Development

```bash
mvn verify
```

### Release

The commits follow [Conventional Commits](https://www.conventionalcommits.org/). To publish a version, merge `main` into `stable`:

```bash
git switch stable
git merge main
git push
```

GitHub runs the tests, chooses the number from the commits, writes the changelog and creates the release. It also publishes the starter on Maven Central.

## License

The starter is available under the [MIT License](LICENSE).
