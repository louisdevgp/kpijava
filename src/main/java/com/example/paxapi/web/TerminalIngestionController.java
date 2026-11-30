package com.example.paxapi.web;

import com.example.paxapi.terminal.TerminalIngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/ingest/terminal")
@RequiredArgsConstructor
public class TerminalIngestionController {

  private final TerminalIngestionService svc;

  /** POST /api/ingest/terminal?serialNo=... */
  @PostMapping
  public ResponseEntity<Map<String, Object>> run(
      @RequestParam(name = "serialNo", required = false) String serialNo
  ) {
    boolean single = serialNo != null && !serialNo.isBlank();
    int n = single ? svc.ingestOne(serialNo) : svc.ingestAll();
    return ResponseEntity.ok(Map.of(
        "status", "ok",
        "mode", single ? "single" : "all",
        "ingested", n
    ));
  }
}
