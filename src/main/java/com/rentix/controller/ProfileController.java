package com.rentix.controller;

import com.rentix.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profil")
    public String profile(Principal principal, Model model) {
        model.addAttribute("user", userService.findByUsername(principal.getName()));
        return "profile";
    }

    @PostMapping("/profil")
    public String updateProfile(Principal principal,
                                @RequestParam("fullName") String fullName,
                                @RequestParam(value = "email", required = false) String email,
                                RedirectAttributes redirectAttributes) {
        try {
            userService.updateProfile(principal.getName(), fullName, email);
            redirectAttributes.addFlashAttribute("success", "Profil güncellendi.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/profil";
    }
}