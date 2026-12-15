package com.lifeos.desktop;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import javax.swing.JDialog;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Font;
import java.awt.Image;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
@Profile("desktop")
public class DesktopTrayManager implements ApplicationListener<ApplicationReadyEvent> {
    private static final Logger log = LoggerFactory.getLogger(DesktopTrayManager.class);

    private final ConfigurableApplicationContext context;
    private final AtomicBoolean initialized = new AtomicBoolean(false);
    private volatile TrayIcon trayIcon;
    private volatile Path portFile;

    public DesktopTrayManager(ConfigurableApplicationContext context) {
        this.context = context;
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        if (!Boolean.parseBoolean(System.getProperty(DesktopBootstrap.PROP_DESKTOP, "false"))) {
            return;
        }
        if (!initialized.compareAndSet(false, true)) {
            return;
        }

        int port = resolveActualPort();
        String url = "http://127.0.0.1:" + port;
        Path dataDir = DesktopBootstrap.resolveDataDir();
        this.portFile = dataDir.resolve("lifeos.port");

        writePortFile(port);
        Runtime.getRuntime().addShutdownHook(new Thread(this::cleanupOnExit, "lifeos-desktop-cleanup"));

        SwingUtilities.invokeLater(() -> setupSystemTray(url, dataDir));

        boolean noBrowser = Boolean.parseBoolean(System.getProperty(DesktopBootstrap.PROP_NO_BROWSER, "false"));
        if (!noBrowser) {
            DesktopBrowserLauncher.openAppWindow(url);
        }
        log.info("LifeOS Desktop started at {} (data dir: {})", url, dataDir);
    }

    private int resolveActualPort() {
        if (context instanceof ServletWebServerApplicationContext webCtx && webCtx.getWebServer() != null) {
            return webCtx.getWebServer().getPort();
        }
        return Integer.parseInt(System.getProperty("server.port", "18080"));
    }

    private void writePortFile(int port) {
        try {
            Files.createDirectories(portFile.getParent());
            Files.writeString(portFile, String.valueOf(port), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            log.warn("Failed to write desktop port file {}: {}", portFile, ex.getMessage());
        }
    }

    private void setupSystemTray(String url, Path dataDir) {
        if (!SystemTray.isSupported()) {
            log.warn("SystemTray is not supported in the current desktop environment.");
            return;
        }
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default Swing L&F
        }

        try {
            Image iconImg = loadTrayImage();
            TrayIcon icon = new TrayIcon(iconImg, "LifeOS — 个人效率与生活管理系统");
            icon.setImageAutoSize(true);

            Font menuFont = new Font("Microsoft YaHei UI", Font.PLAIN, 13);
            JPopupMenu popup = new JPopupMenu();

            JMenuItem openItem = new JMenuItem("打开 LifeOS");
            openItem.setFont(menuFont);
            openItem.addActionListener(e -> DesktopBrowserLauncher.openAppWindow(url));

            JMenuItem dataItem = new JMenuItem("打开数据目录 (data)");
            dataItem.setFont(menuFont);
            dataItem.addActionListener(e -> DesktopBrowserLauncher.openDirectory(dataDir));

            JMenuItem exitItem = new JMenuItem("退出 LifeOS");
            exitItem.setFont(menuFont);
            exitItem.addActionListener(e -> shutdownApplication());

            popup.add(openItem);
            popup.add(dataItem);
            popup.addSeparator();
            popup.add(exitItem);

            // Hidden lightweight dialog ensures Swing JPopupMenu closes properly on outside click.
            JDialog menuHost = new JDialog();
            menuHost.setUndecorated(true);
            menuHost.setSize(1, 1);
            menuHost.addWindowFocusListener(new WindowAdapter() {
                @Override
                public void windowLostFocus(WindowEvent e) {
                    popup.setVisible(false);
                    menuHost.setVisible(false);
                }
            });

            icon.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() >= 2 && SwingUtilities.isLeftMouseButton(e)) {
                        DesktopBrowserLauncher.openAppWindow(url);
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (e.isPopupTrigger() || SwingUtilities.isRightMouseButton(e)) {
                        menuHost.setLocation(e.getX(), e.getY());
                        menuHost.setVisible(true);
                        menuHost.toFront();
                        popup.show(menuHost, 0, 0);
                    }
                }
            });

            SystemTray.getSystemTray().add(icon);
            this.trayIcon = icon;
        } catch (Exception ex) {
            log.error("Failed to initialize Windows system tray icon", ex);
        }
    }

    private Image loadTrayImage() throws IOException {
        ClassPathResource res = new ClassPathResource("desktop/tray-icon.png");
        try (InputStream is = res.getInputStream()) {
            return ImageIO.read(is);
        }
    }

    private void shutdownApplication() {
        new Thread(() -> {
            try {
                cleanupOnExit();
                int exitCode = SpringApplication.exit(context, () -> 0);
                System.exit(exitCode);
            } catch (Exception ex) {
                log.error("Error during graceful desktop shutdown", ex);
                System.exit(0);
            }
        }, "lifeos-desktop-exit").start();
    }

    private void cleanupOnExit() {
        TrayIcon icon = this.trayIcon;
        if (icon != null && SystemTray.isSupported()) {
            try {
                SystemTray.getSystemTray().remove(icon);
            } catch (Exception ignored) {
                // Ignore tray removal errors during shutdown
            }
            this.trayIcon = null;
        }
        Path pf = this.portFile;
        if (pf != null) {
            try {
                Files.deleteIfExists(pf);
            } catch (IOException ignored) {
                // Ignore cleanup failure
            }
        }
    }
}
