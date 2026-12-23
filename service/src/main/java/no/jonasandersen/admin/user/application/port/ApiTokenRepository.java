package no.jonasandersen.admin.user.application.port;

import java.util.UUID;
import no.jonasandersen.admin.user.domain.ApiToken;

public interface ApiTokenRepository {

  ApiToken save(ApiToken token);

  boolean deleteByIdAndOwnerId(UUID tokenId, Long ownerId);
}