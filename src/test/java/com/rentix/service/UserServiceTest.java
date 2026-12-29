package com.rentix.service;

import com.rentix.dto.RegisterForm;
import com.rentix.model.Role;
import com.rentix.model.User;
import com.rentix.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 29);

    private UserRepository userRepository;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        userService = new UserService(userRepository, passwordEncoder);

        when(passwordEncoder.encode(any())).thenReturn("sifreli");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private RegisterForm validForm() {
        RegisterForm form = new RegisterForm();
        form.setUsername("ali");
        form.setPassword("sifre123");
        form.setPasswordConfirm("sifre123");
        form.setFullName("Ali Yılmaz");
        form.setEmail("ali@ornek.com");
        form.setBirthDate(TODAY.minusYears(25));
        form.setLicenseDate(TODAY.minusYears(5));
        return form;
    }

    @Test
    void shouldRegisterCustomerWithEncodedPassword() {
        User user = userService.register(validForm(), TODAY);

        assertEquals("ali", user.getUsername());
        assertEquals("sifreli", user.getPassword());
        assertEquals(Role.MUSTERI, user.getRole());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void shouldAcceptCustomerWhoTurns21Today() {
        RegisterForm form = validForm();
        form.setBirthDate(TODAY.minusYears(21));

        User user = userService.register(form, TODAY);

        assertEquals(Role.MUSTERI, user.getRole());
    }

    @Test
    void shouldRejectCustomerOneDayBefore21stBirthday() {
        RegisterForm form = validForm();
        form.setBirthDate(TODAY.minusYears(21).plusDays(1));

        assertThrows(IllegalArgumentException.class, () -> userService.register(form, TODAY));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectLicenseYoungerThanTwoYears() {
        RegisterForm form = validForm();
        form.setLicenseDate(TODAY.minusYears(2).plusDays(1));

        assertThrows(IllegalArgumentException.class, () -> userService.register(form, TODAY));
    }

    @Test
    void shouldRejectTakenUsername() {
        when(userRepository.existsByUsername("ali")).thenReturn(true);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> userService.register(validForm(), TODAY));

        assertEquals("Bu kullanıcı adı zaten alınmış.", exception.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectShortPassword() {
        RegisterForm form = validForm();
        form.setPassword("12345");
        form.setPasswordConfirm("12345");

        assertThrows(IllegalArgumentException.class, () -> userService.register(form, TODAY));
    }

    @Test
    void shouldRejectPasswordMismatch() {
        RegisterForm form = validForm();
        form.setPasswordConfirm("baska123");

        assertThrows(IllegalArgumentException.class, () -> userService.register(form, TODAY));
    }

    @Test
    void shouldNotAllowAdminToChangeOwnRole() {
        User admin = new User("admin", "x", "Admin", "a@r.com",
                LocalDate.of(1990, 1, 1), LocalDate.of(2010, 1, 1), Role.ADMIN);
        admin.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(IllegalArgumentException.class, () -> userService.changeRole(1L, Role.MUSTERI, "admin"));
        assertEquals(Role.ADMIN, admin.getRole());
    }

    @Test
    void shouldToggleOtherUsersActiveStatus() {
        User customer = new User("musteri", "x", "Müşteri", "m@r.com",
                LocalDate.of(2000, 1, 1), LocalDate.of(2020, 1, 1), Role.MUSTERI);
        customer.setId(3L);
        when(userRepository.findById(3L)).thenReturn(Optional.of(customer));

        User result = userService.toggleActive(3L, "admin");

        assertFalse(result.isActive());
    }

    @Test
    void shouldRejectBlankFullNameOnProfileUpdate() {
        assertThrows(IllegalArgumentException.class, () -> userService.updateProfile("ali", "   ", null));
    }
}