package Lab6;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.net.Socket;

public class Lab6 extends JFrame {
    private static final int PORT_2 = 19002;
    private static final int PORT_3 = 19003;

    private final JTextArea logArea = new JTextArea();

    public Lab6() {
        setTitle("Lab6 — Менеджер системи (Варіант 1)");
        setSize(430, 320);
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
        JDialog d = new JDialog(this, "Параметри матриці (Варіант 1)", true);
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
            if (!isAlive(PORT_2)) {
                log("1. Запуск Object2...");
                new Thread(() -> {
                    try {
                        Object2.main(new String[]{String.valueOf(PORT_2)});
                    } catch (IOException ignored) {
                    }
                }).start();
                waitPort(PORT_2);
            } else {
                log("1. Object2 вже відкрито.");
            }

            log("2. Надсилання параметрів (" + n + ", " + min + ", " + max + ") до Object2...");
            log("   Відповідь Object2: " + send(PORT_2, "GEN " + n + " " + min + " " + max));

            if (!isAlive(PORT_3)) {
                log("3. Запуск Object3...");
                new Thread(() -> {
                    try {
                        Object3.main(new String[]{String.valueOf(PORT_3)});
                    } catch (IOException ignored) {
                    }
                }).start();
                waitPort(PORT_3);
            } else {
                log("3. Object3 вже відкрито.");
            }

            log("4. Запит на зчитування Clipboard та обчислення детермінанта...");
            log("   Відповідь Object3: " + send(PORT_3, "CALC"));
            log("Сеанс завершено.\n");
        } catch (Exception ex) {
            log("Помилка: " + ex.getMessage() + "\n");
        }
    }

    private boolean isAlive(int port) {
        try (Socket s = new Socket("127.0.0.1", port)) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private void waitPort(int port) throws InterruptedException {
        for (int i = 0; i < 100; i++) {
            if (isAlive(port)) return;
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

    private void closeAll() {
        try { if (isAlive(PORT_2)) send(PORT_2, "EXIT"); } catch (IOException ignored) {}
        try { if (isAlive(PORT_3)) send(PORT_3, "EXIT"); } catch (IOException ignored) {}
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