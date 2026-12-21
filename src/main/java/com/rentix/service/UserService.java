package com.rentix.service;

import com.rentix.dto.RegisterForm;
import com.rentix.model.Role;
import com.rentix.model.User;
import com.rentix.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

@Service
public class UserService {

    public static final int MIN_AGE = 21;
    public static final int MIN_LICENSE_YEARS = 2;
    public static final int MIN_PASSWORD_LENGTH = 6;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User register(RegisterForm form, LocalDate today) {
        if (isBlank(form.getUsername()) || isBlank(form.getFullName())) {
            throw new IllegalArgumentException("Kullanıcı adı ve ad soyad boş olamaz.");
        }

        if (userRepository.existsByUsername(form.getUsername().trim())) {
            throw new IllegalArgumentException("Bu kullanıcı adı zaten alınmış.");
        }

        if (form.getPassword() == null || form.getPassword().length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Şifre en az " + MIN_PASSWORD_LENGTH + " karakter olmalı.");
        }

        if (!form.getPassword().equals(form.getPasswordConfirm())) {
            throw new IllegalArgumentException("Şifreler eşleşmiyor.");
        }

        if (form.getBirthDate() == null || form.getLicenseDate() == null) {
            throw new IllegalArgumentException("Doğum tarihi ve ehliyet tarihi zorunludur.");
        }

        if (calculateYears(form.getBirthDate(), today) < MIN_AGE) {
            throw new IllegalArgumentException("Araç kiralamak için en az " + MIN_AGE + " yaşında olmalısınız.");
        }

        if (calculateYears(form.getLicenseDate(), today) < MIN_LICENSE_YEARS) {
            throw new IllegalArgumentException("Ehliyetiniz en az " + MIN_LICENSE_YEARS + " yıllık olmalı.");
        }

        User user = new User(
                form.getUsername().trim(),
                passwordEncoder.encode(form.getPassword()),
                form.getFullName().trim(),
                form.getEmail(),
                form.getBirthDate(),
                form.getLicenseDate(),
                Role.MUSTERI
        );

        return userRepository.save(user);
    }

    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Kullanıcı bulunamadı: " + username));
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Kullanıcı bulunamadı: " + id));
    }

    public List<User> findAll() {
        return userRepository.findAll(Sort.by("id"));
    }

    public User updateProfile(String username, String fullName, String email) {
        if (isBlank(fullName)) {
            throw new IllegalArgumentException("Ad soyad boş olamaz.");
        }

        User user = findByUsername(username);
        user.setFullName(fullName.trim());
        user.setEmail(email);
        return userRepository.save(user);
    }

    public User changeRole(Long userId, Role newRole, String currentUsername) {
        User user = findById(userId);

        if (user.getUsername().equals(currentUsername)) {
            throw new IllegalArgumentException("Kendi rolünüzü değiştiremezsiniz.");
        }

        user.setRole(newRole);
        return userRepository.save(user);
    }

    public User toggleActive(Long userId, String currentUsername) {
        User user = findById(userId);

        if (user.getUsername().equals(currentUsername)) {
            throw new IllegalArgumentException("Kendi hesabınızı donduramazsınız.");
        }

        user.setActive(!user.isActive());
        return userRepository.save(user);
    }

    public int calculateYears(LocalDate from, LocalDate today) {
        return Period.between(from, today).getYears();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}