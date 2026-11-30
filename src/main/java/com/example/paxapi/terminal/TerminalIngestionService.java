package com.example.paxapi.terminal;

import com.example.paxapi.goinsight.domain.GreenpayRecord;
import com.example.paxapi.goinsight.domain.GreenpaySnapshot;
import com.example.paxapi.goinsight.repository.GreenpayRecordRepo;
import com.example.paxapi.goinsight.repository.GreenpaySnapshotRepo;
import com.pax.market.api.sdk.java.api.base.dto.PageResponse;
import com.pax.market.api.sdk.java.api.base.dto.Result;
import com.pax.market.api.sdk.java.api.terminal.TerminalApi;
import com.pax.market.api.sdk.java.api.terminal.TerminalApi.TerminalSearchOrderBy;
import com.pax.market.api.sdk.java.api.terminal.TerminalApi.TerminalStatus;
import com.pax.market.api.sdk.java.api.terminal.dto.TerminalDTO;
import com.pax.market.api.sdk.java.api.terminal.dto.TerminalLocationDTO;
import com.pax.market.api.sdk.java.api.terminal.dto.TerminalNetworkDTO;
import com.pax.market.api.sdk.java.api.terminal.dto.TerminalPageResponse;
import com.pax.market.api.sdk.java.api.terminalGeoFenceWhiteList.TerminalGeoFenceWhiteListApi;
import com.pax.market.api.sdk.java.api.terminalGeoFenceWhiteList.TerminalGeoFenceWhiteListApi.SearchOrderBy;
import com.pax.market.api.sdk.java.api.terminalGeoFenceWhiteList.dto.TerminalGeoFenceWhiteListDTO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class TerminalIngestionService {

  @Value("${terminal.ingestion.time-zone:Africa/Abidjan}")
  private String timeZoneId;

  @Value("${terminal.ingestion.fetch-api:true}")
  private boolean fetchFromApi;

  @Value("${terminal.ingestion.search.page-size:200}")
  private int searchPageSize;

  @Value("${terminal.ingestion.search.max-pages:50}")
  private int searchMaxPages;

  private ZoneId zone() {
    return ZoneId.of(timeZoneId);
  }

  private final TerminalApi terminalApi;
  private final TerminalGeoFenceWhiteListApi geoFenceApi;
  private final GreenpayRecordRepo recordRepo;
  private final GreenpaySnapshotRepo snapshotRepo;

  @PersistenceContext
  private EntityManager em;

  /**
   * Pas de transaction globale : chaque save() est sa propre transaction.
   * Ainsi les appels HTTP PAX ne gardent pas une connexion DB ouverte pendant
   * tout le run, et l'échec d'un terminal n'annule pas les autres.
   */
  public int ingestAll() {
    List<String> serials = loadTerminalSerials();
    if (serials.isEmpty()) {
      log.warn("No terminals found to ingest (DB + API empty?).");
      return 0;
    }

    Set<String> whitelist = fetchWhitelistSerials();
    LocalDateTime bucket = floorTo30(LocalDateTime.now(zone()));
    int done = 0;
    int failed = 0;
    for (String sn : serials) {
      try {
        if (ingestOne(sn, whitelist, bucket)) done++;
      } catch (Exception e) {
        failed++;
        log.warn("Terminal ingestion failed for {}: {}", sn, e.getMessage());
      }
    }
    log.info("Terminal ingestion done: {} ok, {} failed (bucket={})", done, failed, bucket);
    return done;
  }

  public int ingestOne(String serialNo) {
    if (isBlank(serialNo)) return 0;
    Set<String> whitelist = fetchWhitelistSerials();
    LocalDateTime bucket = floorTo30(LocalDateTime.now(zone()));
    return ingestOne(serialNo, whitelist, bucket) ? 1 : 0;
  }

  private boolean ingestOne(String serialNo, Set<String> whitelist, LocalDateTime bucket) {
    TerminalDTO terminal = fetchTerminal(serialNo);
    if (terminal == null) return false;

    String sn = firstNonBlank(terminal.getSerialNo(), serialNo);
    if (isBlank(sn)) {
      log.warn("Skip terminal without serial number (input={})", serialNo);
      return false;
    }
    String tid = terminal.getTid();
    TerminalNetworkDTO network = fetchNetwork(sn, tid);

    GreenpayRecord record = mapRecord(sn, terminal, network, whitelist.contains(sn));
    recordRepo.save(record);

    snapshotRepo.findByTerminalSnAndCapturedAt(sn, bucket)
        .map(s -> {
          copyToSnapshot(record, s);
          return snapshotRepo.save(s);
        })
        .orElseGet(() -> {
          GreenpaySnapshot s = GreenpaySnapshot.builder()
              .terminalSn(sn)
              .capturedAt(bucket)
              .build();
          copyToSnapshot(record, s);
          return snapshotRepo.save(s);
        });

    return true;
  }

  private TerminalDTO fetchTerminal(String serialNo) {
    Result<TerminalDTO> res = terminalApi.getTerminalBySn(serialNo);
    TerminalDTO data = dataOrNull(res, "terminalBySn:" + serialNo);
    if (data == null) log.warn("Terminal not found: {}", serialNo);
    return data;
  }

  private TerminalNetworkDTO fetchNetwork(String serialNo, String tid) {
    Result<TerminalNetworkDTO> res = terminalApi.getTerminalNetwork(serialNo, blankToNull(tid));
    return dataOrNull(res, "terminalNetwork:" + serialNo);
  }

  private GreenpayRecord mapRecord(String serialNo, TerminalDTO terminal, TerminalNetworkDTO network, boolean geofenceOk) {
    TerminalLocationDTO geo = terminal.getGeoLocation();

    return GreenpayRecord.builder()
        .terminalSn(serialNo)
        .tid(terminal.getTid())
        .merchant(terminal.getMerchantName())
        .model(terminal.getModelName())
        .status(terminal.getStatus())
        .locationRaw(terminal.getLocation())
        .latitude(geo != null ? geo.getLat() : null)
        .longitude(geo != null ? geo.getLng() : null)
        .geofence(geofenceOk)
        .battery(toBigDecimal(network != null ? network.getBattery() : null))
        .onlineStatus(network != null ? network.getOnlineStatus() : null)
        .network(network != null ? network.getNetwork() : null)
        .macAddress(network != null ? network.getMacAddress() : null)
        .build();
  }

  private static void copyToSnapshot(GreenpayRecord r, GreenpaySnapshot s) {
    s.setTid(r.getTid());
    s.setMerchant(r.getMerchant());
    s.setModel(r.getModel());
    s.setStatus(r.getStatus());
    s.setLocationRaw(r.getLocationRaw());
    s.setLatitude(r.getLatitude());
    s.setLongitude(r.getLongitude());
    s.setGeofence(r.getGeofence());
    s.setBattery(r.getBattery());
    s.setOnlineStatus(r.getOnlineStatus());
    s.setNetwork(r.getNetwork());
    s.setMacAddress(r.getMacAddress());
  }

  private Set<String> fetchWhitelistSerials() {
    try {
      return loadWhitelistSerials();
    } catch (Exception e) {
      log.warn("GeoFence whitelist fetch failed: {}", e.getMessage());
      return Set.of();
    }
  }

  private Set<String> loadWhitelistSerials() {
    Set<String> out = new HashSet<>();
    int pageNo = 1;
    int pageSize = 200;
    boolean hasNext = true;

    while (hasNext) {
      Result<?> res =
          geoFenceApi.searchGeoFenceWhiteList(pageNo, pageSize, SearchOrderBy.CreatedDate_desc, null);
      Object data = dataOrNullRaw(res, "geofenceWhitelist:page" + pageNo);
      if (data == null) break;

      if (data instanceof PageResponse<?> page) {
        for (Object o : page.getDataset()) {
          if (o instanceof TerminalGeoFenceWhiteListDTO dto && !isBlank(dto.getSerialNo())) {
            out.add(dto.getSerialNo().trim());
          }
        }
        hasNext = page.isHasNext();
        pageNo++;
        continue;
      }

      if (data instanceof TerminalGeoFenceWhiteListDTO dto) {
        if (!isBlank(dto.getSerialNo())) out.add(dto.getSerialNo().trim());
      }
      break;
    }
    return out;
  }

  private List<String> loadTerminalSerials() {
    Set<String> merged = new LinkedHashSet<>();
    merged.addAll(loadTerminalSerialsFromDb());
    if (fetchFromApi) {
      merged.addAll(loadTerminalSerialsFromApi());
    }
    return new ArrayList<>(merged);
  }

  private List<String> loadTerminalSerialsFromDb() {
    try {
      @SuppressWarnings("unchecked")
      List<Object[]> rows = em.createNativeQuery(
          "SELECT serial_no, serial_number FROM terminals"
      ).getResultList();

      List<String> out = new ArrayList<>(rows.size());
      for (Object[] r : rows) {
        String sn = firstNonBlank(asString(r[0]), asString(r[1]));
        if (!isBlank(sn)) out.add(sn.trim());
      }
      return out;
    } catch (Exception e) {
      log.warn("Failed to load terminals table: {}", e.getMessage());
      return List.of();
    }
  }

  private List<String> loadTerminalSerialsFromApi() {
    Set<String> out = new LinkedHashSet<>();
    for (TerminalStatus status : TerminalStatus.values()) {
      int pageNo = 1;
      boolean hasNext = true;
      while (hasNext) {
        if (pageNo > searchMaxPages) {
          log.warn("Terminal search stop (status={}): reached max-pages={}", status, searchMaxPages);
          break;
        }
        Result<?> res = terminalApi.searchTerminal(
            pageNo, searchPageSize, TerminalSearchOrderBy.SerialNo, status, null
        );
        Object data = dataOrNullRaw(res, "terminalSearch:" + status + ":page" + pageNo);
        TerminalPage page = toTerminalPage(data);
        if (page.items.isEmpty()) break;

        for (TerminalDTO dto : page.items) {
          String sn = dto != null ? dto.getSerialNo() : null;
          if (!isBlank(sn)) out.add(sn.trim());
        }

        if (page.hasNext != null) {
          hasNext = page.hasNext;
        } else {
          hasNext = page.items.size() >= searchPageSize;
        }
        pageNo++;
      }
    }
    return new ArrayList<>(out);
  }

  private static class TerminalPage {
    final List<TerminalDTO> items;
    final Boolean hasNext;

    TerminalPage(List<TerminalDTO> items, Boolean hasNext) {
      this.items = items;
      this.hasNext = hasNext;
    }
  }

  private TerminalPage toTerminalPage(Object data) {
    if (data == null) return new TerminalPage(List.of(), false);
    if (data instanceof TerminalPageResponse page) {
      return new TerminalPage(safeList(page.getDataset()), page.isHasNext());
    }
    if (data instanceof PageResponse<?> page) {
      List<TerminalDTO> list = new ArrayList<>();
      for (Object o : page.getDataset()) {
        if (o instanceof TerminalDTO dto) list.add(dto);
      }
      return new TerminalPage(list, page.isHasNext());
    }
    if (data instanceof TerminalDTO dto) {
      return new TerminalPage(List.of(dto), false);
    }
    if (data instanceof List<?> list) {
      List<TerminalDTO> out = new ArrayList<>();
      for (Object o : list) {
        if (o instanceof TerminalDTO dto) out.add(dto);
      }
      return new TerminalPage(out, false);
    }

    List<TerminalDTO> reflected = reflectDataset(data);
    Boolean hasNext = reflectHasNext(data);
    return new TerminalPage(reflected, hasNext);
  }

  private static List<TerminalDTO> safeList(List<TerminalDTO> list) {
    return list == null ? List.of() : list;
  }

  private static List<TerminalDTO> reflectDataset(Object data) {
    try {
      Method m = data.getClass().getMethod("getDataset");
      Object ds = m.invoke(data);
      if (ds instanceof List<?> list) {
        List<TerminalDTO> out = new ArrayList<>();
        for (Object o : list) {
          if (o instanceof TerminalDTO dto) out.add(dto);
        }
        return out;
      }
    } catch (Exception ignored) {
    }
    return List.of();
  }

  private static Boolean reflectHasNext(Object data) {
    try {
      Method m = data.getClass().getMethod("isHasNext");
      Object v = m.invoke(data);
      return (v instanceof Boolean b) ? b : null;
    } catch (Exception ignored) {
    }
    try {
      Method m = data.getClass().getMethod("getHasNext");
      Object v = m.invoke(data);
      return (v instanceof Boolean b) ? b : null;
    } catch (Exception ignored) {
    }
    return null;
  }

  private <T extends java.io.Serializable> T dataOrNull(Result<T> res, String where) {
    if (res == null) {
      log.warn("PAX result null ({})", where);
      return null;
    }
    Integer code = res.getBusinessCode();
    if (code != null && code != 0) {
      String msg = Optional.ofNullable(res.getMessage()).orElse("no message");
      log.warn("PAX error {} (code={}, msg={})", where, code, msg);
      return null;
    }
    return res.getData();
  }

  private Object dataOrNullRaw(Result<?> res, String where) {
    if (res == null) {
      log.warn("PAX result null ({})", where);
      return null;
    }
    Integer code = res.getBusinessCode();
    if (code != null && code != 0) {
      String msg = Optional.ofNullable(res.getMessage()).orElse("no message");
      log.warn("PAX error {} (code={}, msg={})", where, code, msg);
      return null;
    }
    return res.getData();
  }

  private static String asString(Object v) {
    return v == null ? null : String.valueOf(v);
  }

  private static String firstNonBlank(String a, String b) {
    if (!isBlank(a)) return a;
    if (!isBlank(b)) return b;
    return null;
  }

  private static boolean isBlank(String v) {
    return v == null || v.isBlank();
  }

  private static String blankToNull(String v) {
    return isBlank(v) ? null : v;
  }

  private static BigDecimal toBigDecimal(Float v) {
    if (v == null) return null;
    return BigDecimal.valueOf(v.doubleValue()).setScale(2, RoundingMode.HALF_UP);
  }

  private LocalDateTime floorTo30(LocalDateTime dt) {
    int floored = (dt.getMinute() / 30) * 30;
    return dt.withMinute(floored).withSecond(0).withNano(0);
  }
}
