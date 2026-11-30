package com.example.paxapi.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TerminalScheduler {

  private final IngestionCoordinator coordinator;

  @Value("${terminal.ingestion.enabled:true}")
  private boolean enabled;

  /** 12:00 (terminal.ingestion.cron1) */
  @Scheduled(cron = "${terminal.ingestion.cron1}")
  public void cron12() {
    if (!enabled) return;
    log.info("terminal scheduler cron12 fired");
    coordinator.trigger("cron12", false, false);
  }

  /** 13:00 (terminal.ingestion.cron2) */
  @Scheduled(cron = "${terminal.ingestion.cron2}")
  public void cron13() {
    if (!enabled) return;
    log.info("terminal scheduler cron13 fired");
    coordinator.trigger("cron13", false, false);
  }

  /** 14:00 et 15:00 (terminal.ingestion.cron3) */
  @Scheduled(cron = "${terminal.ingestion.cron3}")
  public void cron14_15() {
    if (!enabled) return;
    log.info("terminal scheduler cron14_15 fired");
    coordinator.trigger("cron14_15", false, false);
  }

  /** 17:00, 18:00 et 19:00 (terminal.ingestion.cron4) */
  @Scheduled(cron = "${terminal.ingestion.cron4}")
  public void cron17_19() {
    if (!enabled) return;
    log.info("terminal scheduler cron17_19 fired");
    coordinator.trigger("cron17_19", false, false);
  }

  /** Optionnel : petit run auto au démarrage (décommenter pour activer). */
  @EventListener(ApplicationReadyEvent.class)
  public void warmKick() {
    // coordinator.warmKick();
  }
}
