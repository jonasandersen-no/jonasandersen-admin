package no.jonasandersen.admin.lol;

import java.util.Map;

public record Champions(Map<String, Champion> data) {

  record Champion(String name) {

  }
}
