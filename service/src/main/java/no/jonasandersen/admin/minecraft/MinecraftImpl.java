package no.jonasandersen.admin.minecraft;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import no.jonasandersen.admin.infrastructure.AdminProperties;
import no.jonasandersen.admin.minecraft.internal.RconClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class MinecraftImpl implements Minecraft {

  private static final Logger log = LoggerFactory.getLogger(MinecraftImpl.class);
  private final AdminProperties properties;

  public MinecraftImpl(AdminProperties properties) {
    this.properties = properties;
  }

  @Override
  public List<String> listPlayers() {
    String list;
    try (RconClient rconClient = new RconClient(properties.minecraft().hostname(), 25575,
        properties.minecraft().password())) {

      list = rconClient.command("list");
    } catch (IOException e) {
      throw new RuntimeException(e);
    }

    if (list != null) {
      String[] split = list.split(":");
      if (split.length == 2) {
        String[] players = split[1].split("\n");

        List<String> filtered = new ArrayList<>(players.length);
        for (String player : players) {
          filtered.add(player.trim());
        }

        log.info("Found players: {}", filtered);
        return filtered;
      }
    }

    return null;
  }
}
