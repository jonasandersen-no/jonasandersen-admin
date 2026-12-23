package no.jonasandersen.admin.user.adapter.out.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import no.jonasandersen.admin.user.domain.ApiToken;

@Entity
@Table(name = "api_tokens")
class ApiTokensDbo {

  @Id
  @GeneratedValue
  private UUID id;

  @Column(name = "name", nullable = false, length = 255, updatable = false)
  private String name;

  @Column(name = "token_hash", nullable = false, unique = true, length = 64, updatable = false)
  private String tokenHash;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "owner_id", nullable = false, updatable = false)
  private UserDbo owner;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "last_used_at")
  private Instant lastUsedAt;

  @Column(name = "revoked_at")
  private Instant revokedAt;

  protected ApiTokensDbo() {}

  ApiTokensDbo(ApiToken token, UserDbo owner) {
    this.id = token.id();
    this.name = token.name();
    this.tokenHash = token.tokenHash();
    this.owner = Objects.requireNonNull(owner, "owner must not be null");
    Long ownerId = Objects.requireNonNull(owner.getId(), "owner must be persisted");
    if (!ownerId.equals(token.ownerId())) {
      throw new IllegalArgumentException("owner ID must match token owner ID");
    }
    this.createdAt = token.createdAt();
    this.expiresAt = token.expiresAt();
    this.lastUsedAt = token.lastUsedAt();
    this.revokedAt = token.revokedAt();
  }

  ApiToken toDomain() {
    if (owner == null || owner.getId() == null) {
      throw new IllegalStateException("token owner must be persisted");
    }
    return ApiToken.reconstitute(
        id, name, tokenHash, owner.getId(), createdAt, expiresAt, lastUsedAt, revokedAt);
  }
}