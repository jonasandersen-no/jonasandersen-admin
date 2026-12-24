package no.jonasandersen.admin.adapter.in.web;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

class SwaggerRedirectControllerTest {

  private final MockMvcTester mvc = MockMvcTester.of(SwaggerRedirectController.class);

  @Test
  void swaggerUiReturnsStatus302() {
    mvc.get().uri("/swagger-ui")
        .assertThat()
        .hasStatus(HttpStatus.FOUND);
  }
}