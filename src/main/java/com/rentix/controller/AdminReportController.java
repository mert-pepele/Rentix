package com.rentix.controller;

import com.rentix.service.ReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminReportController {

    private final ReportService reportService;

    public AdminReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/admin/rapor")
    public String report(Model model) {
        model.addAttribute("summary", reportService.createSummary());
        return "admin/report";
    }
}