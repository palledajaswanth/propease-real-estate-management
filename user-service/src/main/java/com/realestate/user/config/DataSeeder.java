package com.realestate.user.config;

import com.realestate.user.entity.UserProfile;
import com.realestate.user.repository.UserProfileRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserProfileRepository userProfileRepository;

    public DataSeeder(UserProfileRepository userProfileRepository) {
        this.userProfileRepository = userProfileRepository;
    }

    @Override
    public void run(String... args) {
        // IDs 1..6 match the seeded users in AuthService
        seedProfile(1L, "admin@realestate.com", "System Admin", "9000000001", "ADMIN", null, "Vijayawada");
        seedProfile(2L, "agent1@realestate.com", "Ravi Kumar", "9876543210", "AGENT", "Vijayawada Homes", "Vijayawada");
        seedProfile(3L, "agent2@realestate.com", "Priya Sharma", "9876543211", "AGENT", "Krishna Realty", "Vijayawada");
        seedProfile(4L, "owner1@realestate.com", "Suresh Reddy", "9876543212", "OWNER", null, "Vijayawada");
        seedProfile(5L, "customer1@realestate.com", "Ananya Rao", "9876543213", "CUSTOMER", null, "Vijayawada");
        seedProfile(6L, "customer2@realestate.com", "Karthik Verma", "9876543214", "CUSTOMER", null, "Vijayawada");
    }

    private void seedProfile(Long id, String email, String fullName, String phone,
                             String role, String agencyName, String city) {
        if (!userProfileRepository.existsByEmail(email)) {
            UserProfile profile = new UserProfile();
            profile.setId(id);
            profile.setEmail(email);
            profile.setFullName(fullName);
            profile.setPhone(phone);
            profile.setRole(role);
            profile.setAgencyName(agencyName);
            profile.setCity(city);
            profile.setEnabled(true);
            userProfileRepository.save(profile);
        }
    }
}
