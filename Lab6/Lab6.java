package Lab6;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.net.Socket;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

public class Lab6 extends JFrame {
    private static final int PORT_2 = 19002;
    private static final int PORT_3 = 19003;

    private final JTextArea logArea = new JTextArea();
    private Process process2;
    private Process process3;

    public Lab6() {
        setTitle("Lab6 — Менеджер системи");
        setSize(460, 340);
        setLocation(50, 100);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        JMenuBar bar = new JMenuBar();
        JMenu menu = new JMenu("Робота");
        JMenuItem runItem = new JMenuItem("Ввести параметри та виконати...");
        JMenuItem exitItem = new JMenuItem("Вихід");

        runItem.addActionListener(e -> openDialog());
        exitItem.addActionListener(e -> closeAll());

        menu.add(runItem);
        menu.addSeparator();
        menu.add(exitItem);
        bar.add(menu);
        setJMenuBar(bar);

        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        logArea.setText("Готово. Оберіть: Робота -> Ввести параметри та виконати...\n\n");
        add(new JScrollPane(logArea));

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeAll();
            }
        });
    }

    private void openDialog() {
        JDialog d = new JDialog(this, "Параметри матриці", true);
        d.setSize(330, 190);
        d.setLocationRelativeTo(this);
        d.setLayout(new GridLayout(4, 2, 8, 8));

        JTextField fN = new JTextField("3");
        JTextField fMin = new JTextField("-10");
        JTextField fMax = new JTextField("10");

        d.add(new JLabel("  Розмірність n:"));
        d.add(fN);
        d.add(new JLabel("  Мінімум Min:"));
        d.add(fMin);
        d.add(new JLabel("  Максимум Max:"));
        d.add(fMax);

        JButton ok = new JButton("Так");
        JButton cancel = new JButton("Відміна");

        ok.addActionListener(e -> {
            try {
                int n = Integer.parseInt(fN.getText().trim());
                int min = Integer.parseInt(fMin.getText().trim());
                int max = Integer.parseInt(fMax.getText().trim());
                if (n <= 0 || n > 10 || min > max) {
                    JOptionPane.showMessageDialog(d, "Перевірте коректність параметрів!");
                    return;
                }
                d.dispose();
                new Thread(() -> runScenario(n, min, max)).start();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(d, "Введіть цілі числа!");
            }
        });

        cancel.addActionListener(e -> d.dispose());
        d.add(ok);
        d.add(cancel);
        d.setVisible(true);
    }

    private void runScenario(int n, int min, int max) {
        try {
            if (!isProcessAlive(process2) && !isPortAlive(PORT_2)) {
                log("1. Запуск окремого процесу Object2...");
                process2 = startComponentProcess("Lab6.Object2", PORT_2);
                waitPort(PORT_2);
                log("   Object2 запущено (PID=" + process2.pid() + ").");
            } else {
                log("1. Object2 вже запущено.");
            }

            log("2. Надсилання параметрів (" + n + ", " + min + ", " + max + ") до Object2...");
            log("   Відповідь Object2: " + send(PORT_2, "GEN " + n + " " + min + " " + max));

            if (!isProcessAlive(process3) && !isPortAlive(PORT_3)) {
                log("3. Запуск окремого процесу Object3...");
                process3 = startComponentProcess("Lab6.Object3", PORT_3);
                waitPort(PORT_3);
                log("   Object3 запущено (PID=" + process3.pid() + ").");
            } else {
                log("3. Object3 вже запущено.");
            }

            log("4. Запит на зчитування Clipboard та обчислення детермінанта...");
            log("   Відповідь Object3: " + send(PORT_3, "CALC"));
            log("Сеанс завершено.\n");
        } catch (Exception ex) {
            log("Помилка: " + ex.getMessage() + "\n");
        }
    }

    private Process startComponentProcess(String mainClass, int port) throws IOException {
        String javaBin = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").toLowerCase().contains("win") ? "java.exe" : "java")
                .toString();
        String classpath = System.getProperty("java.class.path");

        ProcessBuilder pb = new ProcessBuilder(
                javaBin,
                "-cp", classpath,
                mainClass,
                String.valueOf(port)
        );
        pb.redirectErrorStream(true);
        return pb.start();
    }

    private boolean isProcessAlive(Process p) {
        return p != null && p.isAlive();
    }

    private boolean isPortAlive(int port) {
        try (Socket s = new Socket("127.0.0.1", port)) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private void waitPort(int port) throws InterruptedException {
        for (int i = 0; i < 100; i++) {
            if (isPortAlive(port)) return;
            Thread.sleep(100);
        }
        throw new RuntimeException("Не вдалося дочекатися запуску на порту " + port);
    }

    private String send(int port, String msg) throws IOException {
        try (Socket s = new Socket("127.0.0.1", port);
             PrintWriter out = new PrintWriter(s.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()))) {
            out.println(msg);
            return in.readLine();
        }
    }

    private void stopChildProcess(Process p, int port) {
        try {
            if (isPortAlive(port)) {
                send(port, "EXIT");
            }
        } catch (IOException ignored) {
        }

        if (p != null && p.isAlive()) {
            try {
                if (!p.waitFor(1500, TimeUnit.MILLISECONDS)) {
                    p.destroy();
                    if (!p.waitFor(1000, TimeUnit.MILLISECONDS)) {
                        p.destroyForcibly();
                    }
                }
            } catch (InterruptedException ignored) {
                p.destroyForcibly();
                Thread.currentThread().interrupt();
            }
        }
    }

    private void closeAll() {
        stopChildProcess(process2, PORT_2);
        stopChildProcess(process3, PORT_3);
        dispose();
        System.exit(0);
    }

    private void log(String text) {
        SwingUtilities.invokeLater(() -> logArea.append(text + "\n"));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Lab6().setVisible(true));
    }
}