package com.realestate.auth.config;

import com.realestate.auth.entity.AuthUser;
import com.realestate.auth.entity.Role;
import com.realestate.auth.repository.AuthUserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final AuthUserRepository authUserRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(AuthUserRepository authUserRepository, PasswordEncoder passwordEncoder) {
        this.authUserRepository = authUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        // Seed 1 Admin, 2 Agents, 1 Owner, 2 Customers (no duplicates on restart)
        seedUser("admin@realestate.com", "Admin@123", Role.ADMIN);
        seedUser("agent1@realestate.com", "Agent@123", Role.AGENT);
        seedUser("agent2@realestate.com", "Agent@123", Role.AGENT);
        seedUser("owner1@realestate.com", "Owner@123", Role.OWNER);
        seedUser("customer1@realestate.com", "Customer@123", Role.CUSTOMER);
        seedUser("customer2@realestate.com", "Customer@123", Role.CUSTOMER);
    }

    private void seedUser(String email, String rawPassword, Role role) {
        if (!authUserRepository.existsByEmail(email)) {
            AuthUser user = new AuthUser();
            user.setEmail(email);
            user.setPasswordHash(passwordEncoder.encode(rawPassword));
            user.setRole(role);
            user.setEnabled(true);
            authUserRepository.save(user);
        }
    }
}
