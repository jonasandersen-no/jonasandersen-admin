package no.jonasandersen.admin.infrastructure;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import no.jonasandersen.admin.infrastructure.AdminProperties.WebAuthn;
import no.jonasandersen.admin.user.adapter.in.web.ThemeController;
import no.jonasandersen.admin.user.application.ThemeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(
    classes = {SecurityConfiguration.class, ApiTokenSecurityTest.SecurityTestConfiguration.class})
@WebAppConfiguration
class ApiTokenSecurityTest {

  @Autowired
  private WebApplicationContext applicationContext;
  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc =
        MockMvcBuilders.webAppContextSetup(applicationContext).apply(springSecurity()).build();
  }

  @Test
  void bearerTokenAuthenticatesGetAndPost() throws Exception {
    mockMvc
        .perform(get("/api/identity").header("Authorization", "Bearer user-token"))
        .andExpect(status().isOk())
        .andExpect(content().string("user@example.com"));

    mockMvc
        .perform(post("/api/identity").header("Authorization", "Bearer user-token"))
        .andExpect(status().isOk())
        .andExpect(content().string("user@example.com"));
  }

  @Test
  void adminRoutesUseTheOwnersCurrentAuthorities() throws Exception {
    mockMvc
        .perform(get("/api/admin/identity").header("Authorization", "Bearer user-token"))
        .andExpect(status().isForbidden());

    mockMvc
        .perform(get("/api/admin/identity").header("Authorization", "Bearer admin-token"))
        .andExpect(status().isOk())
        .andExpect(content().string("admin@example.com"));
  }

  @Test
  void invalidBearerDoesNotFallBackToBrowserSession() throws Exception {
    MockHttpSession session = new MockHttpSession();
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(
        org.springframework.security.authentication.UsernamePasswordAuthenticationToken
            .authenticated(
                "browser@example.com", null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

    mockMvc
        .perform(
            get("/api/identity")
                .session(session)
                .header("Authorization", "Bearer invalid-token"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void browserSessionRequestsKeepCsrfProtectionAndNonApiPagesRemainPublic() throws Exception {
    mockMvc
        .perform(post("/api/identity").with(user("browser@example.com")))
        .andExpect(status().isForbidden());

    mockMvc
        .perform(post("/api/identity").with(user("browser@example.com")).with(csrf()))
        .andExpect(status().isOk())
        .andExpect(content().string("browser@example.com"));

    mockMvc
        .perform(get("/outside"))
        .andExpect(status().isOk())
        .andExpect(content().string("public"));
  }

  @Test
  void themeIsScopedToAuthenticatedUserAndSupportsBearerAndBrowserSessions() throws Exception {
    mockMvc.perform(get("/api/theme")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/theme").header("Authorization", "Bearer user-token"))
        .andExpect(status().isOk()).andExpect(content().json("{\"theme\":\"system\"}"));
    mockMvc.perform(put("/api/theme").header("Authorization", "Bearer user-token")
            .contentType(MediaType.APPLICATION_JSON).content("{\"theme\":\"dark\"}"))
        .andExpect(status().isOk()).andExpect(content().json("{\"theme\":\"dark\"}"));
    mockMvc.perform(get("/api/theme").with(user("browser@example.com")))
        .andExpect(status().isOk()).andExpect(content().json("{\"theme\":\"system\"}"));
    mockMvc.perform(put("/api/theme").with(user("browser@example.com"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"theme\":\"light\"}"))
        .andExpect(status().isForbidden());
    mockMvc.perform(put("/api/theme").with(user("browser@example.com")).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"theme\":\"light\"}"))
        .andExpect(status().isOk()).andExpect(content().json("{\"theme\":\"light\"}"));
    mockMvc.perform(get("/api/theme").header("Authorization", "Bearer user-token"))
        .andExpect(status().isOk()).andExpect(content().json("{\"theme\":\"dark\"}"));
    mockMvc.perform(put("/api/theme").header("Authorization", "Bearer user-token")
            .contentType(MediaType.APPLICATION_JSON).content("{\"theme\":\"system\"}"))
        .andExpect(status().isOk()).andExpect(content().json("{\"theme\":\"system\"}"));
    mockMvc.perform(get("/api/theme").header("Authorization", "Bearer user-token"))
        .andExpect(status().isOk()).andExpect(content().json("{\"theme\":\"system\"}"));
  }

  @Test
  void themeRejectsMissingNullAndInvalidValues() throws Exception {
    for (String body : List.of("{}", "{\"theme\":null}", "{\"theme\":\"blue\"}",
        "{\"theme\":\"DARK\"}", "{\"theme\":1}", "null")) {
      mockMvc.perform(put("/api/theme").header("Authorization", "Bearer user-token")
              .contentType(MediaType.APPLICATION_JSON).content(body))
          .andExpect(status().isBadRequest());
    }
  }

  @RestController
  static class TestApiController {

    @GetMapping("/api/identity")
    String getIdentity(org.springframework.security.core.Authentication authentication) {
      return authentication.getName();
    }

    @PostMapping("/api/identity")
    String postIdentity(org.springframework.security.core.Authentication authentication) {
      return authentication.getName();
    }

    @GetMapping("/api/admin/identity")
    String getAdminIdentity(org.springframework.security.core.Authentication authentication) {
      return authentication.getName();
    }

    @GetMapping("/outside")
    String outside() {
      return "public";
    }
  }

  @Configuration(proxyBeanMethods = false)
  @EnableWebMvc
  static class SecurityTestConfiguration {

    @Bean
    AdminProperties adminProperties() {
      return new AdminProperties(
          Map.of(),
          new AdminProperties.Actuator("test", "test"),
          new AdminProperties.Discord("test"),
          new AdminProperties.Minecraft("localhost", "test"),
          new WebAuthn("localhost", "test", List.of("http://localhost")));
    }

    @Bean
    TestApiController testApiController() {
      return new TestApiController();
    }

    @Bean
    ThemeController themeController() {
      return new ThemeController(ThemeService.configureForTest());
    }

    @Bean
    DataSource dataSource() {
      return org.mockito.Mockito.mock(DataSource.class);
    }

    @Bean
    JdbcOperations jdbcOperations() {
      return org.mockito.Mockito.mock(JdbcOperations.class);
    }

    @Bean
    OpaqueTokenIntrospector tokenIntrospector() {
      return token -> {
        String username;
        String authority;
        if ("user-token".equals(token)) {
          username = "user@example.com";
          authority = "ROLE_USER";
        } else if ("admin-token".equals(token)) {
          username = "admin@example.com";
          authority = "ROLE_ADMIN";
        } else {
          throw new OAuth2AuthenticationException(
              new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "invalid", null));
        }
        return new DefaultOAuth2AuthenticatedPrincipal(
            username, Map.of("sub", username), List.of(new SimpleGrantedAuthority(authority)));
      };
    }
  }
}
