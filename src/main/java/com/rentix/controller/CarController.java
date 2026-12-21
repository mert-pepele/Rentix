package com.rentix.controller;

import com.rentix.service.CarService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class CarController {

    private final CarService carService;

    public CarController(CarService carService) {
        this.carService = carService;
    }

    @GetMapping("/araclar")
    public String list(Model model) {
        model.addAttribute("cars", carService.findAll());
        return "cars/list";
    }
}