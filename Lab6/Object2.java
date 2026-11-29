package Lab6;
import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Random;

public class Object2 extends JFrame {
    private final JTextArea area = new JTextArea();

    public Object2() {
        setTitle("Object2 — Генератор матриці");
        setSize(420, 320);
        setLocation(500, 100);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 14));
        add(new JScrollPane(area));
    }

    private String generate(int n, int min, int max) {
        Random rnd = new Random();
        StringBuilder clip = new StringBuilder(n + "\n");
        StringBuilder view = new StringBuilder("Матриця " + n + "x" + n + ":\n\n");

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                int val = rnd.nextInt(max - min + 1) + min;
                clip.append(val).append(j < n - 1 ? "\t" : "");
                view.append(String.format("%6d", val));
            }
            clip.append("\n");
            view.append("\n");
        }

        Toolkit.getDefaultToolkit().getSystemClipboard()
               .setContents(new StringSelection(clip.toString()), null);

        SwingUtilities.invokeLater(() -> {
            area.setText(view.toString());
            toFront();
        });
        return "OK";
    }

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 19002;
        Object2 frame = new Object2();
        SwingUtilities.invokeLater(() -> frame.setVisible(true));

        try (ServerSocket server = new ServerSocket(port)) {
            while (!server.isClosed()) {
                try (Socket s = server.accept();
                     BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                     PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {
                    String line = in.readLine();
                    if (line == null) continue;
                    if (line.startsWith("GEN ")) {
                        String[] p = line.split(" ");
                        out.println(frame.generate(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])));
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