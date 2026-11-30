package com.example.paxapi.goinsight.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "goinsight_greenpay_snapshot",
    indexes = {
        @Index(name = "idx_snap_sn", columnList = "terminal_sn"),
        @Index(name = "idx_snap_captured", columnList = "captured_at"),
        @Index(name = "idx_snap_sn_time", columnList = "terminal_sn,captured_at"),
        @Index(name = "idx_snap_time", columnList = "captured_at")
    },
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_snapshot_sn_bucket", columnNames = {"terminal_sn", "captured_at"})
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GreenpaySnapshot {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "terminal_sn", length = 64, nullable = false)
  private String terminalSn;

  @Column(name = "captured_at", nullable = false)
  private LocalDateTime capturedAt;  // bucket 30 min (Africa/Abidjan)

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
}
