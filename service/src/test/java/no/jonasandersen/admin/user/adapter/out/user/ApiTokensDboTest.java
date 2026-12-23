package no.jonasandersen.admin.user.adapter.out.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import no.jonasandersen.admin.user.domain.ApiToken;
import no.jonasandersen.admin.user.domain.Username;
import org.junit.jupiter.api.Test;

class ApiTokensDboTest {

  private static final String HASH = "b".repeat(64);
  private static final String NAME = "Build agent";
  private static final Instant CREATED_AT = Instant.parse("2025-01-01T00:00:00Z");
  private static final Instant EXPIRES_AT = Instant.parse("2026-01-01T00:00:00Z");

  @Test
  void mapsTokenStateToAndFromDatabaseObject() {
    UserDbo owner = persistedOwner(42L);
    UUID id = UUID.randomUUID();
    Instant lastUsedAt = CREATED_AT.plusSeconds(10);
    Instant revokedAt = CREATED_AT.plusSeconds(20);
    ApiToken token =
        ApiToken.reconstitute(
            id, NAME, HASH, owner.getId(), CREATED_AT, EXPIRES_AT, lastUsedAt, revokedAt);

    ApiToken mapped = new ApiTokensDbo(token, owner).toDomain();

    assertThat(mapped.id()).isEqualTo(id);
    assertThat(mapped.name()).isEqualTo(NAME);
    assertThat(mapped.tokenHash()).isEqualTo(HASH);
    assertThat(mapped.ownerId()).isEqualTo(owner.getId());
    assertThat(mapped.createdAt()).isEqualTo(CREATED_AT);
    assertThat(mapped.expiresAt()).isEqualTo(EXPIRES_AT);
    assertThat(mapped.lastUsedAt()).isEqualTo(lastUsedAt);
    assertThat(mapped.revokedAt()).isEqualTo(revokedAt);
  }

  @Test
  void mapsTokenWithoutExpirationToAndFromDatabaseObject() {
    UserDbo owner = persistedOwner(42L);
    ApiToken token = ApiToken.create(NAME, HASH, owner.getId(), CREATED_AT, null);

    ApiToken mapped = new ApiTokensDbo(token, owner).toDomain();

    assertThat(mapped.expiresAt()).isNull();
  }

  @Test
  void rejectsOwnerIdMismatch() {
    ApiToken token = ApiToken.create(NAME, HASH, 42L, CREATED_AT, EXPIRES_AT);

    assertThatThrownBy(() -> new ApiTokensDbo(token, persistedOwner(99L)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsUnpersistedOwnerWhenMapping() {
    ApiToken token = ApiToken.create(NAME, HASH, 42L, CREATED_AT, EXPIRES_AT);
    UserDbo owner = new UserDbo(Username.create("owner@example.com"));

    assertThatThrownBy(() -> new ApiTokensDbo(token, owner))
        .isInstanceOf(NullPointerException.class);
  }

  private static UserDbo persistedOwner(Long id) {
    UserDbo owner = new UserDbo(Username.create("owner@example.com"));
    owner.setId(id);
    return owner;
  }
}