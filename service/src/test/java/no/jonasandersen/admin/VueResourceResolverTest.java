package no.jonasandersen.admin;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import no.jonasandersen.admin.adapter.in.web.TemperatureController;
import no.jonasandersen.admin.application.port.StoreMeasurement;
import no.jonasandersen.admin.user.adapter.in.web.GlobalControllerAdvice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
    controllers = {VueIndexHtmlController.class, TemperatureController.class},
    excludeFilters =
    @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = GlobalControllerAdvice.class))
@AutoConfigureMockMvc(addFilters = false)
@Import(MvcConfig.class)
class VueResourceResolverTest {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private VueIndexHtmlController indexController;

  @MockitoBean
  private CacheManager cacheManager;

  @MockitoBean
  private StoreMeasurement storeMeasurement;

  @BeforeEach
  void setUp() {
    when(indexController.loadIndexHtml())
        .thenReturn(
            new ByteArrayResource("vue-index".getBytes(StandardCharsets.UTF_8)) {
              @Override
              public long lastModified() {
                return 0;
              }
            });
  }

  @Test
  void missingApiPathReturnsNotFound() throws Exception {
    mvc.perform(get("/api/does-not-exist"))
        .andExpect(status().isNotFound());
  }

  @Test
  void apiRootReturnsNotFound() throws Exception {
    mvc.perform(get("/api"))
        .andExpect(status().isNotFound());
  }

  @Test
  void existingApiMappingIsUnaffected() throws Exception {
    mvc.perform(post("/api/temperature")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "objecttag": "device123",
                  "sensors": [
                    {"sensortag": "mC", "sensorvalue": "12345"},
                    {"sensortag": "Humidity", "sensorvalue": "60"}
                  ]
                }
                """))
        .andExpect(status().isCreated());
  }

  @Test
  void nonApiPathsKeepVueFallback() throws Exception {
    mvc.perform(get("/dashboard/orders"))
        .andExpect(status().isOk())
        .andExpect(content().string("vue-index"));

    mvc.perform(get("/apiary"))
        .andExpect(status().isOk())
        .andExpect(content().string("vue-index"));
  }

  @Test
  void existingStaticResourceIsServed() throws Exception {
    mvc.perform(get("/main.css"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.valueOf("text/css")));
  }
}