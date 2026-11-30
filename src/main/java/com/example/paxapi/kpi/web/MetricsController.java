package com.example.paxapi.kpi.web;

import com.example.paxapi.kpi.read.KpiReadDao;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/metrics/metrics")
@RequiredArgsConstructor
public class MetricsController {

  private final KpiReadDao kpiReadDao;

  @GetMapping("/summary/latest")
  public Map<String, Object> latest(@RequestParam(required = false) Long policyId) {
    LocalDate yesterday = LocalDate.now().minusDays(1);
    LocalDate weekStart = LocalDate.now().with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));

    KpiReadDao.Counts daily = kpiReadDao.dailyCounts(yesterday, null, "all");
    KpiReadDao.Counts weekly = kpiReadDao.weeklyCounts(weekStart, null, "all");

    double dailyPct = daily.total > 0 ? (daily.available * 100.0) / daily.total : 0.0;
    double weeklyPct = weekly.total > 0 ? (weekly.available * 100.0) / weekly.total : 0.0;

    return Map.of(
        "data", Map.of(
            "tpe_day_total", daily.total,
            "tpe_day_ok", daily.available,
            "daily_available_pct", dailyPct,
            "tpe_week_total", weekly.total,
            "weekly_available_pct", weeklyPct
        )
    );
  }
}
