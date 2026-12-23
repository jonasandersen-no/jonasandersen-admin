package no.jonasandersen.admin.user.adapter.out.user;

import no.jonasandersen.admin.user.application.port.UserRepository;
import no.jonasandersen.admin.user.application.port.ApiTokenRepository;
import no.jonasandersen.admin.user.application.port.UserSettingsRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Config {

  @Bean
  UserSettingsRepository userSettingsRepository(
      CrudUserSettingsRepository repository, CrudUserDboRepository userRepository) {
    return new DefaultUserSettingsRepository(repository, userRepository);
  }

  @Bean
  UserRepository userRepository(CrudUserDboRepository repository) {
    return DefaultUserRepository.create(repository);
  }

  @Bean
  ApiTokenRepository apiTokenRepository(
      CrudApiTokensDboRepository tokenRepository, CrudUserDboRepository userRepository) {
    return new DefaultApiTokenRepository(tokenRepository, userRepository);
  }
}
