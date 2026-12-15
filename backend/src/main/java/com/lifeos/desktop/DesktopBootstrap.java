package com.lifeos.desktop;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;

public final class DesktopBootstrap {
    public static final String PROP_DESKTOP = "lifeos.desktop";
    public static final String PROP_APP_DIR = "lifeos.app.dir";
    public static final String PROP_DATA_DIR = "LIFEOS_DATA_DIR";
    public static final String PROP_CONFIG_DIR = "LIFEOS_CONFIG_DIR";
    public static final String PROP_NO_BROWSER = "lifeos.desktop.no-browser";

    private static final int DEFAULT_PORT_START = 18080;
    private static final int DEFAULT_PORT_END = 18099;

    private DesktopBootstrap() {}

    public static boolean isDesktopMode(String[] args) {
        if (Boolean.parseBoolean(System.getProperty(PROP_DESKTOP, "false"))) {
            return true;
        }
        if (args != null) {
            return Arrays.stream(args).anyMatch(a -> "--desktop".equalsIgnoreCase(a));
        }
        return false;
    }

    public static void prepareIfDesktop(String[] args) {
        if (!isDesktopMode(args)) {
            return;
        }
        System.setProperty(PROP_DESKTOP, "true");
        boolean noBrowser = Boolean.parseBoolean(System.getProperty(PROP_NO_BROWSER, "false"))
                || (args != null && Arrays.stream(args).anyMatch(a -> "--no-browser".equalsIgnoreCase(a)));
        if (noBrowser) {
            System.setProperty(PROP_NO_BROWSER, "true");
        }

        // Disable headless BEFORE SpringApplication initializes so SystemTray works on Windows.
        System.setProperty("java.awt.headless", "false");

        Path appDir = resolveAppDir();
        Path dataDir = appDir.resolve("data").toAbsolutePath().normalize();
        Path configDir = appDir.resolve("config").toAbsolutePath().normalize();

        try {
            Files.createDirectories(dataDir.resolve("h2"));
            Files.createDirectories(dataDir.resolve("uploads"));
            Files.createDirectories(dataDir.resolve("logs"));
        } catch (IOException ex) {
            throw new IllegalStateException("无法创建 LifeOS 本地数据目录: " + dataDir, ex);
        }

        // Single-instance check: if an existing instance is alive, focus/open it and exit cleanly.
        Path portFile = dataDir.resolve("lifeos.port");
        Integer alivePort = probeRunningInstance(portFile);
        if (alivePort != null) {
            if (!noBrowser) {
                DesktopBrowserLauncher.openAppWindow("http://127.0.0.1:" + alivePort);
            }
            System.exit(0);
        }

        System.setProperty(PROP_DATA_DIR, dataDir.toString().replace('\\', '/'));
        System.setProperty(PROP_CONFIG_DIR, configDir.toString().replace('\\', '/'));

        if (System.getProperty("spring.profiles.active") == null || System.getProperty("spring.profiles.active").isBlank()) {
            System.setProperty("spring.profiles.active", "desktop");
        }
        System.setProperty("server.address", "127.0.0.1");

        if (System.getProperty("server.port") == null || System.getProperty("server.port").isBlank()) {
            int chosenPort = findAvailablePort();
            System.setProperty("server.port", String.valueOf(chosenPort));
        }
    }

    public static Path resolveAppDir() {
        String configured = System.getProperty(PROP_APP_DIR);
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured).toAbsolutePath().normalize();
        }
        return Path.of(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
    }

    public static Path resolveDataDir() {
        String dataProp = System.getProperty(PROP_DATA_DIR);
        if (dataProp != null && !dataProp.isBlank()) {
            return Path.of(dataProp).toAbsolutePath().normalize();
        }
        return resolveAppDir().resolve("data").toAbsolutePath().normalize();
    }

    private static Integer probeRunningInstance(Path portFile) {
        if (!Files.isRegularFile(portFile)) {
            return null;
        }
        try {
            String content = Files.readString(portFile, StandardCharsets.UTF_8).trim();
            int port = Integer.parseInt(content);
            if (port <= 0 || port > 65535) {
                return null;
            }
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofMillis(700))
                    .build();
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("http://127.0.0.1:" + port + "/api/v1/health"))
                    .timeout(Duration.ofMillis(900))
                    .GET()
                    .build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200 && resp.body() != null && resp.body().contains("LifeOS")) {
                return port;
            }
        } catch (Exception ignored) {
            // Stale port file from a previous non-graceful termination; safe to ignore and overwrite.
        }
        return null;
    }

    private static int findAvailablePort() {
        for (int port = DEFAULT_PORT_START; port <= DEFAULT_PORT_END; port++) {
            try (ServerSocket socket = new ServerSocket(port, 1, InetAddress.getByName("127.0.0.1"))) {
                socket.setReuseAddress(true);
                return port;
            } catch (IOException ignored) {
                // Try next port
            }
        }
        return 0;
    }
}
