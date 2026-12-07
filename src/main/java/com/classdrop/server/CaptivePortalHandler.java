package com.classdrop.server;

import com.classdrop.model.RoomSession;
import com.classdrop.service.NetworkInfoService;
import com.classdrop.service.RoomService;
import com.classdrop.util.ShareUrlBuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Captive-portal / connectivity probes for offline hotspot students.
 * <p>
 * Intentionally does <b>not</b> return a clean "internet OK" signal for every probe.
 * Returning success (HTTP 204 / Apple "Success") makes phones stay silent after joining
 * Wi‑Fi. Failing the check opens the phone's "Sign in to network" browser and we
 * redirect that browser straight into ClassDrop.
 */
public final class CaptivePortalHandler implements HttpHandler {
    private final RoomService roomService;
    private final int port;

    public CaptivePortalHandler(RoomService roomService, int port) {
        this.roomService = roomService;
        this.port = port;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI() != null ? exchange.getRequestURI().getPath() : "/";
        if (path == null) path = "/";
        String lower = path.toLowerCase();

        String dest = portalDestination();

        // Android / Chromebook connectivity — redirect into ClassDrop captive sheet
        if (lower.contains("generate_204") || lower.contains("gen_204")) {
            redirect(exchange, dest);
            return;
        }

        // Windows NCSI — send HTML bounce (plain 200 "Microsoft Connect Test" skips portal)
        if (lower.contains("ncsi.txt") || lower.contains("connecttest.txt")) {
            sendHtmlBounce(exchange, dest);
            return;
        }

        // Apple captive portal — do NOT return bare "Success" (that skips the sign-in sheet)
        if (lower.contains("hotspot-detect") || lower.contains("success.html") || lower.contains("library/test")) {
            sendHtmlBounce(exchange, dest);
            return;
        }

        redirect(exchange, dest);
    }

    private String portalDestination() {
        RoomSession session = roomService != null ? roomService.getCurrentSessionOrNull() : null;
        String host = NetworkInfoService.WINDOWS_HOTSPOT_IP;
        if (session != null && session.isActive() && session.getHostIp() != null && !session.getHostIp().isBlank()) {
            host = session.getHostIp();
        }
        if (session != null && session.isActive() && session.getRoomCode() != null) {
            return ShareUrlBuilder.localRoomUrl(host, port, session.getRoomCode());
        }
        return ShareUrlBuilder.localBaseUrl(host, port) + "/";
    }

    private static void redirect(HttpExchange exchange, String dest) throws IOException {
        exchange.getResponseHeaders().set("Location", dest);
        HandlerSupport.setCorsHeaders(exchange);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    private static void sendHtmlBounce(HttpExchange exchange, String dest) throws IOException {
        String html = "<!DOCTYPE html><html><head>"
            + "<meta charset=\"utf-8\">"
            + "<meta http-equiv=\"refresh\" content=\"0;url=" + dest + "\">"
            + "<title>ClassDrop</title>"
            + "<style>body{font-family:sans-serif;background:#141B2D;color:#F4F1EA;display:flex;"
            + "min-height:100vh;align-items:center;justify-content:center;text-align:center;padding:24px}"
            + "a{color:#FF5A4E;font-weight:700}</style></head><body>"
            + "<div><h1>ClassDrop</h1><p>Opening classroom…</p>"
            + "<p><a href=\"" + dest + "\">Tap here if nothing opens</a></p>"
            + "<script>location.replace(" + jsonString(dest) + ");</script>"
            + "</div></body></html>";
        byte[] body = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        HandlerSupport.setCorsHeaders(exchange);
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(body);
        }
    }

    private static String jsonString(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
