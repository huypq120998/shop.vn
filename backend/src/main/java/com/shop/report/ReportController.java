package com.shop.report;

import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportController {

    public record Dashboard(ReportRepository.Summary summary, List<ReportRepository.DailyRevenue> dailyRevenue,
                            List<ReportRepository.StatusCount> ordersByStatus,
                            List<ReportRepository.TopProduct> topProducts, List<ReportRepository.LowStock> lowStock) {}

    private final ReportRepository reports;

    public ReportController(ReportRepository reports) {
        this.reports = reports;
    }

    @GetMapping("/api/admin/dashboard")
    @Transactional(readOnly = true)
    public Dashboard dashboard() {
        return new Dashboard(reports.summary(), reports.dailyRevenue(30), reports.ordersByStatus(),
                reports.topProducts(), reports.lowStock());
    }
}
