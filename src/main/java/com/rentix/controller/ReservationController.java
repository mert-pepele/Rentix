package com.rentix.controller;

import com.rentix.model.Reservation;
import com.rentix.service.ReservationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
            redirectAttributes.addFlashAttribute("success",
                    "Rezervasyon oluşturuldu. Rezervasyon no: " + reservation.getId());
            return "redirect:/rezervasyon/listem";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("reservationError", e.getMessage());
            redirectAttributes.addAttribute("startDate", startDate == null ? "" : startDate.toString());
            redirectAttributes.addAttribute("endDate", endDate == null ? "" : endDate.toString());
            redirectAttributes.addAttribute("fullInsurance", fullInsurance);
            redirectAttributes.addAttribute("childSeat", childSeat);
            return "redirect:/araclar/" + carId;
        }
    }

    @GetMapping("/rezervasyon/listem")
    public String myReservations(Principal principal, Model model) {
        model.addAttribute("reservations", reservationService.findByCustomer(principal.getName()));
        return "reservations/my";
    }

    @PostMapping("/rezervasyon/{id}/iptal")
    public String cancel(@PathVariable("id") Long id, Principal principal,
                         RedirectAttributes redirectAttributes) {
        try {
            Reservation reservation = reservationService.cancel(id, principal.getName(), LocalDate.now());
            redirectAttributes.addFlashAttribute("success",
                    "Rezervasyon iptal edildi. İade tutarı: " + reservation.getRefundAmount() + " TL");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/rezervasyon/listem";
    }
}