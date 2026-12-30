package com.mystore;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/auth")
public class LogoutController {
 @PostMapping("/logout")
 public void logout(HttpServletRequest request) {
  var session=request.getSession(false);
  if(session!=null) session.invalidate();
 }
 @GetMapping("/session")
 public Map<String,Boolean> status(HttpServletRequest request) {
  var session=request.getSession(false);
  return Map.of("loggedIn",session!=null && session.getAttribute("customerId") instanceof Long);
 }
}
