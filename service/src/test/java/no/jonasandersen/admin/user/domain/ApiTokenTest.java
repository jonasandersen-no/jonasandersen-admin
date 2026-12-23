package no.jonasandersen.admin.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ApiTokenTest {

  private static final String HASH = "a".repeat(64);
  private static final String NAME = "Personal laptop";
  private static final Instant CREATED_AT = Instant.parse("2025-01-01T00:00:00Z");
  private static final Instant EXPIRES_AT = Instant.parse("2026-01-01T00:00:00Z");

  @Test
  void createsTokenWithNullableGeneratedId() {
    ApiToken token = ApiToken.create(NAME, HASH, 42L, CREATED_AT, EXPIRES_AT);

    assertThat(token.id()).isNull();
    assertThat(token.name()).isEqualTo(NAME);
    assertThat(token.tokenHash()).isEqualTo(HASH);
    assertThat(token.ownerId()).isEqualTo(42L);
    assertThat(token.createdAt()).isEqualTo(CREATED_AT);
    assertThat(token.expiresAt()).isEqualTo(EXPIRES_AT);
    assertThat(token.lastUsedAt()).isNull();
    assertThat(token.revokedAt()).isNull();
  }

  @Test
  void createsTokenWithoutExpiration() {
    ApiToken token = ApiToken.create(NAME, HASH, 42L, CREATED_AT, null);

    assertThat(token.expiresAt()).isNull();
  }

  @Test
  void rejectsInvalidTokenData() {
    assertThatThrownBy(() -> ApiToken.create(NAME, "raw-token", 42L, CREATED_AT, EXPIRES_AT))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> ApiToken.create(NAME, HASH, null, CREATED_AT, EXPIRES_AT))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> ApiToken.create(NAME, HASH, 42L, EXPIRES_AT, CREATED_AT))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                ApiToken.reconstitute(
                    null,
                    NAME,
                    HASH,
                    42L,
                    CREATED_AT,
                    EXPIRES_AT,
                    CREATED_AT.minusNanos(1),
                    null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void validatesTokenNameAndAllowsMaximumLength() {
    assertThatThrownBy(() -> ApiToken.create(null, HASH, 42L, CREATED_AT, EXPIRES_AT))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> ApiToken.create("   ", HASH, 42L, CREATED_AT, EXPIRES_AT))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () -> ApiToken.create("x".repeat(256), HASH, 42L, CREATED_AT, EXPIRES_AT))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(ApiToken.create("x".repeat(255), HASH, 42L, CREATED_AT, EXPIRES_AT).name())
        .isEqualTo("x".repeat(255));
  }

  @Test
  void usageOnlyMovesForwardAndCannotPrecedeCreation() {
    ApiToken token = ApiToken.create(NAME, HASH, 42L, CREATED_AT, EXPIRES_AT);
    Instant laterUse = CREATED_AT.plusSeconds(30);

    token.markUsed(laterUse);
    token.markUsed(CREATED_AT.plusSeconds(10));

    assertThat(token.lastUsedAt()).isEqualTo(laterUse);
    assertThatThrownBy(() -> token.markUsed(CREATED_AT.minusNanos(1)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void revocationIsValidatedAndCannotBeOverwritten() {
    ApiToken token = ApiToken.create(NAME, HASH, 42L, CREATED_AT, EXPIRES_AT);
    Instant firstRevocation = CREATED_AT.plusSeconds(30);

    token.revoke(firstRevocation);
    token.revoke(firstRevocation.plusSeconds(10));

    assertThat(token.revokedAt()).isEqualTo(firstRevocation);
    assertThatThrownBy(() -> token.revoke(CREATED_AT.minusNanos(1)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void reconstitutesPersistedState() {
    UUID id = UUID.randomUUID();
    Instant lastUsedAt = CREATED_AT.plusSeconds(10);
    Instant revokedAt = CREATED_AT.plusSeconds(20);

    ApiToken token =
        ApiToken.reconstitute(id, NAME, HASH, 42L, CREATED_AT, EXPIRES_AT, lastUsedAt, revokedAt);

    assertThat(token.id()).isEqualTo(id);
    assertThat(token.name()).isEqualTo(NAME);
    assertThat(token.lastUsedAt()).isEqualTo(lastUsedAt);
    assertThat(token.revokedAt()).isEqualTo(revokedAt);
  }
}