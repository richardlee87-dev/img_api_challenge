package com.example.imgapi.web;

import com.example.imgapi.service.ImgurOAuthService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.view.RedirectView;

import java.security.SecureRandom;
import java.util.Base64;

@Controller @RequiredArgsConstructor
public class ImgurOAuthController {

  private final ImgurOAuthService oauth;
  private final SecureRandom rnd = new SecureRandom();

  @GetMapping("/oauth/imgur/login")
  public RedirectView login(HttpSession session) {
    byte[] bytes = new byte[16]; rnd.nextBytes(bytes);
    String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    session.setAttribute("imgur_oauth_state", state);
    return new RedirectView(oauth.buildAuthorizationUrl(state));
  }

  @GetMapping("/oauth/imgur/callback")
  public RedirectView callback(@RequestParam String code, @RequestParam String state, HttpSession session) {
    String saved = (String) session.getAttribute("imgur_oauth_state");
    if (saved == null || !saved.equals(state)) {
      return new RedirectView("/?oauth=state_mismatch");
    }
    oauth.exchangeCode(code);
    return new RedirectView("/?oauth=success");
  }
}
