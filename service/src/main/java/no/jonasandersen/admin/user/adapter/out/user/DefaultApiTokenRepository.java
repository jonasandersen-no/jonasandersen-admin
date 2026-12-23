package no.jonasandersen.admin.user.adapter.out.user;

import java.util.List;
import java.util.UUID;
import no.jonasandersen.admin.user.application.port.ApiTokenRepository;
import no.jonasandersen.admin.user.domain.ApiToken;
import no.jonasandersen.admin.user.domain.UserNotFoundException;

class DefaultApiTokenRepository implements ApiTokenRepository {

  private final CrudApiTokensDboRepository tokenRepository;
  private final CrudUserDboRepository userRepository;

  DefaultApiTokenRepository(
      CrudApiTokensDboRepository tokenRepository, CrudUserDboRepository userRepository) {
    this.tokenRepository = tokenRepository;
    this.userRepository = userRepository;
  }

  @Override
  public ApiToken save(ApiToken token) {
    UserDbo owner =
        userRepository.findById(token.ownerId()).orElseThrow(UserNotFoundException::new);
    return tokenRepository.save(new ApiTokensDbo(token, owner)).toDomain();
  }

  @Override
  public boolean deleteByIdAndOwnerId(UUID tokenId, Long ownerId) {
    return tokenRepository.deleteByIdAndOwnerId(tokenId, ownerId) > 0;
  }

  @Override
  public List<ApiToken> findAllByOwnerId(Long ownerId) {
    List<ApiTokensDbo> tokens = tokenRepository.findAllByOwnerId(ownerId);

    return tokens.stream().map(ApiTokensDbo::toDomain).toList();
  }

}