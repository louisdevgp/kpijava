package com.example.paxapi.scheduler;

import com.example.paxapi.terminal.TerminalIngestionService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
@RequiredArgsConstructor
public class IngestionCoordinator {

  private final TerminalIngestionService ingestion;

  @Value("${terminal.ingestion.max-run-minutes:25}")
  private int maxRunMinutes;

  /** Verrou atomique : évite que deux déclenchements simultanés passent tous les deux. */
  private final AtomicBoolean running = new AtomicBoolean(false);
  private volatile Instant startedAt = null;
  private volatile String reason = null;
  private volatile Integer lastCount = null;
  private volatile Boolean lastSuccess = null;

  /** État lisible par l’API. */
  @Getter
  public static class Status {
    private final boolean running;
    private final String reason;
    private final long elapsedSeconds;
    private final Integer lastCount;
    private final Boolean lastSuccess;

    public Status(boolean running, String reason, long elapsedSeconds, Integer lastCount, Boolean lastSuccess) {
      this.running = running;
      this.reason = reason;
      this.elapsedSeconds = elapsedSeconds;
      this.lastCount = lastCount;
      this.lastSuccess = lastSuccess;
    }
  }

  public Status status() {
    Instant s = startedAt;
    long elapsed = (s == null) ? 0 : Duration.between(s, Instant.now()).getSeconds();
    return new Status(running.get(), reason, elapsed, lastCount, lastSuccess);
  }

  /** Réinitialise le verrou si planté. */
  public void resetLock() {
    log.warn("Manual lock reset requested.");
    running.set(false);
    startedAt = null;
    reason = null;
  }

  /**
   * Lance une ingestion complète si aucune n'est en cours.
   * Un run considéré comme bloqué (plus de max-run-minutes) ou force=true reprend la main.
   */
  public boolean trigger(String triggerReason, boolean full, boolean force) {
    if (!running.compareAndSet(false, true)) {
      Instant s = startedAt;
      long elapsedMin = (s == null) ? 0 : Duration.between(s, Instant.now()).toMinutes();
      if (!force && elapsedMin < maxRunMinutes) {
        log.info("Ingestion skipped (already running, elapsed={} min, reason={})", elapsedMin, reason);
        return false;
      }
      log.warn("Taking over ingestion lock (force={}, elapsed={} min, previous reason={}).", force, elapsedMin, reason);
    }

    startedAt = Instant.now();
    reason = triggerReason;
    lastCount = null;
    lastSuccess = null;

    try {
      int count = ingestion.ingestAll();
      lastCount = count;
      lastSuccess = true;
      log.info("Ingestion finished (reason={}, full={}, count={})", triggerReason, full, count);
      return true;
    } catch (Exception ex) {
      lastSuccess = false;
      log.error("Ingestion failed (reason={}, full={})", triggerReason, full, ex);
      return false;
    } finally {
      running.set(false);
    }
  }

  /** Optionnel: petit run de chauffe au boot. */
  public void warmKick() {
    try {
      trigger("warm-kick", false, false);
    } catch (Exception ignored) {
      // on ignore au boot
    }
  }
}
