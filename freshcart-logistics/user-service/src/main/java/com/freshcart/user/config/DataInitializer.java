package com.freshcart.user.config;

import com.freshcart.user.model.Role;
import com.freshcart.user.model.User;
import com.freshcart.user.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    /** Seeds a demo admin: admin@freshcart.com / Admin@123 (change it for anything beyond local testing). */
    @Bean
    CommandLineRunner seedAdmin(UserRepository repo, PasswordEncoder encoder) {
        return args -> {
            if (!repo.existsByEmail("admin@freshcart.com")) {
                User admin = new User();
                admin.setFullName("FreshCart Admin");
                admin.setEmail("admin@freshcart.com");
                admin.setPassword(encoder.encode("Admin@123"));
                admin.setRole(Role.ADMIN);
                repo.save(admin);
            }
        };
    }
}
