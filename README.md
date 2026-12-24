# Jonas Andersen Admin

[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=jonasandersen-no_jonasandersen-admin&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=jonasandersen-no_jonasandersen-admin) [![Bugs](https://sonarcloud.io/api/project_badges/measure?project=jonasandersen-no_jonasandersen-admin&metric=bugs)](https://sonarcloud.io/summary/new_code?id=jonasandersen-no_jonasandersen-admin) [![Lines of Code](https://sonarcloud.io/api/project_badges/measure?project=jonasandersen-no_jonasandersen-admin&metric=ncloc)](https://sonarcloud.io/summary/new_code?id=jonasandersen-no_jonasandersen-admin) [![Vulnerabilities](https://sonarcloud.io/api/project_badges/measure?project=jonasandersen-no_jonasandersen-admin&metric=vulnerabilities)](https://sonarcloud.io/summary/new_code?id=jonasandersen-no_jonasandersen-admin)

## Overview

This repository contains a single Maven module, `service`, with a Spring Boot backend and a Vue 3/Vite frontend in `service/src/main/vueapp`. The API contract is maintained in `service/src/main/api/api.yaml`; Maven generates the backend OpenAPI sources and TypeScript frontend client from it.

## Prerequisites

- JDK 27.
- Node.js `^22.18.0` or `>=24.12.0` (CI currently uses Node 26).
- Docker with Compose for the local `dev-offline` profile and integration tests.

Use the Maven wrapper from the repository root; the Maven build installs the frontend dependencies and builds the Vue app.

## Run locally

Start the application with the offline development profile:

```bash
./mvnw -pl service spring-boot:run -Dspring-boot.run.profiles=dev-offline
```

This profile enables local stubs and Spring Boot's Docker Compose integration. It starts the PostgreSQL service from `compose.yaml` on port `5432`; Docker must be running. The `dev` profile is configured for a remote database and config server, so it is not the standard local setup.

To build the service without building a container image:

```bash
./mvnw clean package -Ddocker.skip
```

## Tests

Run the default unit-test suite:

```bash
./mvnw clean test -T 1C
```

Integration tests are tagged separately and require Docker for Testcontainers:

```bash
./mvnw test-compile surefire:test@integration-tests -T 1C
```

Tests tagged `manual` are excluded from these commands; inspect them before running because they may require external services or perform additional actions.

## Frontend-only development

From `service/src/main/vueapp`, install dependencies and run the frontend checks/build:

```bash
npm ci
npm test
npm run build
```

Run the Vite development server with `npm run dev` from the same directory.

## API tokens

Use an API token as a bearer credential by sending it in the `Authorization` header:

```http
Authorization: Bearer <api-token>
```

The API looks up the token's owner on each request and uses that user's current authorities. Revoked, expired, unknown, and disabled-owner tokens are rejected. Tokens without an expiration remain valid until revoked or deleted; `/api/admin/**` still requires the `ADMIN` authority.

## Release

The Maven release plugin creates the release commit and tag locally (`pushChanges` is disabled). Review and push those changes before cleaning up the release metadata:

```bash
./mvnw -B release:prepare release:clean
```

## Deployment and observability

`compose.yaml` currently enables only the PostgreSQL development service. Grafana, Prometheus, Loki, and Alertmanager service definitions are commented out; their configuration files are present in the repository but are not started by Compose.