package no.jonasandersen.admin.user.application.port;

import java.util.List;
import java.util.UUID;
import no.jonasandersen.admin.user.domain.ApiToken;

public interface ApiTokenRepository {

  ApiToken save(ApiToken token);

  boolean deleteByIdAndOwnerId(UUID tokenId, Long ownerId);

  List<ApiToken> findAllByOwnerId(Long ownerId);
}