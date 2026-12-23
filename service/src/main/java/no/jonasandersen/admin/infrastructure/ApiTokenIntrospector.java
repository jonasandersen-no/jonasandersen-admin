package no.jonasandersen.admin.infrastructure;

import java.util.List;
import java.util.Map;
import no.jonasandersen.admin.user.ApiTokenHash;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;
import org.springframework.stereotype.Component;

@Component
class ApiTokenIntrospector implements OpaqueTokenIntrospector {

  private static final String TOKEN_LOOKUP =
      """
          SELECT u.username, authorities.authority
          FROM api_tokens token
          JOIN users u ON u.id = token.owner_id
          LEFT JOIN authorities ON authorities.username = u.username
          WHERE token.token_hash = ?
            AND token.revoked_at IS NULL
            AND (token.expires_at IS NULL OR token.expires_at > CURRENT_TIMESTAMP)
            AND u.enabled = TRUE
          ORDER BY authorities.authority
          """;

  private final JdbcOperations jdbcOperations;

  ApiTokenIntrospector(JdbcOperations jdbcOperations) {
    this.jdbcOperations = jdbcOperations;
  }

  @Override
  public DefaultOAuth2AuthenticatedPrincipal introspect(String token) {
    if (token.isBlank()) {
      throw invalidToken();
    }

    List<TokenOwnerAuthority> rows =
        jdbcOperations.query(
            TOKEN_LOOKUP,
            (resultSet, rowNumber) ->
                new TokenOwnerAuthority(
                    resultSet.getString("username"), resultSet.getString("authority")),
            ApiTokenHash.hashSecret(token));
    if (rows.isEmpty()) {
      throw invalidToken();
    }

    String username = rows.getFirst().username();
    List<GrantedAuthority> authorities =
        rows.stream()
            .map(TokenOwnerAuthority::authority)
            .filter(authority -> authority != null && !authority.isBlank())
            .distinct()
            .map(authority -> (GrantedAuthority) new SimpleGrantedAuthority(authority))
            .toList();
    return new DefaultOAuth2AuthenticatedPrincipal(
        username, Map.of("sub", username), authorities);
  }

  private static OAuth2AuthenticationException invalidToken() {
    return new OAuth2AuthenticationException(
        new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "The access token is invalid or inactive",
            null));
  }

  private record TokenOwnerAuthority(String username, String authority) {

  }
}