# Shiplico for Spring Boot

[![CI](https://github.com/Shiplico/shiplico-spring-boot-starter/actions/workflows/ci.yml/badge.svg)](https://github.com/Shiplico/shiplico-spring-boot-starter/actions/workflows/ci.yml)
[![License](https://img.shields.io/github/license/Shiplico/shiplico-spring-boot-starter)](LICENSE)

This starter gives the client of the [Shiplico Java SDK](https://github.com/Shiplico/shiplico-sdk-java) to a Spring Boot application. It also receives the webhooks of Shiplico and turns them into Spring events.

The API cannot create a label: a person confirms each batch in Shiplico.

## Requirements

- Spring Boot 4.2 or later
- Java 17 or later
- A Shiplico plan that includes the API: Pro, Business or Scale

