package com.mystore.controller;

import com.mystore.model.Account;
import com.mystore.repository.AccountRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AccountController {
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;

    public AccountController(AccountRepository accounts, PasswordEncoder encoder) {
        this.accounts = accounts;
        this.encoder = encoder;
    }

    public record Registration(@NotBlank @Size(max=60) String name,
        @NotBlank @Email @Size(max=254) String email,
        @NotBlank @Size(min=8,max=72) String password) {}

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> register(@Valid @RequestBody Registration input) {
        String email = input.email().trim().toLowerCase(Locale.ROOT);
        if (input.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is too long");
        }
        if (accounts.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        Account account = new Account();
        account.name = input.name().trim();
        account.email = email;
        account.passwordHash = encoder.encode(input.password());
        try {
            accounts.save(account);
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        return Map.of("message", "Account created");
    }

    @GetMapping("/me")
    public Map<String, Object> me(Principal principal) {
        if (principal == null) return Map.of("authenticated", false);
        Account account = accounts.findByEmail(principal.getName()).orElseThrow();
        return Map.of("authenticated", true, "name", account.name, "email", account.email, "admin", account.admin);
    }
}
