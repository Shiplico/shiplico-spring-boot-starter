# Shiplico for Spring Boot

[![CI](https://github.com/Shiplico/shiplico-spring-boot-starter/actions/workflows/ci.yml/badge.svg)](https://github.com/Shiplico/shiplico-spring-boot-starter/actions/workflows/ci.yml)
[![License](https://img.shields.io/github/license/Shiplico/shiplico-spring-boot-starter)](LICENSE)

This starter gives the client of the [Shiplico Java SDK](https://github.com/Shiplico/shiplico-sdk-java) to a Spring Boot application. It also receives the webhooks of Shiplico and turns them into Spring events.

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

