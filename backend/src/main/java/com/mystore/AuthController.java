package com.mystore;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
import java.util.Locale;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
@RestController
@RequestMapping("/api/auth")
public class AuthController {
 private final CustomerRepository customers;
 private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
 public AuthController(CustomerRepository customers) { this.customers=customers; }
 public record Credentials(String name,String email,String password) {}
 @PostMapping("/register")
 public Map<String,Object> register(@RequestBody Credentials input) {
  if(input.email()==null || !input.email().contains("@") || input.password()==null || input.password().length()<8 || input.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72 || input.name()==null || input.name().isBlank())
   throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid registration");
  String email=input.email().trim().toLowerCase(Locale.ROOT);
  if(customers.findByEmail(email).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Email already registered");
  Customer customer=new Customer();
  customer.name=input.name().trim(); customer.email=email; customer.passwordHash=encoder.encode(input.password());
  customers.save(customer);
  return Map.of("id",customer.id,"name",customer.name);
 }
 @PostMapping("/login")
 public Map<String,Object> login(@RequestBody Credentials input,jakarta.servlet.http.HttpServletRequest request) {
  if(input.email()==null || input.password()==null || input.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
  Customer customer=customers.findByEmail(input.email().trim().toLowerCase(Locale.ROOT)).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
  if(!encoder.matches(input.password(),customer.passwordHash)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
  var session=request.getSession(false);
  if(session!=null) session.invalidate();
  request.getSession(true).setAttribute("customerId",customer.id);
  return Map.of("id",customer.id,"name",customer.name);
 }
}
