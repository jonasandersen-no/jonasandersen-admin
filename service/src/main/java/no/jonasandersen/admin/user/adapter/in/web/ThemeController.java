package no.jonasandersen.admin.user.adapter.in.web;

import no.jonasandersen.admin.domain.Theme;
import no.jonasandersen.admin.generated.api.ThemeApi;
import no.jonasandersen.admin.generated.model.ThemePreference;
import no.jonasandersen.admin.generated.model.ThemePreference.ThemeEnum;
import no.jonasandersen.admin.user.application.ThemeService;
import no.jonasandersen.admin.user.domain.UserNotFoundException;
import no.jonasandersen.admin.user.domain.Username;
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
public class ThemeController implements ThemeApi {

  private final ThemeService themeService;

  public ThemeController(ThemeService themeService) {
    this.themeService = themeService;
  }

  @Override
  public ResponseEntity<ThemePreference> getTheme() {
    Username username = authenticatedUsername();
    if (username == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    Theme theme = themeService.findTheme(username);
    return ResponseEntity.ok().cacheControl(CacheControl.noStore())
        .body(new ThemePreference(ThemeEnum.fromValue(theme.value())));
  }

  @Override
  public ResponseEntity<ThemePreference> putTheme(ThemePreference preference) {
    Username username = authenticatedUsername();
    if (username == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
    if (preference == null || preference.getTheme() == null) {
      return ResponseEntity.badRequest().build();
    }

    try {
      themeService.saveTheme(username, Theme.from(preference.getTheme().getValue()));
      return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(preference);
    } catch (UserNotFoundException exception) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
  }

  private static Username authenticatedUsername() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null
        || !authentication.isAuthenticated()
        || authentication instanceof AnonymousAuthenticationToken) {
      return null;
    }
    return Username.create(authentication.getName());
  }
}