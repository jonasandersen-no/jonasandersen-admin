package no.jonasandersen.admin.user.adapter.out.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import java.util.Optional;
import no.jonasandersen.admin.ModuleTest;
import no.jonasandersen.admin.domain.Theme;
import no.jonasandersen.admin.user.application.port.UserSettingsRepository;
import no.jonasandersen.admin.user.domain.UserNotFoundException;
import no.jonasandersen.admin.user.domain.Username;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@ModuleTest
class DefaultUserSettingsRepositoryTest {

  private static final Logger log =
      LoggerFactory.getLogger(DefaultUserSettingsRepositoryTest.class);

  @Autowired private UserSettingsRepository repository;
  @Autowired private CrudUserSettingsRepository jdbcRepository;
  @Autowired private CrudUserDboRepository userRepository;
  @Autowired private EntityManager entityManager;

  @Test
  @Transactional
  void findTheme() {
    UserDbo user = userRepository.save(new UserDbo(Username.create("findThemeUsername")));

    UserSettingsDbo saved = jdbcRepository.save(new UserSettingsDbo(user, "theme"));

    log.info("Saved: {}", saved);
    Optional<Theme> theme = repository.findTheme(new Username(saved.getUser().getUsername()));

    log.info("Theme: {}", theme);
    assertThat(theme).isNotEmpty().get().extracting(Theme::value).isEqualTo("theme");
  }

  @Test
  @Transactional
  void savesAndUpdatesSettingsForEachUser() {
    Username first = Username.create("theme-first");
    Username second = Username.create("theme-second");
    userRepository.save(new UserDbo(first));
    userRepository.save(new UserDbo(second));

    repository.saveTheme(first, Theme.from("dark"));
    repository.saveTheme(second, Theme.from("light"));
    entityManager.flush();
    entityManager.clear();

    assertThat(repository.findTheme(first)).contains(Theme.from("dark"));
    assertThat(repository.findTheme(second)).contains(Theme.from("light"));

    repository.saveTheme(first, Theme.from("system"));
    entityManager.flush();
    entityManager.clear();

    assertThat(repository.findTheme(first)).contains(Theme.from("system"));
    assertThat(repository.findTheme(second)).contains(Theme.from("light"));
  }

  @Test
  @Transactional
  void rejectsSavingSettingsForUnknownUser() {
    assertThatThrownBy(() -> repository.saveTheme(Username.create("missing"), Theme.from("dark")))
        .isInstanceOf(UserNotFoundException.class);
  }

  @Test
  void savesAcrossSeparateTransactions() {
    Username username = Username.create("theme-committed");
    UserDbo user = userRepository.save(new UserDbo(username));
    try {
      repository.saveTheme(username, Theme.from("dark"));
      assertThat(repository.findTheme(username)).contains(Theme.from("dark"));
      repository.saveTheme(username, Theme.from("light"));
      assertThat(repository.findTheme(username)).contains(Theme.from("light"));
    } finally {
      userRepository.deleteById(user.getId());
    }
  }
}
