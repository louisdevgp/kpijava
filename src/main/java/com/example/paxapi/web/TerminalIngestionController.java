package com.example.paxapi.web;

import com.example.paxapi.scheduler.IngestionCoordinator;
import com.example.paxapi.terminal.TerminalIngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/ingest/terminal")
@RequiredArgsConstructor
public class TerminalIngestionController {

  private final TerminalIngestionService svc;
  private final IngestionCoordinator coordinator;

  /**
   * POST /api/ingest/terminal?serialNo=...
   * - avec serialNo : ingestion d'un seul TPE (direct, rapide)
   * - sans serialNo : ingestion complète, via le coordinateur (respecte le verrou anti-chevauchement)
   */
  @PostMapping
  public ResponseEntity<Map<String, Object>> run(
      @RequestParam(name = "serialNo", required = false) String serialNo
  ) {
    Map<String, Object> body = new LinkedHashMap<>();
    if (serialNo != null && !serialNo.isBlank()) {
      body.put("status", "ok");
      body.put("mode", "single");
      body.put("ingested", svc.ingestOne(serialNo));
      return ResponseEntity.ok(body);
    }

    boolean started = coordinator.trigger("api", false, false);
    IngestionCoordinator.Status st = coordinator.status();
    String status = started ? "ok" : (st.isRunning() ? "skipped" : "error");
    body.put("status", status);
    body.put("mode", "all");
    body.put("ingested", started && st.getLastCount() != null ? st.getLastCount() : 0);
    if ("skipped".equals(status)) body.put("message", "Une ingestion est déjà en cours");
    if ("error".equals(status)) body.put("message", "L'ingestion a échoué, voir les logs");
    return ResponseEntity.ok(body);
  }
}
