package com.example.paxapi.kpi.read;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Repository;

import java.math.BigInteger;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Repository
public class KpiReadDaoImpl implements KpiReadDao {

  @PersistenceContext
  private EntityManager em;

  @Override
  public Page<DailyRow> daily(LocalDate date, String search, String status, Pageable pageable) {
    LocalDate d = (date == null ? LocalDate.now() : date);
    Where where = dailyWhere(d, search, status);

    String baseSelect = """
        SELECT date,
               terminal_sn,
               merchant,
               ok_count,
               fail_count,
               checks,
               decision,
               score,
               tpe_on_ok,
               geofence_ok,
               battery_ok
        FROM vw_tpe_daily_kpi
        """ + where.sql + """
        ORDER BY terminal_sn
        """;

    Query q = applyParams(em.createNativeQuery(baseSelect), where.params)
        .setFirstResult((int) pageable.getOffset())
        .setMaxResults(pageable.getPageSize());

    @SuppressWarnings("unchecked")
    List<Object[]> rows = q.getResultList();

    List<DailyRow> content = new ArrayList<>(rows.size());
    for (Object[] r : rows) {
      DailyRow dto = new DailyRow(
          ((Date) r[0]).toLocalDate(),
          (String) r[1],
          (String) r[2],
          toInt(r[3]), toInt(r[4]), toInt(r[5]),
          toInt(r[6]), toInt(r[7]),
          toBool(r[8]), toBool(r[9]), toBool(r[10])
      );
      content.add(dto);
    }

    Number total = (Number) applyParams(
        em.createNativeQuery("SELECT COUNT(*) FROM vw_tpe_daily_kpi " + where.sql),
        where.params
    ).getSingleResult();

    return new PageImpl<>(content, pageable, total.longValue());
  }

  @Override
  public Page<WeeklyRow> weekly(LocalDate weekStart, String search, String status, String sortBy, String order, Pageable pageable) {
    // par defaut, semaine du jour courant (lundi ISO, comme les verrous et WEEKDAY() MySQL)
    LocalDate ws = (weekStart == null)
        ? LocalDate.now().with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        : weekStart;

    Where where = weeklyWhere(ws, search, status);
    String orderCol = resolveWeeklyOrder(sortBy);
    String orderDir = "desc".equalsIgnoreCase(order) ? "DESC" : "ASC";

    String baseSelect = """
        SELECT week_start,
               terminal_sn,
               merchant,
               days_ok,
               days_fail,
               decision,
               score
        FROM vw_tpe_weekly_kpi
        """ + where.sql + """
        ORDER BY """ + orderCol + " " + orderDir + ", terminal_sn ASC";

    Query q = applyParams(em.createNativeQuery(baseSelect), where.params)
        .setFirstResult((int) pageable.getOffset())
        .setMaxResults(pageable.getPageSize());

    @SuppressWarnings("unchecked")
    List<Object[]> rows = q.getResultList();

    List<WeeklyRow> content = new ArrayList<>(rows.size());
    for (Object[] r : rows) {
      WeeklyRow dto = new WeeklyRow(
          ((Date) r[0]).toLocalDate(),
          (String) r[1],
          (String) r[2],
          toInt(r[3]), toInt(r[4]), toInt(r[5]), toInt(r[6])
      );
      content.add(dto);
    }

    Number total = (Number) applyParams(
        em.createNativeQuery("SELECT COUNT(*) FROM vw_tpe_weekly_kpi " + where.sql),
        where.params
    ).getSingleResult();

    return new PageImpl<>(content, pageable, total.longValue());
  }

  @Override
  public Counts dailyCounts(LocalDate date, String search, String status) {
    LocalDate d = (date == null ? LocalDate.now() : date);
    Where where = dailyWhere(d, search, status);
    long total = ((Number) applyParams(
        em.createNativeQuery("SELECT COUNT(*) FROM vw_tpe_daily_kpi " + where.sql),
        where.params
    ).getSingleResult()).longValue();

    String st = normalizeStatus(status);
    if ("available".equals(st)) {
      return new Counts(total, total, 0);
    }
    if ("unavailable".equals(st)) {
      return new Counts(total, 0, total);
    }

    long available = ((Number) applyParams(
        em.createNativeQuery("SELECT COUNT(*) FROM vw_tpe_daily_kpi " + where.sql + " AND decision = 1"),
        where.params
    ).getSingleResult()).longValue();
    long unavailable = ((Number) applyParams(
        em.createNativeQuery("SELECT COUNT(*) FROM vw_tpe_daily_kpi " + where.sql + " AND decision = 0"),
        where.params
    ).getSingleResult()).longValue();
    return new Counts(total, available, unavailable);
  }

