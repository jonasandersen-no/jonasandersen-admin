package no.jonasandersen.admin.lol;


import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController()
@RequestMapping("/api/public/lol")
public class LolController {

  private final FetchChampions fetchChampions;
  private final CacheManager cacheManager;

  public LolController(FetchChampions fetchChampions, CacheManager cacheManager) {
    this.fetchChampions = fetchChampions;
    this.cacheManager = cacheManager;
  }

  @Scheduled(fixedRate = 30, timeUnit = TimeUnit.DAYS)
  public void resetCache() {
    Cache champions = cacheManager.getCache("champions");
    if (champions != null) {
      champions.invalidate();
    }
  }

  @GetMapping("/champions")
  @Cacheable(value = "champions")
  public List<String> champions() {
    return fetchChampions.fetchChampionNames();
  }
}
