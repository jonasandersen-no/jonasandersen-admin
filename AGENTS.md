# Agent Instructions

Read this file at the start of each task. Follow these repository-specific notes together with the user's request.

## Repository map

- The root `pom.xml` defines a Maven reactor with one module: `service` (Spring Boot application).
- Backend Java code and tests are under `service/src/main/java` and `service/src/test/java`.
- The API specification is in `service/src/main/api`; database migrations and application configuration are in `service/src/main/resources`.
- The Vue/Vite frontend is in `service/src/main/vueapp`.
- Deployment and observability configuration is in `compose.yaml`, `alertmanager/`, `grafana/`, and `prometheus/`.
- `manual/` contains project-specific manual material.

## Build and test

- Use the Maven wrapper (`./mvnw`) from the repository root. The project and CI use JDK 27.
- Maven's service build invokes npm to install frontend dependencies, generate the TypeScript API client, and build the frontend. Install a supported Node.js version first; CI currently uses Node 26.
- Run the default unit-test suite with `./mvnw clean test -T 1C`.
- Integration tests are tagged separately and use Testcontainers PostgreSQL 17. Run them with `./mvnw test-compile surefire:test@integration-tests -T 1C`; Docker must be available.
- Manual-tagged tests are excluded from both the default and integration test runs. Inspect a test before running it to understand any external services or actions it may require.
- For frontend-only changes, run `npm ci`, `npm test`, and `npm run build` from `service/src/main/vueapp` as appropriate. The package requires Node `^22.18.0 || >=24.12.0`.

## Change guidance

- Update `service/src/main/api/api.yaml` for API contract changes. Maven generates Java OpenAPI sources under `service/target/generated-sources/openapi` and the TypeScript client at `service/src/main/vueapp/src/generated/api.ts`; do not hand-edit generated output.
- Add database schema changes as new forward migrations in `service/src/main/resources/db/migration`; avoid rewriting existing migration history.
- Keep changes focused and follow the conventions in the affected module. Run the narrowest relevant tests, then broader checks when the change warrants them.
- Build outputs such as `target/`, Vue `dist/`, and `node_modules/` are generated or local artifacts; do not commit them.
