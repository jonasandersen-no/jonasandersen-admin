package no.jonasandersen.admin.user.adapter.in.web;

import jakarta.validation.Valid;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import no.jonasandersen.admin.generated.api.ApiTokensApi;
import no.jonasandersen.admin.generated.model.CreateApiTokenRequest;
import no.jonasandersen.admin.generated.model.CreateApiTokenResponse;
import no.jonasandersen.admin.generated.model.GetApiTokenResponse;
import no.jonasandersen.admin.user.application.ApiTokenService;
import no.jonasandersen.admin.user.domain.ApiToken;
import no.jonasandersen.admin.user.domain.UserNotFoundException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ApiTokensController implements ApiTokensApi {

  private final ApiTokenService tokenService;

  public ApiTokensController(ApiTokenService tokenService) {
    this.tokenService = tokenService;
  }

  @Override
  public ResponseEntity<CreateApiTokenResponse> createApiToken(
      CreateApiTokenRequest createApiTokenRequest) {
    String username = authenticatedUsername();
    if (username == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    try {
      var expiresAt = createApiTokenRequest.getExpiresAt().orElse(null);
      ApiTokenService.CreatedApiToken createdToken =
          tokenService.createToken(
              username,
              createApiTokenRequest.getName(),
              expiresAt == null ? null : expiresAt.toInstant());
      var token = createdToken.token();
      CreateApiTokenResponse response =
          new CreateApiTokenResponse(
              token.id(),
              token.name(),
              createdToken.secret(),
              token.createdAt().atOffset(ZoneOffset.UTC),
              token.expiresAt() == null ? null : token.expiresAt().atOffset(ZoneOffset.UTC));
      return ResponseEntity.status(HttpStatus.CREATED)
          .cacheControl(CacheControl.noStore())
          .body(response);
    } catch (IllegalArgumentException exception) {
      return ResponseEntity.badRequest().cacheControl(CacheControl.noStore()).build();
    } catch (UserNotFoundException exception) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .cacheControl(CacheControl.noStore())
          .build();
    }
  }

  @Override
  public ResponseEntity<Void> deleteApiToken(UUID tokenId) {
    String username = authenticatedUsername();
    if (username == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
    if (!tokenService.deleteToken(tokenId, username)) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.noContent().build();
  }


  @Override
  public ResponseEntity<List<GetApiTokenResponse>> getApiTokens() {
    String username = authenticatedUsername();
    if (username == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    List<ApiToken> apiTokens = tokenService.listTokensForUser(username);

    List<GetApiTokenResponse> response =
        apiTokens.stream()
            .map(
                apiToken ->
                    new GetApiTokenResponse(
                        apiToken.id(),
                        apiToken.name(),
                        apiToken.createdAt().atOffset(ZoneOffset.UTC),
                        apiToken.expiresAt() == null
                            ? null
                            : apiToken.expiresAt().atOffset(ZoneOffset.UTC)))
            .toList();
    return ResponseEntity.ok(response);

  }

  private static String authenticatedUsername() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null
        || !authentication.isAuthenticated()
        || authentication instanceof AnonymousAuthenticationToken) {
      return null;
    }
    return authentication.getName();
  }
}