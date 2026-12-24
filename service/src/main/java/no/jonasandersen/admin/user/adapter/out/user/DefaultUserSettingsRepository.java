package no.jonasandersen.admin.user.adapter.out.user;

import java.util.Optional;
import no.jonasandersen.admin.domain.Theme;
import no.jonasandersen.admin.user.application.port.UserSettingsRepository;
import no.jonasandersen.admin.user.domain.UserNotFoundException;
import no.jonasandersen.admin.user.domain.Username;
import org.springframework.transaction.annotation.Transactional;

class DefaultUserSettingsRepository implements UserSettingsRepository {

  private final CrudUserSettingsRepository repository;
  private final CrudUserDboRepository userRepository;

  public DefaultUserSettingsRepository(
      CrudUserSettingsRepository repository, CrudUserDboRepository userRepository) {
    this.repository = repository;
    this.userRepository = userRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Theme> findTheme(Username username) {
    Optional<UserSettingsDbo> userSettingsDbo = repository.findByUsername(username.value());

    return userSettingsDbo.map(UserSettingsDbo::getTheme).map(Theme::new);
  }

  @Override
  @Transactional
  public void saveTheme(Username username, Theme theme) {
    Optional<UserSettingsDbo> settingsOpt = repository.findByUsername(username.value());

    if (settingsOpt.isPresent()) {
      UserSettingsDbo settings = settingsOpt.get();
      settings.setTheme(theme.value());
      repository.save(settings);
    } else {
      UserDbo user = userRepository.findByUsername(username.value())
          .orElseThrow(UserNotFoundException::new);
      UserSettingsDbo settings = new UserSettingsDbo(user, theme.value());
      repository.save(settings);
    }
  }
}
