package com.wooridongne.pilates;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.Font;
import java.net.URI;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;

// 서버를 별도 프로세스로 띄우지 않아 프로그램을 닫으면 서버도 함께 종료된다.
final class DesktopLauncher {
    private final JFrame window = new JFrame("우리동네 필라테스");
    private final JLabel status = new JLabel("서버를 시작하고 있습니다…");
    private final JTextField address = new JTextField(28);
    private final JButton open = new JButton("브라우저 열기");

    static void start() {
        SwingUtilities.invokeLater(() -> {
            UIManager.put("Button.font", new Font("맑은 고딕", Font.PLAIN, 14));
            DesktopLauncher launcher = new DesktopLauncher();
            launcher.showWindow();
            // 서버가 준비되는 중에도 창을 움직이거나 종료할 수 있다.
            new Thread(launcher::startServer, "studio-start").start();
        });
    }

    private void showWindow() {
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setIconImage(new ImageIcon(getClass().getResource("/static/favicon.png")).getImage());
        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createEmptyBorder(22, 24, 18, 24));
        status.setFont(new Font("맑은 고딕", Font.BOLD, 18));
        status.setForeground(new Color(0x152439));
        content.add(status, BorderLayout.NORTH);

        JPanel info = new JPanel(new BorderLayout(0, 10));
        info.setOpaque(false);
        address.setEditable(false);
        address.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        address.setBackground(new Color(0xEAF2FC));
        address.setForeground(new Color(0x2254C4));
        address.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        info.add(address, BorderLayout.NORTH);
        JLabel hint = new JLabel("이 창을 닫으면 서버가 종료되고 예약 내역이 초기화됩니다.");
        hint.setFont(new Font("맑은 고딕", Font.PLAIN, 13));
        info.add(hint, BorderLayout.CENTER);
        content.add(info, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        open.setEnabled(false);
        open.addActionListener(event -> openBrowser());
        actions.add(open);
        JButton exit = new JButton("종료");
        // X 버튼과 마찬가지로 Spring의 종료 절차가 실행된다.
        exit.addActionListener(event -> System.exit(0));
        actions.add(exit);
        content.add(actions, BorderLayout.SOUTH);
        window.setContentPane(content);
        window.pack();
        window.setResizable(false);
        window.setLocationRelativeTo(null);
        window.setVisible(true);
    }

    private void startServer() {
        try {
            // 이 PC에서만 접속할 수 있는 빈 포트를 자동으로 배정받는다.
            var context = (ServletWebServerApplicationContext) new SpringApplicationBuilder(PilatesApplication.class)
                    .headless(false)
                    .run("--server.address=127.0.0.1", "--server.port=0");
            int port = context.getWebServer().getPort();
            SwingUtilities.invokeLater(() -> {
                address.setText("http://127.0.0.1:" + port + "/");
                open.setEnabled(true);
                openBrowser();
            });
        } catch (RuntimeException failure) {
            SwingUtilities.invokeLater(() -> {
                status.setText("서버를 시작할 수 없습니다.");
                address.setText("프로그램을 종료한 뒤 다시 실행해 주세요.");
            });
        }
    }

    private void openBrowser() {
        try {
            Desktop.getDesktop().browse(URI.create(address.getText()));
            status.setText("우리동네 필라테스 실행 중");
        } catch (Exception unavailable) {
            status.setText("아래 주소를 브라우저에 입력해 주세요.");
        }
    }
}
