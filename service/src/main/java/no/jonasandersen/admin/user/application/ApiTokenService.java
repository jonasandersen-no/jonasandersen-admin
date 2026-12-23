package no.jonasandersen.admin.user.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;
import no.jonasandersen.admin.user.application.port.ApiTokenRepository;
import no.jonasandersen.admin.user.application.port.UserRepository;
import no.jonasandersen.admin.user.domain.ApiToken;
import no.jonasandersen.admin.user.domain.UserNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApiTokenService {

  private static final int SECRET_LENGTH_BYTES = 32;

  private final ApiTokenRepository tokenRepository;
  private final UserRepository userRepository;
  private final SecureRandom secureRandom = new SecureRandom();

  public ApiTokenService(ApiTokenRepository tokenRepository, UserRepository userRepository) {
    this.tokenRepository = tokenRepository;
    this.userRepository = userRepository;
  }

  @Transactional
  public CreatedApiToken createToken(String username, String name, Instant expiresAt) {
    Objects.requireNonNull(username, "username must not be null");
    Instant createdAt = Instant.now();
    if (expiresAt == null || !expiresAt.isAfter(createdAt)) {
      throw new IllegalArgumentException("expiresAt must be in the future");
    }

    Long ownerId = userRepository.getIdByEmail(username);
    if (ownerId == null) {
      throw new UserNotFoundException();
    }

    String secret = generateSecret();
    ApiToken token = ApiToken.create(name, hashSecret(secret), ownerId, createdAt, expiresAt);
    ApiToken persistedToken = tokenRepository.save(token);
    if (persistedToken.id() == null) {
      throw new IllegalStateException("persisted API token must have an ID");
    }
    return new CreatedApiToken(persistedToken, secret);
  }

  @Transactional
  public boolean deleteToken(UUID tokenId, String username) {
    Objects.requireNonNull(username, "username must not be null");
    Long ownerId = userRepository.getIdByEmail(username);
    return ownerId != null && tokenRepository.deleteByIdAndOwnerId(tokenId, ownerId);
  }

  private String generateSecret() {
    byte[] secretBytes = new byte[SECRET_LENGTH_BYTES];
    secureRandom.nextBytes(secretBytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(secretBytes);
  }

  private static String hashSecret(String secret) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 is not available", exception);
    }
  }

  public record CreatedApiToken(ApiToken token, String secret) {

    @SuppressWarnings("NullableProblems")
    @Override
    public String toString() {
      return "CreatedApiToken[token=" + token.id() + ", secret=<redacted>]";
    }
  }
}