package com.rentix.controller;

import com.rentix.model.Reservation;
import com.rentix.service.ReservationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;

@Controller
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping("/rezervasyon")
    public String create(@RequestParam("carId") Long carId,
                         @RequestParam(value = "startDate", required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                         @RequestParam(value = "endDate", required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                         @RequestParam(value = "fullInsurance", defaultValue = "false") boolean fullInsurance,
                         @RequestParam(value = "childSeat", defaultValue = "false") boolean childSeat,
                         Principal principal,
                         RedirectAttributes redirectAttributes) {
        try {
            Reservation reservation = reservationService.create(principal.getName(), carId, startDate, endDate,
                    fullInsurance, childSeat, LocalDate.now());
            redirectAttributes.addFlashAttribute("reservationSuccess",
                    "Rezervasyon oluşturuldu. Rezervasyon no: " + reservation.getId());
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("reservationError", e.getMessage());
            redirectAttributes.addAttribute("startDate", startDate == null ? "" : startDate.toString());
            redirectAttributes.addAttribute("endDate", endDate == null ? "" : endDate.toString());
            redirectAttributes.addAttribute("fullInsurance", fullInsurance);
            redirectAttributes.addAttribute("childSeat", childSeat);
        }
        return "redirect:/araclar/" + carId;
    }
}