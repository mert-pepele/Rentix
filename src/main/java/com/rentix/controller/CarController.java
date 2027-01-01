package com.rentix.controller;

import com.rentix.dto.CarSearchCriteria;
import com.rentix.model.Car;
import com.rentix.model.CarCategory;
import com.rentix.model.FuelType;
import com.rentix.model.Transmission;
import com.rentix.service.CarService;
import com.rentix.service.PriceCalculator;
import com.rentix.service.ReservationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

@Controller
public class CarController {

    private final CarService carService;
    private final PriceCalculator priceCalculator;
    private final ReservationService reservationService;

    public CarController(CarService carService, PriceCalculator priceCalculator,
                         ReservationService reservationService) {
        this.carService = carService;
        this.priceCalculator = priceCalculator;
        this.reservationService = reservationService;
    }

    @GetMapping("/araclar")
    public String list(@ModelAttribute("criteria") CarSearchCriteria criteria, Model model) {
        try {
            model.addAttribute("cars", carService.search(criteria));
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("cars", List.of());
        }

        model.addAttribute("categories", CarCategory.values());
        model.addAttribute("transmissions", Transmission.values());
        model.addAttribute("fuelTypes", FuelType.values());
        return "cars/list";
    }

    @GetMapping("/araclar/{id}")
    public String detail(@PathVariable("id") Long id,
                         @RequestParam(value = "startDate", required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                         @RequestParam(value = "endDate", required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                         @RequestParam(value = "fullInsurance", defaultValue = "false") boolean fullInsurance,
                         @RequestParam(value = "childSeat", defaultValue = "false") boolean childSeat,
                         Model model) {
        Car car = carService.findById(id);
        model.addAttribute("car", car);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("fullInsurance", fullInsurance);
        model.addAttribute("childSeat", childSeat);
        model.addAttribute("busyReservations", reservationService.findActiveByCar(id));

        if (startDate != null && startDate.isBefore(LocalDate.now())) {
            model.addAttribute("error", "Geçmiş bir tarih için rezervasyon yapılamaz.");
        } else if (startDate != null || endDate != null) {
            try {
                model.addAttribute("price", priceCalculator.calculate(
                        car.getDailyPrice(), startDate, endDate, fullInsurance, childSeat));
            } catch (IllegalArgumentException e) {
                model.addAttribute("error", e.getMessage());
            }
        }

        return "cars/detail";
    }
}