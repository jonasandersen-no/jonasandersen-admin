package no.jonasandersen.admin.user.adapter.out.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import no.jonasandersen.admin.user.domain.ApiToken;
import no.jonasandersen.admin.user.domain.Username;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DefaultApiTokenRepositoryTest {

  @Test
  void savesTokenWithItsPersistedOwner() {
    CrudApiTokensDboRepository tokenRepository = mock(CrudApiTokensDboRepository.class);
    CrudUserDboRepository userRepository = mock(CrudUserDboRepository.class);
    UserDbo owner = new UserDbo(Username.create("owner@example.com"));
    owner.setId(42L);
    when(userRepository.findById(42L)).thenReturn(Optional.of(owner));
    when(tokenRepository.save(any(ApiTokensDbo.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    DefaultApiTokenRepository repository =
        new DefaultApiTokenRepository(tokenRepository, userRepository);
    Instant createdAt = Instant.parse("2025-01-01T00:00:00Z");
    ApiToken token =
        ApiToken.create("Build agent", "a".repeat(64), 42L, createdAt, createdAt.plusSeconds(60));

    ApiToken saved = repository.save(token);

    ArgumentCaptor<ApiTokensDbo> tokenCaptor = ArgumentCaptor.forClass(ApiTokensDbo.class);
    verify(tokenRepository).save(tokenCaptor.capture());
    assertThat(tokenCaptor.getValue().toDomain().ownerId()).isEqualTo(42L);
    assertThat(saved.name()).isEqualTo("Build agent");
    assertThat(saved.tokenHash()).isEqualTo("a".repeat(64));
  }

  @Test
  void passesOwnerIdToAtomicDeleteQuery() {
    CrudApiTokensDboRepository tokenRepository = mock(CrudApiTokensDboRepository.class);
    CrudUserDboRepository userRepository = mock(CrudUserDboRepository.class);
    DefaultApiTokenRepository repository =
        new DefaultApiTokenRepository(tokenRepository, userRepository);
    UUID tokenId = UUID.randomUUID();
    when(tokenRepository.deleteByIdAndOwnerId(tokenId, 42L)).thenReturn(1);

    assertThat(repository.deleteByIdAndOwnerId(tokenId, 42L)).isTrue();

    verify(tokenRepository).deleteByIdAndOwnerId(tokenId, 42L);
  }
}