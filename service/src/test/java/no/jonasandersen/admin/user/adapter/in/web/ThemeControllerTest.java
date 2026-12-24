package no.jonasandersen.admin.user.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import no.jonasandersen.admin.domain.Theme;
import no.jonasandersen.admin.generated.model.ThemePreference;
import no.jonasandersen.admin.generated.model.ThemePreference.ThemeEnum;
import no.jonasandersen.admin.user.application.ThemeService;
import no.jonasandersen.admin.user.domain.UserNotFoundException;
import no.jonasandersen.admin.user.domain.Username;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class ThemeControllerTest {

  private final ThemeService service = mock(ThemeService.class);
  private final ThemeController controller = new ThemeController(service);

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void requiresAuthenticationEvenForAnonymousPrincipal() {
    assertThat(controller.getTheme().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
        "key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
    assertThat(controller.getTheme().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(controller.putTheme(new ThemePreference(ThemeEnum.DARK)).getStatusCode())
        .isEqualTo(HttpStatus.UNAUTHORIZED);
    verifyNoInteractions(service);
  }

  @Test
  void missingUserDoesNotReturnSuccessfulWrite() {
    SecurityContextHolder.getContext().setAuthentication(
        UsernamePasswordAuthenticationToken.authenticated("missing", "", List.of()));
    doThrow(new UserNotFoundException()).when(service)
        .saveTheme(Username.create("missing"), Theme.from("dark"));

    assertThat(controller.putTheme(new ThemePreference(ThemeEnum.DARK)).getStatusCode())
        .isEqualTo(HttpStatus.UNAUTHORIZED);
  }
}