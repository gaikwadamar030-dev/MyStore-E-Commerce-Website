package com.mystore.config;

import com.mystore.model.Account;
import com.mystore.repository.AccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class AdminSeed implements CommandLineRunner {
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    @Value("${ADMIN_EMAIL:}") private String email;
    @Value("${ADMIN_PASSWORD:}") private String password;

    public AdminSeed(AccountRepository accounts, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.passwords = passwords;
    }

    @Override
    public void run(String... args) {
        if (email.isBlank() && password.isBlank()) return;
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || email.length() > 254
            || password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Set a valid ADMIN_EMAIL and ADMIN_PASSWORD (12–72 bytes).");
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        Account existing = accounts.findByEmail(normalized).orElse(null);
        if (existing != null) {
            if (!existing.admin) throw new IllegalStateException("Choose an unused email for the admin account.");
            return;
        }
        Account admin = new Account();
        admin.name = "Store Admin";
        admin.email = normalized;
        admin.passwordHash = passwords.encode(password);
        admin.admin = true;
        accounts.save(admin);
    }
}
