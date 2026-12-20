package no.jonasandersen.admin.lol;

import static org.assertj.core.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class FetchChampionsTest {

  @Test
  void testGetVersion() {
    FetchChampions fetchChampions = new FetchChampions(RestClient.builder());

    String version = fetchChampions.getVersion();

    System.out.println(version);

    assertThat(version).isNotNull();
  }

  @Test
  void getChampions() {
    FetchChampions fetchChampions = new FetchChampions(RestClient.builder());

    List<String> strings = fetchChampions.fetchChampionNames();

    System.out.println(strings);

    assertThat(strings).isNotNull();
  }
}