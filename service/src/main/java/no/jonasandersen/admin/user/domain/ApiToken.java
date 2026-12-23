package no.jonasandersen.admin.user.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Domain model for an API token; only its SHA-256 digest is retained. */
public final class ApiToken {

  private final UUID id;
  private final String name;
  private final String tokenHash;
  private final Long ownerId;
  private final Instant createdAt;
  private final Instant expiresAt;
  private Instant lastUsedAt;
  private Instant revokedAt;

  private ApiToken(
      UUID id,
      String name,
      String tokenHash,
      Long ownerId,
      Instant createdAt,
      Instant expiresAt,
      Instant lastUsedAt,
      Instant revokedAt) {
    this.id = id;
    this.name = validateName(name);
    this.tokenHash = validateHash(tokenHash);
    this.ownerId = Objects.requireNonNull(ownerId, "ownerId must not be null");
    this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt must not be null");
    if (!expiresAt.isAfter(createdAt)) {
      throw new IllegalArgumentException("expiresAt must be after createdAt");
    }
    validateOptionalTimestamp(lastUsedAt, "lastUsedAt");
    validateOptionalTimestamp(revokedAt, "revokedAt");
    this.lastUsedAt = lastUsedAt;
    this.revokedAt = revokedAt;
  }

  public static ApiToken create(
      String name, String sha256HexHash, Long ownerId, Instant createdAt, Instant expiresAt) {
    return new ApiToken(null, name, sha256HexHash, ownerId, createdAt, expiresAt, null, null);
  }

  public static ApiToken reconstitute(
      UUID id,
      String name,
      String sha256HexHash,
      Long ownerId,
      Instant createdAt,
      Instant expiresAt,
      Instant lastUsedAt,
      Instant revokedAt) {
    return new ApiToken(
        id, name, sha256HexHash, ownerId, createdAt, expiresAt, lastUsedAt, revokedAt);
  }

  private static String validateName(String name) {
    Objects.requireNonNull(name, "name must not be null");
    if (name.isBlank()) {
      throw new IllegalArgumentException("name must not be blank");
    }
    if (name.codePointCount(0, name.length()) > 255) {
      throw new IllegalArgumentException("name must not exceed 255 characters");
    }
    return name;
  }

  private static String validateHash(String sha256HexHash) {
    Objects.requireNonNull(sha256HexHash, "sha256HexHash must not be null");
    if (!sha256HexHash.matches("[0-9a-f]{64}")) {
      throw new IllegalArgumentException(
          "sha256HexHash must be 64 lowercase hexadecimal characters");
    }
    return sha256HexHash;
  }

  private void validateOptionalTimestamp(Instant timestamp, String name) {
    if (timestamp != null && timestamp.isBefore(createdAt)) {
      throw new IllegalArgumentException(name + " must not be before createdAt");
    }
  }

  public UUID id() {
    return id;
  }

  public String name() {
    return name;
  }

  public String tokenHash() {
    return tokenHash;
  }

  public Long ownerId() {
    return ownerId;
  }

  public Instant createdAt() {
    return createdAt;
  }

  public Instant expiresAt() {
    return expiresAt;
  }

  public Instant lastUsedAt() {
    return lastUsedAt;
  }

  public Instant revokedAt() {
    return revokedAt;
  }

  public void markUsed(Instant usedAt) {
    Objects.requireNonNull(usedAt, "usedAt must not be null");
    validateOptionalTimestamp(usedAt, "usedAt");
    if (lastUsedAt == null || usedAt.isAfter(lastUsedAt)) {
      lastUsedAt = usedAt;
    }
  }

  public void revoke(Instant revokedAt) {
    Objects.requireNonNull(revokedAt, "revokedAt must not be null");
    validateOptionalTimestamp(revokedAt, "revokedAt");
    if (this.revokedAt == null) {
      this.revokedAt = revokedAt;
    }
  }
}