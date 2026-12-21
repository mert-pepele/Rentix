package com.rentix.config;

import com.rentix.model.Car;
import com.rentix.model.CarCategory;
import com.rentix.model.CarStatus;
import com.rentix.model.FuelType;
import com.rentix.model.Role;
import com.rentix.model.Transmission;
import com.rentix.model.User;
import com.rentix.repository.CarRepository;
import com.rentix.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CarRepository carRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, CarRepository carRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.carRepository = carRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        addUsers();
        addCars();
    }

    private void addUsers() {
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

    private void addCars() {
        if (carRepository.count() > 0) {
            return;
        }

        carRepository.save(new Car("Fiat", "Egea", 2022, "34 ABC 101",
                CarCategory.EKONOMIK, Transmission.MANUEL, FuelType.DIZEL, 1200, 45000));

        carRepository.save(new Car("Renault", "Clio", 2023, "34 ABC 102",
                CarCategory.EKONOMIK, Transmission.OTOMATIK, FuelType.BENZIN, 1400, 20000));

        carRepository.save(new Car("Toyota", "Corolla", 2023, "34 ABC 103",
                CarCategory.ORTA, Transmission.OTOMATIK, FuelType.HIBRIT, 1900, 30000));

        carRepository.save(new Car("Volkswagen", "Passat", 2022, "34 ABC 104",
                CarCategory.ORTA, Transmission.OTOMATIK, FuelType.DIZEL, 2300, 60000));

        carRepository.save(new Car("Hyundai", "Tucson", 2024, "34 ABC 105",
                CarCategory.SUV, Transmission.OTOMATIK, FuelType.BENZIN, 2800, 10000));

        Car bmw = new Car("BMW", "520i", 2024, "34 ABC 106",
                CarCategory.LUKS, Transmission.OTOMATIK, FuelType.BENZIN, 4500, 8000);
        bmw.setStatus(CarStatus.BAKIMDA);
        carRepository.save(bmw);
    }
}