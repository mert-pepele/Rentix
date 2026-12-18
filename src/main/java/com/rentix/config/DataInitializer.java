package com.rentix.config;

import com.rentix.model.Role;
import com.rentix.model.User;
import com.rentix.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        userRepository.save(new User("admin", passwordEncoder.encode("admin123"), "Admin Kullanıcı",
                "admin@rentix.com", LocalDate.of(1990, 1, 1), LocalDate.of(2010, 1, 1), Role.ADMIN));

        userRepository.save(new User("personel", passwordEncoder.encode("personel123"), "Personel Kullanıcı",
                "personel@rentix.com", LocalDate.of(1995, 5, 10), LocalDate.of(2015, 6, 1), Role.PERSONEL));

        userRepository.save(new User("musteri", passwordEncoder.encode("musteri123"), "Müşteri Kullanıcı",
                "musteri@rentix.com", LocalDate.of(2000, 3, 15), LocalDate.of(2020, 4, 1), Role.MUSTERI));
    }
}