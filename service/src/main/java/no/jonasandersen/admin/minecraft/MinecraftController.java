package no.jonasandersen.admin.minecraft;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/minecraft")
public class MinecraftController {

  private final Minecraft minecraft;

  public MinecraftController(Minecraft minecraft) {
    this.minecraft = minecraft;
  }

  @GetMapping("/players")
  public ResponseEntity<List<String>> getPlayerList() {
    List<String> players = minecraft.listPlayers();

    if (players == null) {
      return ResponseEntity.noContent().build();
    }

    return ResponseEntity.ok(players);
  }
}