  @Override
  public Counts weeklyCounts(LocalDate weekStart, String search, String status) {
    LocalDate ws = (weekStart == null)
        ? LocalDate.now().with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        : weekStart;
    Where where = weeklyWhere(ws, search, status);
    long total = ((Number) applyParams(
        em.createNativeQuery("SELECT COUNT(*) FROM vw_tpe_weekly_kpi " + where.sql),
        where.params
    ).getSingleResult()).longValue();

    String st = normalizeStatus(status);
    if ("available".equals(st)) {
      return new Counts(total, total, 0);
    }
    if ("unavailable".equals(st)) {
      return new Counts(total, 0, total);
    }

    long available = ((Number) applyParams(
        em.createNativeQuery("SELECT COUNT(*) FROM vw_tpe_weekly_kpi " + where.sql + " AND decision = 1"),
        where.params
    ).getSingleResult()).longValue();
    long unavailable = ((Number) applyParams(
        em.createNativeQuery("SELECT COUNT(*) FROM vw_tpe_weekly_kpi " + where.sql + " AND decision = 0"),
        where.params
    ).getSingleResult()).longValue();
    return new Counts(total, available, unavailable);
  }

  private static class Where {
    String sql;
    Map<String, Object> params = new HashMap<>();
  }

  private Where dailyWhere(LocalDate date, String search, String status) {
    Where w = new Where();
    StringBuilder sb = new StringBuilder("WHERE date = :d");
    w.params.put("d", Date.valueOf(date));
    appendSearch(sb, w.params, search);
    appendStatus(sb, w.params, status);
    w.sql = sb.toString();
    return w;
  }

  private Where weeklyWhere(LocalDate weekStart, String search, String status) {
    Where w = new Where();
    StringBuilder sb = new StringBuilder("WHERE week_start = :ws");
    w.params.put("ws", Date.valueOf(weekStart));
    appendSearch(sb, w.params, search);
    appendStatus(sb, w.params, status);
    w.sql = sb.toString();
    return w;
  }

  private void appendSearch(StringBuilder sb, Map<String, Object> params, String search) {
    if (search == null || search.isBlank()) return;
    sb.append(" AND (LOWER(terminal_sn) LIKE :q OR LOWER(merchant) LIKE :q)");
    params.put("q", "%" + search.toLowerCase(Locale.ROOT) + "%");
  }

  private void appendStatus(StringBuilder sb, Map<String, Object> params, String status) {
    String st = normalizeStatus(status);
    if ("available".equals(st)) {
      sb.append(" AND decision = 1");
    } else if ("unavailable".equals(st)) {
      sb.append(" AND decision = 0");
    }
  }

  private static String normalizeStatus(String status) {
    if (status == null) return null;
    String s = status.trim().toLowerCase(Locale.ROOT);
    if (s.isBlank() || "all".equals(s)) return null;
    if ("available".equals(s)) return "available";
    if ("unavailable".equals(s)) return "unavailable";
    return null;
  }

  private static String resolveWeeklyOrder(String sortBy) {
    if (sortBy == null || sortBy.isBlank()) return "terminal_sn";
    return switch (sortBy.trim().toLowerCase(Locale.ROOT)) {
      case "days_fail" -> "days_fail";
      case "days_ok" -> "days_ok";
      case "slots_fail_total" -> "days_fail";
      case "slots_ok_total" -> "days_ok";
      case "score" -> "score";
      default -> "terminal_sn";
    };
  }

  private Query applyParams(Query q, Map<String, Object> params) {
    for (Map.Entry<String, Object> e : params.entrySet()) {
      q.setParameter(e.getKey(), e.getValue());
    }
    return q;
  }

  private static Integer toInt(Object o) {
    if (o == null) return null;
    if (o instanceof Integer) return (Integer) o;
    if (o instanceof Long) return ((Long) o).intValue();
    if (o instanceof BigInteger) return ((BigInteger) o).intValue();
    if (o instanceof Short) return ((Short) o).intValue();
    if (o instanceof Byte) return ((Byte) o).intValue();
    return Integer.valueOf(o.toString());
  }

  private static Boolean toBool(Object o) {
    if (o == null) return null;
    if (o instanceof Boolean) return (Boolean) o;
    if (o instanceof Number) return ((Number) o).intValue() != 0;
    return "1".equals(o.toString()) || "true".equalsIgnoreCase(o.toString());
  }
}
