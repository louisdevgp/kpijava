package com.example.paxapi.kpi.read;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface KpiReadDao {

  Page<DailyRow> daily(LocalDate date, String search, String status, Pageable pageable);

  Page<WeeklyRow> weekly(LocalDate weekStart, String search, String status, String sortBy, String order, Pageable pageable);

  Counts dailyCounts(LocalDate date, String search, String status);

  Counts weeklyCounts(LocalDate weekStart, String search, String status);

  public static class Counts {
    public long total;
    public long available;
    public long unavailable;

    public Counts(long total, long available, long unavailable) {
      this.total = total;
      this.available = available;
      this.unavailable = unavailable;
    }
  }

  /* === DTOs === */
  public static class DailyRow {
    public LocalDate date;
    public String terminalSn;
    public String merchant;
    public Integer okCount;
    public Integer failCount;
    public Integer checks;
    public Integer decision; // 1=OK,0=KO
    public Integer score;    // 0..100
    public Boolean tpeOnOk;
    public Boolean geofenceOk;
    public Boolean batteryOk;

    public DailyRow(LocalDate date, String terminalSn, String merchant,
                    Integer okCount, Integer failCount, Integer checks,
                    Integer decision, Integer score,
                    Boolean tpeOnOk, Boolean geofenceOk, Boolean batteryOk) {
      this.date = date;
      this.terminalSn = terminalSn;
      this.merchant = merchant;
      this.okCount = okCount;
      this.failCount = failCount;
      this.checks = checks;
      this.decision = decision;
      this.score = score;
      this.tpeOnOk = tpeOnOk;
      this.geofenceOk = geofenceOk;
      this.batteryOk = batteryOk;
    }
  }

  public static class WeeklyRow {
    public LocalDate weekStart;
    public String terminalSn;
    public String merchant;
    public Integer daysOk;
    public Integer daysFail;
    public Integer decision; // 1=OK,0=KO
    public Integer score;    // 0..100

    public WeeklyRow(LocalDate weekStart, String terminalSn, String merchant,
                     Integer daysOk, Integer daysFail, Integer decision, Integer score) {
      this.weekStart = weekStart;
      this.terminalSn = terminalSn;
      this.merchant = merchant;
      this.daysOk = daysOk;
      this.daysFail = daysFail;
      this.decision = decision;
      this.score = score;
    }
  }
}
