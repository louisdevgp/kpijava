package com.example.paxapi.kpi.web;

import com.example.paxapi.kpi.domain.KpiPolicy;
import com.example.paxapi.kpi.service.KpiPolicyService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/kpi/policies")
@RequiredArgsConstructor
public class KpiController {

  private final KpiPolicyService svc;
  private final ObjectMapper objectMapper;

  @GetMapping
  public Page<KpiPolicy> list(Pageable pageable) {
    return svc.list(pageable);
  }

  @GetMapping("/{id}")
  public ResponseEntity<KpiPolicy> get(@PathVariable Long id) {
    return svc.get(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
  }

  @GetMapping("/latest")
  public ResponseEntity<KpiPolicy> latest() {
    return svc.latest().map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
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

  // Export JSON complet de la policy (bouton "Exporter" côté front)
  @GetMapping("/{id}/export")
  public ResponseEntity<byte[]> export(@PathVariable Long id) throws JsonProcessingException {
    var policy = svc.get(id).orElse(null);
    if (policy == null) return ResponseEntity.notFound().build();
    byte[] json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(policy);
    return ResponseEntity.ok()
        .contentType(MediaType.APPLICATION_JSON)
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=policy-" + id + ".json")
        .body(json);
  }
}
