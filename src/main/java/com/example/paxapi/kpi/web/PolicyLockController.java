package com.example.paxapi.kpi.web;

import com.example.paxapi.kpi.domain.KpiPolicyWeekLock;
import com.example.paxapi.kpi.repo.KpiPolicyWeekLockRepo;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.Map;

@RestController
@RequestMapping("/api/locks")
@RequiredArgsConstructor
public class PolicyLockController {

  private final KpiPolicyWeekLockRepo repo;

  @PostMapping("/{policyId}/lock")
  public ResponseEntity<Map<String, Object>> lock(@PathVariable Long policyId, @RequestBody LockReq req) {
    if (req == null || req.weekStart == null) {
      return ResponseEntity.badRequest().body(Map.of("message", "week_start is required"));
    }
    LocalDate weekStart = req.weekStart;
    WeekFields wf = WeekFields.ISO;
    int weekNumber = weekStart.get(wf.weekOfWeekBasedYear());
    int weekYear = weekStart.get(wf.weekBasedYear());

    KpiPolicyWeekLock lock = repo.findById(weekStart)
        .map(existing -> {
          existing.setPolicyId(policyId);
          existing.setWeekNumber(weekNumber);
          existing.setWeekYear(weekYear);
          return existing;
        })
        .orElseGet(() -> KpiPolicyWeekLock.builder()
            .weekStart(weekStart)
            .policyId(policyId)
            .weekNumber(weekNumber)
            .weekYear(weekYear)
            .build());

    KpiPolicyWeekLock saved = repo.save(lock);
    Map<String, Object> body = new java.util.LinkedHashMap<>();
    body.put("week_start", saved.getWeekStart());
    body.put("policy_id", saved.getPolicyId());
    body.put("week_number", saved.getWeekNumber());
    body.put("week_year", saved.getWeekYear());
    body.put("locked_at", saved.getLockedAt());
    return ResponseEntity.ok(body);
  }

  public static class LockReq {
    @JsonProperty("week_start")
    public LocalDate weekStart;
  }
}
