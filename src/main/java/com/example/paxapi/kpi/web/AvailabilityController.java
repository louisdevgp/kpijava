package com.example.paxapi.kpi.web;

import com.example.paxapi.kpi.read.KpiReadDao;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/availability")
@RequiredArgsConstructor
public class AvailabilityController {

  private final KpiReadDao kpiReadDao;

  @GetMapping("/daily")
  public Map<String, Object> daily(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @RequestParam(required = false) Long policyId,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "200") int pageSize,
      @RequestParam(required = false) String search,
      @RequestParam(defaultValue = "all") String status
  ) {
    int p = Math.max(0, page - 1);
    int size = Math.max(1, Math.min(pageSize, 2000));
    Page<KpiReadDao.DailyRow> res = kpiReadDao.daily(date, search, status, PageRequest.of(p, size));
    KpiReadDao.Counts counts = kpiReadDao.dailyCounts(date, search, status);

    return Map.of(
        "data", mapDailyRows(res.getContent()),
        "meta", Map.of(
            "total", res.getTotalElements(),
            "page", page,
            "pageSize", size,
            "available_count", counts.available,
            "unavailable_count", counts.unavailable
        ),
        "summary", Map.of(
            "available_count", counts.available,
            "unavailable_count", counts.unavailable
        )
    );
  }

  @PostMapping("/daily/compute")
  public Map<String, Object> computeDaily(@RequestBody(required = false) Map<String, Object> body) {
    return Map.of(
        "ok", true,
        "executed", false,
        "message", "Compute not configured yet"
    );
  }

  @GetMapping("/weekly")
  public Map<String, Object> weekly(
      @RequestParam(name = "week_start", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
      @RequestParam(required = false) Long policyId,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "100") int pageSize,
      @RequestParam(required = false) String search,
      @RequestParam(defaultValue = "all") String status,
      @RequestParam(required = false) String sortBy,
      @RequestParam(defaultValue = "desc") String order
  ) {
    int p = Math.max(0, page - 1);
    int size = Math.max(1, Math.min(pageSize, 2000));
    Page<KpiReadDao.WeeklyRow> res = kpiReadDao.weekly(weekStart, search, status, sortBy, order, PageRequest.of(p, size));
    KpiReadDao.Counts counts = kpiReadDao.weeklyCounts(weekStart, search, status);

    return Map.of(
        "data", mapWeeklyRows(res.getContent()),
        "meta", Map.of(
            "total", res.getTotalElements(),
            "page", page,
            "pageSize", size,
            "available_count", counts.available,
            "unavailable_count", counts.unavailable
        )
    );
  }

  @PostMapping("/weekly/compute")
  public Map<String, Object> computeWeekly(@RequestBody(required = false) Map<String, Object> body) {
    return Map.of(
        "ok", true,
        "executed", false,
        "message", "Compute not configured yet"
    );
  }

  private List<Map<String, Object>> mapDailyRows(List<KpiReadDao.DailyRow> rows) {
    List<Map<String, Object>> out = new ArrayList<>(rows.size());
    for (KpiReadDao.DailyRow r : rows) {
      boolean dayOk = r.decision != null && r.decision == 1;
      List<String> reasons = buildReasons(r, dayOk);
      Map<String, Object> row = new java.util.LinkedHashMap<>();
      row.put("date", r.date != null ? r.date.toString() : "");
      row.put("terminal_sn", r.terminalSn);
      row.put("merchant", r.merchant);
      row.put("slot_ok_count", r.okCount);
      row.put("slot_fail_count", r.failCount);
      row.put("checks", r.checks);
      row.put("day_ok", dayOk);
      row.put("score", r.score);
      row.put("failed_slots", List.of());
      row.put("failed_reasons", reasons);
      out.add(row);
    }
    return out;
  }

  private List<Map<String, Object>> mapWeeklyRows(List<KpiReadDao.WeeklyRow> rows) {
    List<Map<String, Object>> out = new ArrayList<>(rows.size());
    for (KpiReadDao.WeeklyRow r : rows) {
      Map<String, Object> row = new java.util.LinkedHashMap<>();
      row.put("week_start", r.weekStart != null ? r.weekStart.toString() : "");
      row.put("terminal_sn", r.terminalSn);
      row.put("merchant", r.merchant);
      row.put("days_ok", r.daysOk);
      row.put("days_fail", r.daysFail);
      row.put("decision", r.decision);
      row.put("score", r.score);
      row.put("slots_ok_total", r.daysOk);
      row.put("slots_fail_total", r.daysFail);
      out.add(row);
    }
    return out;
  }

  private List<String> buildReasons(KpiReadDao.DailyRow r, boolean dayOk) {
    List<String> out = new ArrayList<>();
    if (Boolean.FALSE.equals(r.tpeOnOk)) out.add("STATUS_INACTIVE");
    if (Boolean.FALSE.equals(r.geofenceOk)) out.add("GEOFENCE_OUT");
    if (Boolean.FALSE.equals(r.batteryOk)) out.add("BATTERY_LOW");
    if (!dayOk && out.isEmpty()) out.add("NO_DATA");
    return out;
  }
}
