package no.jonasandersen.admin.user.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import no.jonasandersen.admin.user.application.ApiTokenService.CreatedApiToken;
import no.jonasandersen.admin.user.application.port.ApiTokenRepository;
import no.jonasandersen.admin.user.application.port.UserRepository;
import no.jonasandersen.admin.user.domain.ApiToken;
import no.jonasandersen.admin.user.domain.UserNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ApiTokenServiceTest {

  private static final String USERNAME = "user@example.com";
  private static final String NAME = "Build agent";

  private final ApiTokenRepository tokenRepository = mock(ApiTokenRepository.class);
  private final UserRepository userRepository = mock(UserRepository.class);
  private final ApiTokenService service = new ApiTokenService(tokenRepository, userRepository);

  @BeforeEach
  void setUp() {
    when(userRepository.getIdByEmail(USERNAME)).thenReturn(42L);
  }

  @Test
  void createsRandomSecretAndPersistsOnlyItsHash() throws NoSuchAlgorithmException {
    Instant expiresAt = Instant.now().plusSeconds(3600);
    when(tokenRepository.save(any(ApiToken.class)))
        .thenAnswer(
            invocation -> {
              ApiToken token = invocation.getArgument(0);
              return ApiToken.reconstitute(
                  UUID.randomUUID(),
                  token.name(),
                  token.tokenHash(),
                  token.ownerId(),
                  token.createdAt(),
                  token.expiresAt(),
                  token.lastUsedAt(),
                  token.revokedAt());
            });

    CreatedApiToken created = service.createToken(USERNAME, NAME, expiresAt);

    ArgumentCaptor<ApiToken> tokenCaptor = ArgumentCaptor.forClass(ApiToken.class);
    verify(tokenRepository).save(tokenCaptor.capture());
    ApiToken persisted = tokenCaptor.getValue();
    String expectedHash =
        HexFormat.of()
            .formatHex(
                MessageDigest.getInstance("SHA-256")
                    .digest(created.secret().getBytes(StandardCharsets.UTF_8)));
    assertThat(created.token().id()).isNotNull();
    assertThat(created.secret()).matches("[A-Za-z0-9_-]{43}");
    assertThat(persisted.tokenHash()).isEqualTo(expectedHash);
    assertThat(persisted.tokenHash()).isNotEqualTo(created.secret());
    assertThat(persisted.ownerId()).isEqualTo(42L);
    assertThat(persisted.name()).isEqualTo(NAME);
    assertThat(persisted.expiresAt()).isEqualTo(expiresAt);
    assertThat(created.toString()).doesNotContain(created.secret());
  }

  @Test
  void rejectsNonFutureExpirationBeforePersisting() {
    assertThatThrownBy(() -> service.createToken(USERNAME, NAME, Instant.now().minusSeconds(1)))
        .isInstanceOf(IllegalArgumentException.class);

    verifyNoInteractions(tokenRepository);
  }

  @Test
  void createsTokenWithoutExpiration() {
    when(tokenRepository.save(any(ApiToken.class)))
        .thenAnswer(
            invocation -> {
              ApiToken token = invocation.getArgument(0);
              return ApiToken.reconstitute(
                  UUID.randomUUID(),
                  token.name(),
                  token.tokenHash(),
                  token.ownerId(),
                  token.createdAt(),
                  token.expiresAt(),
                  token.lastUsedAt(),
                  token.revokedAt());
            });

    CreatedApiToken created = service.createToken(USERNAME, NAME, null);

    assertThat(created.token().expiresAt()).isNull();
  }

  @Test
  void rejectsUnknownOwner() {
    when(userRepository.getIdByEmail(USERNAME)).thenReturn(null);

    assertThatThrownBy(
            () -> service.createToken(USERNAME, NAME, Instant.now().plusSeconds(3600)))
        .isInstanceOf(UserNotFoundException.class);
    verifyNoInteractions(tokenRepository);
  }

  @Test
  void deletesOnlyForTheResolvedOwner() {
    UUID tokenId = UUID.randomUUID();
    when(tokenRepository.deleteByIdAndOwnerId(tokenId, 42L)).thenReturn(true);

    assertThat(service.deleteToken(tokenId, USERNAME)).isTrue();

    verify(tokenRepository).deleteByIdAndOwnerId(tokenId, 42L);
  }
}