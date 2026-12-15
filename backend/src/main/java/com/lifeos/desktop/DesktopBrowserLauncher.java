package com.lifeos.desktop;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class DesktopBrowserLauncher {
    private static final Logger log = LoggerFactory.getLogger(DesktopBrowserLauncher.class);

    private DesktopBrowserLauncher() {}

    public static void openAppWindow(String url) {
        if (tryLaunchEdgeApp(url)) {
            return;
        }
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
                return;
            }
        } catch (Exception ex) {
            log.warn("Desktop browse fallback failed: {}", ex.getMessage());
        }
        try {
            new ProcessBuilder("cmd", "/c", "start", "", url).start();
        } catch (IOException ex) {
            log.error("Failed to open browser for URL {}", url, ex);
        }
    }

    public static void openDirectory(Path dir) {
        if (dir == null) return;
        try {
            Files.createDirectories(dir);
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(dir.toFile());
                return;
            }
            new ProcessBuilder("explorer.exe", dir.toAbsolutePath().normalize().toString()).start();
        } catch (Exception ex) {
            log.warn("Failed to open directory {}: {}", dir, ex.getMessage());
        }
    }

    private static boolean tryLaunchEdgeApp(String url) {
        Path edge = findMicrosoftEdge();
        if (edge == null) {
            return false;
        }
        try {
            new ProcessBuilder(
                    edge.toString(),
                    "--app=" + url,
                    "--window-size=1360,860"
            ).start();
            return true;
        } catch (IOException ex) {
            log.warn("Failed to launch Microsoft Edge in app mode: {}", ex.getMessage());
            return false;
        }
    }

    private static Path findMicrosoftEdge() {
        List<Path> candidates = new ArrayList<>();
        String pfX86 = System.getenv("ProgramFiles(x86)");
        String pf = System.getenv("ProgramFiles");
        String localAppData = System.getenv("LOCALAPPDATA");
        if (pfX86 != null && !pfX86.isBlank()) {
            candidates.add(Path.of(pfX86, "Microsoft", "Edge", "Application", "msedge.exe"));
        }
        if (pf != null && !pf.isBlank()) {
            candidates.add(Path.of(pf, "Microsoft", "Edge", "Application", "msedge.exe"));
        }
        if (localAppData != null && !localAppData.isBlank()) {
            candidates.add(Path.of(localAppData, "Microsoft", "Edge", "Application", "msedge.exe"));
        }
        for (Path p : candidates) {
            if (Files.isRegularFile(p)) {
                return p;
            }
        }
        return null;
    }
}
