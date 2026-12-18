package com.rentix.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PanelController {

    @GetMapping("/panel")
    public String panel() {
        return "panel";
    }

    @GetMapping("/admin")
    public String adminPanel() {
        return "admin/panel";
    }

    @GetMapping("/personel")
    public String personelPanel() {
        return "personel/panel";
    }

    @GetMapping("/musteri")
    public String musteriPanel() {
        return "musteri/panel";
    }
}