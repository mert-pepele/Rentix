package com.rentix.controller;

import com.rentix.dto.CarSearchCriteria;
import com.rentix.model.CarCategory;
import com.rentix.model.FuelType;
import com.rentix.model.Transmission;
import com.rentix.service.CarService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@Controller
public class CarController {

    private final CarService carService;

    public CarController(CarService carService) {
        this.carService = carService;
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
}