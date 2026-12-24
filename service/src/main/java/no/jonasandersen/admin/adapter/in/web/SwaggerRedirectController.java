package no.jonasandersen.admin.adapter.in.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SwaggerRedirectController {

  @GetMapping("/swagger-ui")
  String swaggerUi() {
    return "redirect:/swagger-ui/index.html";
  }
}
