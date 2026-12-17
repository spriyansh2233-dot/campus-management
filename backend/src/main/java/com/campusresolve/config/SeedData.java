package com.campusresolve.config;

import com.campusresolve.entity.*;
import com.campusresolve.repository.*;
import com.campusresolve.security.CampusPasswordEncoder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.List;
import java.util.Locale;

@Configuration
public class SeedData {
    @Bean
    CommandLineRunner seed(CategoryRepository categories, UserRepository users,
                           PasswordEncoder passwordEncoder,
                           @Value("${app.admin.email:}") String adminEmail,
                           @Value("${app.admin.password:}") String adminPassword) {
        return args -> {
            if (categories.count() == 0) {
                categories.saveAll(List.of(
                    new Category("Wi-Fi"), new Category("Electrical"),
                    new Category("Water Supply"), new Category("Cleanliness"),
                    new Category("Classroom Equipment"), new Category("Other")
                ));
            }
            if (!adminEmail.isBlank() && !adminPassword.isBlank()
                    && !users.existsByEmailIgnoreCase(adminEmail.trim())) {
                if (adminPassword.length() < 12) {
                    throw new IllegalArgumentException("ADMIN_PASSWORD must have at least 12 characters");
                }
                if (!CampusPasswordEncoder.fitsBcryptLimit(adminPassword)) {
                    throw new IllegalArgumentException("ADMIN_PASSWORD must be at most 72 UTF-8 bytes");
                }
                AppUser admin = new AppUser();
                admin.setName("Demo Administrator");
                admin.setEmail(adminEmail.trim().toLowerCase(Locale.ROOT));
                admin.setPasswordHash(passwordEncoder.encode(adminPassword));
                admin.setRole(Role.ADMIN);
                users.save(admin);
                System.out.println("Demo admin was created from local environment variables.");
            }
        };
    }
}
