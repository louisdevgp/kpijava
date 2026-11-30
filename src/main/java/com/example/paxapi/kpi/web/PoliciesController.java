package com.example.paxapi.kpi.web;

import com.example.paxapi.kpi.domain.KpiPolicy;
import com.example.paxapi.kpi.service.KpiPolicyService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/policies")
@RequiredArgsConstructor
public class PoliciesController {

  private final KpiPolicyService svc;

  @GetMapping
  public Map<String, Object> list(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize,
      @RequestParam(required = false) String search,
      @RequestParam(required = false) String status
  ) {
    int p = Math.max(0, page - 1);
    int size = Math.max(1, Math.min(pageSize, 1000));
    Page<KpiPolicy> res = svc.list(search, status, PageRequest.of(p, size));
    return Map.of(
        "data", res.getContent(),
        "meta", Map.of(
            "total", res.getTotalElements(),
            "page", page,
            "pageSize", size
        )
    );
  }

  @GetMapping("/{id}")
  public ResponseEntity<KpiPolicy> get(@PathVariable Long id) {
    return svc.get(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
  }

  @PostMapping
  public ResponseEntity<KpiPolicy> create(@RequestBody KpiPolicy body) {
    return ResponseEntity.status(HttpStatus.CREATED).body(svc.create(body));
  }

  @PutMapping("/{id}")
  public ResponseEntity<KpiPolicy> update(@PathVariable Long id, @RequestBody KpiPolicy body) {
    return ResponseEntity.ok(svc.update(id, body));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    svc.delete(id);
    return ResponseEntity.noContent().build();
  }
}
