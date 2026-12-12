// E13: mapping paths without a leading slash, several paths on one method, and the path given as a named attribute.
package edgecases.e13;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
class ReportController {

    @GetMapping("reports")
    public String listReports() {
        return "reports/list";
    }

    @GetMapping({"/reports/daily", "/reports/today"})
    public String dailyReport() {
        return "reports/daily";
    }

    @PostMapping(path = "/reports/export", produces = "text/csv")
    public String exportReports() {
        return "";
    }
}
