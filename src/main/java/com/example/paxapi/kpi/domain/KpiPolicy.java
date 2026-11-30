package com.example.paxapi.kpi.domain;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonGetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "kpi_policy")
@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KpiPolicy {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @JsonProperty("name")
  @Column(name = "name", length = 128, nullable = false)
  private String name;

  // Flags
  @JsonProperty("use_tpe_on")
  @Column(name = "use_tpe_on")
  private Boolean useTpeOn;

  @JsonProperty("use_geofence")
  @Column(name = "use_geofence")
  private Boolean useGeofence;

  @JsonProperty("use_battery")
  @Column(name = "use_battery")
  private Boolean useBattery;

  // Thresholds
  @JsonProperty("daily_x")
  @Column(name = "daily_x")
  private Integer dailyX;

  @JsonProperty("daily_fail_N")
  @JsonAlias("daily_fail_n")
  @Column(name = "daily_fail_n")
  private Integer dailyFailN;

  @JsonProperty("weekly_x")
  @Column(name = "weekly_x")
  private Integer weeklyX;

  @JsonProperty("weekly_fail_slots")
  @JsonAlias("weekly_fail_n")
  @Column(name = "weekly_fail_n")
  private Integer weeklyFailSlots;

  @JsonProperty("weekly_fail_days")
  @Column(name = "weekly_fail_days")
  private Integer weeklyFailDays;

  @JsonProperty("battery_min_pct")
  @Column(name = "battery_min_pct")
  private Integer batteryMinPct;

  @JsonProperty("status")
  @Column(name = "status", length = 32)
  private String status;

  @Getter(AccessLevel.NONE)
  @Setter(AccessLevel.NONE)
  @Column(name = "slot_hours_json", length = 2048)
  private String slotHoursJson;

  @JsonGetter("slot_hours_json")
  public List<Integer> getSlotHoursJson() {
    return parseSlotHours(slotHoursJson);
  }

  @JsonSetter("slot_hours_json")
  public void setSlotHoursJson(Object value) {
    this.slotHoursJson = normalizeSlotHours(value);
  }

  private static List<Integer> parseSlotHours(String raw) {
    if (raw == null || raw.isBlank()) return List.of();
    String s = raw.trim();
    if (s.startsWith("[") && s.endsWith("]")) {
      s = s.substring(1, s.length() - 1).trim();
    }
    if (s.isBlank()) return List.of();
    String[] parts = s.split(",");
    List<Integer> out = new ArrayList<>(parts.length);
    for (String p : parts) {
      try {
        out.add(Integer.parseInt(p.trim()));
      } catch (NumberFormatException ignored) {
      }
    }
    return out;
  }

  private static String normalizeSlotHours(Object value) {
    if (value == null) return null;
    if (value instanceof String s) {
      return s;
    }
    if (value instanceof List<?> list) {
      return listToJson(list);
    }
    if (value.getClass().isArray()) {
      int len = java.lang.reflect.Array.getLength(value);
      List<Object> list = new ArrayList<>(len);
      for (int i = 0; i < len; i++) {
        list.add(java.lang.reflect.Array.get(value, i));
      }
      return listToJson(list);
    }
    return String.valueOf(value);
  }

  private static String listToJson(List<?> list) {
    StringBuilder sb = new StringBuilder();
    sb.append("[");
    boolean first = true;
    for (Object o : list) {
      if (!first) sb.append(",");
      first = false;
      sb.append(String.valueOf(o).trim());
    }
    sb.append("]");
    return sb.toString();
  }
}
