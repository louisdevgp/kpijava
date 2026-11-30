package com.example.paxapi.goinsight.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "goinsight_greenpay_record")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GreenpayRecord {

  @Id
  @Column(name = "terminal_sn", length = 64, nullable = false)
  private String terminalSn;              // PK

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

  // Géré par la DB (DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP)
  @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
  private OffsetDateTime updatedAt;
}
