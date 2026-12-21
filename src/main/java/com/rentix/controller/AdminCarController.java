package com.rentix.controller;

import com.rentix.model.Car;
import com.rentix.model.CarCategory;
import com.rentix.model.CarStatus;
import com.rentix.model.FuelType;
import com.rentix.model.Transmission;
import com.rentix.service.CarService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/cars")
public class AdminCarController {

    private final CarService carService;

    public AdminCarController(CarService carService) {
        this.carService = carService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("cars", carService.findAll());
        return "admin/cars/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("car", new Car());
        addOptions(model);
        return "admin/cars/form";
    }

    @PostMapping
    public String create(@ModelAttribute("car") Car car, BindingResult bindingResult,
                         Model model, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("error", "Lütfen tüm alanları doğru doldurun.");
            addOptions(model);
            return "admin/cars/form";
        }

        try {
            carService.create(car);
            redirectAttributes.addFlashAttribute("success", "Araç eklendi.");
            return "redirect:/admin/cars";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            addOptions(model);
            return "admin/cars/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable("id") Long id, Model model) {
        model.addAttribute("car", carService.findById(id));
        addOptions(model);
        return "admin/cars/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable("id") Long id, @ModelAttribute("car") Car car,
                         BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
        car.setId(id);

        if (bindingResult.hasErrors()) {
            model.addAttribute("error", "Lütfen tüm alanları doğru doldurun.");
            addOptions(model);
            return "admin/cars/form";
        }

        try {
            carService.update(id, car);
            redirectAttributes.addFlashAttribute("success", "Araç güncellendi.");
            return "redirect:/admin/cars";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            addOptions(model);
            return "admin/cars/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            carService.delete(id);
            redirectAttributes.addFlashAttribute("success", "Araç silindi.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/cars";
    }

    private void addOptions(Model model) {
        model.addAttribute("categories", CarCategory.values());
        model.addAttribute("transmissions", Transmission.values());
        model.addAttribute("fuelTypes", FuelType.values());
        model.addAttribute("statuses", CarStatus.values());
    }
}