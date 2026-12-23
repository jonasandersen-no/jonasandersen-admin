package no.jonasandersen.admin.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import no.jonasandersen.admin.config.IoBasedTest;
import no.jonasandersen.admin.user.ApiTokenHash;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

class ApiTokenIntrospectorIntegrationTest extends IoBasedTest {

  @Autowired
  private JdbcOperations jdbcOperations;
  @Autowired
  private ApiTokenIntrospector introspector;

  @Test
  void looksUpOwnerAndCurrentAuthoritiesUsingOnlyTheTokenHash() {
    String username = createUser(true);
    String token = "opaque-token-" + UUID.randomUUID();
    insertToken(username, token, null, null);
    jdbcOperations.update(
        "INSERT INTO authorities (username, authority) VALUES (?, ?)", username, "ROLE_USER");

    OAuth2AuthenticatedPrincipal principal = introspector.introspect(token);

    assertThat(principal.getName()).isEqualTo(username);
    assertThat(principal.getAuthorities())
        .extracting(authority -> authority.getAuthority())
        .containsExactly("ROLE_USER");

    jdbcOperations.update(
        "INSERT INTO authorities (username, authority) VALUES (?, ?)", username, "ROLE_ADMIN");
    assertThat(introspector.introspect(token).getAuthorities())
        .extracting(authority -> authority.getAuthority())
        .contains("ROLE_ADMIN");
  }

  @Test
  void rejectsExpiredRevokedDisabledAndUnknownTokens() {
    String enabledUser = createUser(true);
    String expiredToken = "expired-" + UUID.randomUUID();
    insertToken(enabledUser, expiredToken, Instant.now().minusSeconds(1), null);

    String boundaryToken = "boundary-" + UUID.randomUUID();
    insertTokenAtDatabaseTime(enabledUser, boundaryToken);

    String revokedToken = "revoked-" + UUID.randomUUID();
    insertToken(enabledUser, revokedToken, null, Instant.now());

    String disabledUser = createUser(false);
    String disabledToken = "disabled-" + UUID.randomUUID();
    insertToken(disabledUser, disabledToken, null, null);

    assertThatThrownBy(() -> introspector.introspect(expiredToken))
        .isInstanceOf(OAuth2AuthenticationException.class);
    assertThatThrownBy(() -> introspector.introspect(boundaryToken))
        .isInstanceOf(OAuth2AuthenticationException.class);
    assertThatThrownBy(() -> introspector.introspect(revokedToken))
        .isInstanceOf(OAuth2AuthenticationException.class);
    assertThatThrownBy(() -> introspector.introspect(disabledToken))
        .isInstanceOf(OAuth2AuthenticationException.class);
    assertThatThrownBy(() -> introspector.introspect("unknown-" + UUID.randomUUID()))
        .isInstanceOf(OAuth2AuthenticationException.class);
  }

  private String createUser(boolean enabled) {
    String username = "token-test-" + UUID.randomUUID().toString().replace("-", "");
    jdbcOperations.update(
        "INSERT INTO users (id, username, roles, enabled) VALUES (nextval('users_seq'), ?, ?, ?)",
        username,
        "USER",
        enabled);
    return username;
  }

  private void insertToken(
      String username, String token, Instant expiresAt, Instant revokedAt) {
    Long ownerId =
        jdbcOperations.queryForObject(
            "SELECT id FROM users WHERE username = ?", Long.class, username);
    jdbcOperations.update(
        """
            INSERT INTO api_tokens (id, name, token_hash, owner_id, created_at, expires_at, revoked_at)
            VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, ?, ?)
            """,
        UUID.randomUUID(),
        "Integration test token",
        ApiTokenHash.hashSecret(token),
        ownerId,
        expiresAt == null ? null : Timestamp.from(expiresAt),
        revokedAt == null ? null : Timestamp.from(revokedAt));
  }

  private void insertTokenAtDatabaseTime(String username, String token) {
    Long ownerId =
        jdbcOperations.queryForObject(
            "SELECT id FROM users WHERE username = ?", Long.class, username);
    jdbcOperations.update(
        """
            INSERT INTO api_tokens (id, name, token_hash, owner_id, created_at, expires_at, revoked_at)
            VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, NULL)
            """,
        UUID.randomUUID(),
        "Boundary token",
        ApiTokenHash.hashSecret(token),
        ownerId);
  }
}
