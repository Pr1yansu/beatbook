package in.beatbook.reports;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
class ReportController {

    private final TodayReport today;
    private final SalesReport sales;

    ReportController(TodayReport today, SalesReport sales) {
        this.today = today;
        this.sales = sales;
    }

    @GetMapping("/today")
    TodayReport.Today today() {
        return today.read();
    }

    @GetMapping("/sales")
    SalesReport.Sales sales(@RequestParam(defaultValue = "30") @Min(7) @Max(90) int days) {
        return sales.lastDays(days);
    }
}
