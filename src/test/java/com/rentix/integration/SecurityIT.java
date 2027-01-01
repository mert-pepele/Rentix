package com.rentix.integration;

import com.rentix.model.User;
import com.rentix.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    void anonymousUserCanSeeCarList() throws Exception {
        mockMvc.perform(get("/araclar"))
                .andExpect(status().isOk());
    }

    @Test
    void anonymousUserIsRedirectedToLoginForPanel() throws Exception {
        mockMvc.perform(get("/panel"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void adminCanLoginWithCorrectPassword() throws Exception {
        mockMvc.perform(formLogin().user("admin").password("admin123"))
                .andExpect(authenticated().withRoles("ADMIN"))
                .andExpect(redirectedUrl("/panel"));
    }

    @Test
    void loginFailsWithWrongPassword() throws Exception {
        mockMvc.perform(formLogin().user("admin").password("yanlis"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void frozenUserCannotLogin() throws Exception {
        User customer = userRepository.findByUsername("musteri").orElseThrow();
        customer.setActive(false);
        userRepository.save(customer);

        mockMvc.perform(formLogin().user("musteri").password("musteri123"))
                .andExpect(unauthenticated());
    }

    @Test
    @WithMockUser(roles = "MUSTERI")
    void customerCannotOpenAdminPages() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "MUSTERI")
    void customerCannotOpenStaffPanel() throws Exception {
        mockMvc.perform(get("/personel"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PERSONEL")
    void staffCannotManageCars() throws Exception {
        mockMvc.perform(get("/admin/cars"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PERSONEL")
    void staffCanOpenStaffPanel() throws Exception {
        mockMvc.perform(get("/personel"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanOpenStaffPanel() throws Exception {
        mockMvc.perform(get("/personel"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanOpenReport() throws Exception {
        mockMvc.perform(get("/admin/rapor"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminCannotMakeReservation() throws Exception {
        mockMvc.perform(post("/rezervasyon").with(csrf()).param("carId", "1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "musteri", roles = "MUSTERI")
    void requestWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/rezervasyon").param("carId", "1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousUserCannotOpenH2Console() throws Exception {
        mockMvc.perform(get("/h2-console"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(roles = "MUSTERI")
    void customerCannotOpenH2Console() throws Exception {
        mockMvc.perform(get("/h2-console"))
                .andExpect(status().isForbidden());
    }
}