package com.example.paxapi;

import com.pax.market.api.sdk.java.api.base.dto.Result;
import com.pax.market.api.sdk.java.api.terminal.TerminalApi;
import com.pax.market.api.sdk.java.api.terminal.dto.TerminalDTO;
import com.pax.market.api.sdk.java.api.terminal.dto.TerminalLocationDTO;
import com.pax.market.api.sdk.java.api.terminal.dto.TerminalNetworkDTO;

public final class TerminalNetworkSdkCheck {
  private TerminalNetworkSdkCheck() {
  }

  public static void main(String[] args) {
    String baseUrl = argOrEnv(args, 0, "PAX_BASE_URL", "https://api.whatspos.com/p-market-api");
    String key = argOrEnv(args, 1, "PAX_KEY", null);
    String secret = argOrEnv(args, 2, "PAX_SECRET", null);
    String serialNo = argOrEnv(args, 3, "PAX_SERIAL_NO", null);
    String tid = argOrEnv(args, 4, "PAX_TID", null);

    if (isBlank(key) || isBlank(secret) || (isBlank(serialNo) && isBlank(tid))) {
      System.err.println("Missing parameters. Provide args or env vars:");
      System.err.println("Args: <baseUrl> <key> <secret> <serialNo> <tid>");
      System.err.println("Env : PAX_BASE_URL, PAX_KEY, PAX_SECRET, PAX_SERIAL_NO, PAX_TID");
      System.exit(2);
    }

    try {
      TerminalApi terminalApi = new TerminalApi(baseUrl, key, secret);

      Result<TerminalNetworkDTO> networkResult = terminalApi.getTerminalNetwork(serialNo, tid);
      if (networkResult == null) {
        System.err.println("PAX network result is null");
        System.exit(3);
      }

      Integer networkCode = networkResult.getBusinessCode();
      String networkMessage = networkResult.getMessage();
      System.out.println("network.businessCode=" + networkCode + ", message=" + networkMessage);
      TerminalNetworkDTO network = networkResult.getData();
      if (network != null) {
        System.out.println("network.serialNo=" + network.getSerialNo());
        System.out.println("network.tid=" + network.getTid());
        System.out.println("network.status=" + network.getStatus());
        System.out.println("network.onlineStatus=" + network.getOnlineStatus());
        System.out.println("network.network=" + network.getNetwork());
        System.out.println("network.macAddress=" + network.getMacAddress());
        System.out.println("network.battery=" + network.getBattery());
      } else {
        System.out.println("network.data=null");
      }

      if (isBlank(serialNo)) {
        System.out.println("terminal.data=skipped (serialNo missing)");
        return;
      }

      Result<TerminalDTO> terminalResult = terminalApi.getTerminalBySn(serialNo);
      if (terminalResult == null) {
        System.err.println("PAX terminal result is null");
        System.exit(3);
      }

      Integer terminalCode = terminalResult.getBusinessCode();
      String terminalMessage = terminalResult.getMessage();
      System.out.println("terminal.businessCode=" + terminalCode + ", message=" + terminalMessage);
      TerminalDTO terminal = terminalResult.getData();
      if (terminal != null) {
        System.out.println("terminal.id=" + terminal.getId());
        System.out.println("terminal.tid=" + terminal.getTid());
        System.out.println("terminal.serialNo=" + terminal.getSerialNo());
        System.out.println("terminal.status=" + terminal.getStatus());
        System.out.println("terminal.modelName=" + terminal.getModelName());
        System.out.println("terminal.merchantName=" + terminal.getMerchantName());
        System.out.println("terminal.resellerName=" + terminal.getResellerName());
        System.out.println("terminal.lastActiveTime=" + terminal.getLastActiveTime());
        System.out.println("terminal.location=" + terminal.getLocation());
        TerminalLocationDTO geo = terminal.getGeoLocation();
        if (geo != null) {
          System.out.println("terminal.geo.lat=" + geo.getLat());
          System.out.println("terminal.geo.lng=" + geo.getLng());
        } else {
          System.out.println("terminal.geo=null");
        }
      } else {
        System.out.println("terminal.data=null");
      }
    } catch (Exception e) {
      System.err.println("SDK call failed: " + e.getMessage());
      e.printStackTrace(System.err);
      System.exit(4);
    }
  }

  private static String argOrEnv(String[] args, int index, String envKey, String fallback) {
    if (args != null && args.length > index && !isBlank(args[index])) {
      return args[index].trim();
    }
    String env = System.getenv(envKey);
    if (!isBlank(env)) {
      return env.trim();
    }
    return fallback;
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
