package com.example.paxapi.kpi.web;

import com.example.paxapi.kpi.read.KpiReadDao;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/export")
@RequiredArgsConstructor
public class ExportController {

  private final KpiReadDao kpiReadDao;

  @GetMapping("/daily/export")
  public ResponseEntity<byte[]> exportDaily(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @RequestParam(required = false) Long policyId,
      @RequestParam(required = false) String search,
      @RequestParam(required = false) String status
  ) {
    List<KpiReadDao.DailyRow> rows = fetchAllDaily(date, search, status);
    String csv = buildDailyCsv(rows);
    String file = "daily-" + (date != null ? date.toString() : "export") + ".csv";
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType("text/csv"))
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + file)
        .body(csv.getBytes(StandardCharsets.UTF_8));
  }

  @GetMapping("/weekly/export")
  public ResponseEntity<byte[]> exportWeekly(
      @RequestParam(name = "week_start", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
      @RequestParam(required = false) Long policyId,
      @RequestParam(required = false) String search,
      @RequestParam(required = false) String status
  ) {
    List<KpiReadDao.WeeklyRow> rows = fetchAllWeekly(weekStart, search, status);
    String csv = buildWeeklyCsv(rows);
    String file = "weekly-" + (weekStart != null ? weekStart.toString() : "export") + ".csv";
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType("text/csv"))
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + file)
        .body(csv.getBytes(StandardCharsets.UTF_8));
  }

  private List<KpiReadDao.DailyRow> fetchAllDaily(LocalDate date, String search, String status) {
    List<KpiReadDao.DailyRow> out = new ArrayList<>();
    int page = 0;
    int size = 1000;
    while (true) {
      Page<KpiReadDao.DailyRow> res = kpiReadDao.daily(date, search, status, PageRequest.of(page, size));
      out.addAll(res.getContent());
      if (!res.hasNext()) break;
      page++;
    }
    return out;
  }

  private List<KpiReadDao.WeeklyRow> fetchAllWeekly(LocalDate weekStart, String search, String status) {
    List<KpiReadDao.WeeklyRow> out = new ArrayList<>();
    int page = 0;
    int size = 1000;
    while (true) {
      Page<KpiReadDao.WeeklyRow> res = kpiReadDao.weekly(weekStart, search, status, null, null, PageRequest.of(page, size));
      out.addAll(res.getContent());
      if (!res.hasNext()) break;
      page++;
    }
    return out;
  }

  private String buildDailyCsv(List<KpiReadDao.DailyRow> rows) {
    StringBuilder sb = new StringBuilder();
    sb.append("date,terminal_sn,merchant,slot_ok_count,slot_fail_count,checks,decision,score\n");
    for (KpiReadDao.DailyRow r : rows) {
      sb.append(val(r.date))
          .append(",").append(val(r.terminalSn))
          .append(",").append(val(r.merchant))
          .append(",").append(val(r.okCount))
          .append(",").append(val(r.failCount))
          .append(",").append(val(r.checks))
          .append(",").append(val(r.decision))
          .append(",").append(val(r.score))
          .append("\n");
    }
    return sb.toString();
  }

  private String buildWeeklyCsv(List<KpiReadDao.WeeklyRow> rows) {
    StringBuilder sb = new StringBuilder();
    sb.append("week_start,terminal_sn,merchant,days_ok,days_fail,decision,score\n");
    for (KpiReadDao.WeeklyRow r : rows) {
      sb.append(val(r.weekStart))
          .append(",").append(val(r.terminalSn))
          .append(",").append(val(r.merchant))
          .append(",").append(val(r.daysOk))
          .append(",").append(val(r.daysFail))
          .append(",").append(val(r.decision))
          .append(",").append(val(r.score))
          .append("\n");
    }
    return sb.toString();
  }

  private String val(Object v) {
    return v == null ? "" : String.valueOf(v).replace(",", " ");
  }
}
