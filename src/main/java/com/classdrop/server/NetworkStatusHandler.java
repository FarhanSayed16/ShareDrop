package com.classdrop.server;

import com.classdrop.model.RoomSession;
import com.classdrop.service.NetworkInfoService;
import com.classdrop.service.RoomService;
import com.classdrop.util.JsonUtil;
import com.classdrop.util.ShareUrlBuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/** Public diagnostics for offline join troubleshooting. */
public final class NetworkStatusHandler implements HttpHandler {
    private final RoomService roomService;
    private final NetworkInfoService networkInfo;
    private final int port;

    public NetworkStatusHandler(RoomService roomService, NetworkInfoService networkInfo, int port) {
        this.roomService = roomService;
        this.networkInfo = networkInfo;
        this.port = port;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            HandlerSupport.setCorsHeaders(exchange);
            exchange.sendResponseHeaders(204, -1);
            return;
        }
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            HandlerSupport.sendError(exchange, 405, "METHOD_NOT_ALLOWED", "Only GET allowed");
            return;
        }

        boolean hotspot = networkInfo.isHotspotAvailable();
        List<String> ips = networkInfo.getIPv4Addresses();
        String preferred = networkInfo.getPreferredIP();
        RoomSession session = roomService.getCurrentSessionOrNull();
        boolean active = session != null && session.isActive();
        String roomCode = active ? session.getRoomCode() : null;
        String hostIp = active
            ? (session.isInternetShare() ? preferred : session.getHostIp())
            : preferred;
        String joinUrl = active
            ? ShareUrlBuilder.localRoomUrl(hostIp, port, roomCode)
            : ShareUrlBuilder.localBaseUrl(preferred, port) + "/";
        String hotspotIp = networkInfo.getHotspotIpOrNull() != null
            ? networkInfo.getHotspotIpOrNull()
            : NetworkInfoService.WINDOWS_HOTSPOT_IP;
        String mdnsBase = "http://classdrop.local:" + port;
        String hotspotJoin = active
            ? ShareUrlBuilder.localRoomUrl(hotspotIp, port, roomCode)
            : ShareUrlBuilder.localBaseUrl(hotspotIp, port) + "/";
        String mdnsJoin = active && roomCode != null
            ? mdnsBase + "/r/" + roomCode
            : mdnsBase + "/";

        // Candidate URLs students can try once they are on the host's local network
        String candidates = "["
            + JsonUtil.quote(joinUrl) + ","
            + JsonUtil.quote(hotspotJoin) + ","
            + JsonUtil.quote(mdnsJoin)
            + "]";

        String ipJson = ips.stream().map(JsonUtil::quote).collect(Collectors.joining(","));
        String json = "{"
            + "\"ok\":true,"
            + "\"hotspotAvailable\":" + hotspot + ","
            + "\"preferredIp\":" + JsonUtil.quote(preferred) + ","
            + "\"hotspotIp\":" + JsonUtil.quote(hotspotIp) + ","
            + "\"port\":" + port + ","
            + "\"addresses\":[" + ipJson + "],"
            + "\"sessionActive\":" + active + ","
            + "\"roomCode\":" + (roomCode != null ? JsonUtil.quote(roomCode) : "null") + ","
            + "\"mode\":" + JsonUtil.quote(active ? ShareUrlBuilder.displayModeName(session.getMode()) : "NONE") + ","
            + "\"internetShare\":" + (active && session.isInternetShare()) + ","
            + "\"joinUrl\":" + JsonUtil.quote(joinUrl) + ","
            + "\"candidateUrls\":" + candidates + ","
            + "\"mdnsHint\":" + JsonUtil.quote(mdnsBase) + ","
            + "\"offlineTip\":" + JsonUtil.quote(
                "Scan Wi-Fi QR (or join host hotspot), turn OFF mobile data, then scan Room QR. One Room QR cannot reach every network — phone must be on the host LAN/hotspot first.")
            + "}";
        HandlerSupport.sendJson(exchange, 200, json);
    }
}
