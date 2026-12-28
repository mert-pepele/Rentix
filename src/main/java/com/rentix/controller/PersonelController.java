package com.rentix.controller;

import com.rentix.model.Reservation;
import com.rentix.service.DeliveryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/personel")
public class PersonelController {

    private final DeliveryService deliveryService;

    public PersonelController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @GetMapping
    public String panel(Model model) {
        model.addAttribute("pickups", deliveryService.findWaitingForPickup());
        model.addAttribute("returns", deliveryService.findWaitingForReturn());
        model.addAttribute("today", LocalDate.now());
        return "personel/panel";
    }

    @PostMapping("/teslim/{id}")
    public String pickup(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            Reservation reservation = deliveryService.pickup(id, LocalDate.now());
            redirectAttributes.addFlashAttribute("success",
                    "Araç teslim edildi. Rezervasyon no: " + reservation.getId());
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/personel";
    }

    @PostMapping("/iade/{id}")
    public String returnCar(@PathVariable("id") Long id,
                            @RequestParam("returnMileage") int returnMileage,
                            RedirectAttributes redirectAttributes) {
        try {
            Reservation reservation = deliveryService.returnCar(id, returnMileage, LocalDate.now());
            String message = "Araç iade alındı. Rezervasyon no: " + reservation.getId();
            if (reservation.getLateFee() > 0) {
                message += ". Geç teslim cezası: " + reservation.getLateFee() + " TL";
            }
            redirectAttributes.addFlashAttribute("success", message);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/personel";
    }
}