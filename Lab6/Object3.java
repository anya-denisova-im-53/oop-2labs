package Lab6;
import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

public class Object3 extends JFrame {
    private final JTextArea area = new JTextArea();

    public Object3() {
        setTitle("Object3 — Обчислення детермінанта");
        setSize(420, 320);
        setLocation(940, 100);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 14));
        add(new JScrollPane(area));
    }

    private String compute() {
        try {
            String raw = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
            String[] lines = raw.trim().split("\\r?\\n");
            int n = Integer.parseInt(lines[0].trim());
            double[][] a = new double[n][n];

            StringBuilder view = new StringBuilder("Зчитана матриця:\n\n");
            for (int i = 0; i < n; i++) {
                String[] nums = lines[i + 1].trim().split("\\t");
                for (int j = 0; j < n; j++) {
                    a[i][j] = Double.parseDouble(nums[j]);
                    view.append(String.format("%6d", (int) a[i][j]));
                }
                view.append("\n");
            }

            double d = det(a);
            view.append("\nДетермінант det(A) = ").append((long) Math.round(d));

            SwingUtilities.invokeLater(() -> {
                area.setText(view.toString());
                toFront();
            });
            return "DET=" + (long) Math.round(d);
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    private double det(double[][] m) {
        int n = m.length;
        if (n == 1) return m[0][0];
        if (n == 2) return m[0][0] * m[1][1] - m[0][1] * m[1][0];
        double res = 0;
        for (int c = 0; c < n; c++) {
            double[][] sub = new double[n - 1][n - 1];
            for (int i = 1; i < n; i++) {
                for (int j = 0, col = 0; j < n; j++) {
                    if (j != c) sub[i - 1][col++] = m[i][j];
                }
            }
            res += (c % 2 == 0 ? 1 : -1) * m[0][c] * det(sub);
        }
        return res;
    }

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 19003;
        Object3 frame = new Object3();
        SwingUtilities.invokeLater(() -> frame.setVisible(true));

        try (ServerSocket server = new ServerSocket(port)) {
            while (!server.isClosed()) {
                try (Socket s = server.accept();
                     BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                     PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {
                    String line = in.readLine();
                    if (line == null) continue;
                    if (line.equals("CALC")) {
                        out.println(frame.compute());
                    } else if (line.equals("EXIT")) {
                        out.println("BYE");
                        SwingUtilities.invokeLater(frame::dispose);
                        server.close();
                        break;
                    }
                }
            }
        }
    }
}