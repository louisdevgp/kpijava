package com.example.paxapi.goinsight.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "vw_greenpay_timeline")
@Immutable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GreenpayTimelineView {

  @EmbeddedId
  private Id id;

  @Column(name = "tid", length = 64)
  private String tid;

  @Column(name = "merchant", length = 128)
  private String merchant;

  @Column(name = "model", length = 64)
  private String model;

  @Column(name = "status", length = 64)
  private String status;

  @Column(name = "location_raw", length = 128)
  private String locationRaw;

  private Double latitude;
  private Double longitude;

  @Column(name = "geofence")
  private Boolean geofence;

  @Column(name = "battery", precision = 5, scale = 2)
  private BigDecimal battery;

  @Column(name = "online_status")
  private Integer onlineStatus;

  @Column(name = "network", length = 32)
  private String network;

  @Column(name = "mac_address", length = 64)
  private String macAddress;

  @Embeddable
  @Getter
  @Setter
  @NoArgsConstructor
  @AllArgsConstructor
  @EqualsAndHashCode
  public static class Id implements Serializable {
    @Column(name = "terminal_sn", length = 64, nullable = false)
    private String terminalSn;

    @Column(name = "event_time", nullable = false)
    private LocalDateTime eventTime;
  }
}
