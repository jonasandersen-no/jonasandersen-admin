package no.jonasandersen.admin.lol;

import java.util.List;
import no.jonasandersen.admin.lol.Champions.Champion;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class FetchChampions {

  private final RestClient restClient;

  public FetchChampions(RestClient.Builder builder) {
    this.restClient = builder
        .baseUrl("https://ddragon.leagueoflegends.com")
        .build();
  }

  String getVersion() {
    RealmVersions versions = restClient.get()
        .uri("/realms/euw.json")
        .retrieve()
        .body(RealmVersions.class);

    if (versions != null && versions.n() != null) {
      return versions.n().champion();
    }

    throw new RuntimeException("Failed to find champion version");
  }

   public List<String> fetchChampionNames() {
     String version = getVersion();

     Champions body = restClient.get().uri("/cdn/%s/data/en_US/champion.json".formatted(version))
         .retrieve()
         .body(Champions.class);

     if (body != null) {
       return body.data().values().stream()
           .map(Champion::name)
           .toList();
     }

     throw new RuntimeException("Failed to find champion data");
   }
}
