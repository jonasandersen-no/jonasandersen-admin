package no.jonasandersen.admin.user.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import no.jonasandersen.admin.generated.model.CreateApiTokenRequest;
import no.jonasandersen.admin.user.application.ApiTokenService;
import no.jonasandersen.admin.user.domain.ApiToken;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class ApiTokensControllerTest {

  private static final String USERNAME = "user@example.com";
  private static final String NAME = "Work laptop";
  private static final String SECRET = "opaque-secret-that-is-only-returned-once";

  private final ApiTokenService tokenService = mock(ApiTokenService.class);
  private final ApiTokensController controller = new ApiTokensController(tokenService);

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void createsTokenForAuthenticatedUserAndDisablesCaching() {
    authenticateUser();
    UUID id = UUID.randomUUID();
    Instant createdAt = Instant.parse("2025-01-01T00:00:00Z");
    Instant expiresAt = Instant.parse("2026-01-01T00:00:00Z");
    ApiToken token = ApiToken.reconstitute(id, NAME, "a".repeat(64), 42L, createdAt, expiresAt, null, null);
    when(tokenService.createToken(USERNAME, NAME, expiresAt))
        .thenReturn(new ApiTokenService.CreatedApiToken(token, SECRET));

    var response =
        controller.createApiToken(
            new CreateApiTokenRequest(NAME, expiresAt.atOffset(ZoneOffset.UTC)));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getHeaders().getCacheControl()).contains("no-store");
    var body = Objects.requireNonNull(response.getBody());
    assertThat(body.getId()).isEqualTo(id);
    assertThat(body.getName()).isEqualTo(NAME);
    assertThat(body.getToken()).isEqualTo(SECRET);
    assertThat(body.getCreatedAt()).isEqualTo(createdAt.atOffset(ZoneOffset.UTC));
  }

  @Test
  void deletesTokenAndReturnsNotFoundWhenItIsNotOwned() {
    authenticateUser();
    UUID tokenId = UUID.randomUUID();
    when(tokenService.deleteToken(tokenId, USERNAME)).thenReturn(false);

    var response = controller.deleteApiToken(tokenId);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    verify(tokenService).deleteToken(tokenId, USERNAME);
  }

  @Test
  void requiresAuthentication() {
    var response = controller.deleteApiToken(UUID.randomUUID());

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    verifyNoInteractions(tokenService);
  }

  private static void authenticateUser() {
    SecurityContextHolder.getContext()
        .setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(USERNAME, "", List.of()));
  }
}