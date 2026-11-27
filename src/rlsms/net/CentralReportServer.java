package rlsms.net;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Simulated central/block office: receives reports over TCP and acknowledges them. Protocol: lines, ended by "<<END>>". */
public class CentralReportServer {
    public static final int DEFAULT_PORT = 5050;
    public static final String END_MARKER = "<<END>>";
    public static final String ACK = "ACK: REPORT RECEIVED";

    private final int port;
    private ServerSocket serverSocket;
    private volatile boolean running;
    private final List<String> received = Collections.synchronizedList(new ArrayList<>());

    public CentralReportServer(int port) { this.port = port; }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        Thread t = new Thread(this::acceptLoop, "report-server");
        t.setDaemon(true);
        t.start();
    }

    public int getPort() { return serverSocket.getLocalPort(); }
    public boolean isRunning() { return running; }
    public List<String> getReceivedReports() { synchronized (received) { return new ArrayList<>(received); } }

    private void acceptLoop() {
        while (running) {
            try {
                Socket client = serverSocket.accept();
                try (client) {
                    client.setSoTimeout(5000);
                    handle(client);
                } catch (IOException e) {
                    System.err.println("[server] client error: " + e.getMessage());
                }
            } catch (IOException e) {
                if (!running) break;
            }
        }
    }

    private void handle(Socket client) throws IOException {
        BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
        PrintWriter out = new PrintWriter(new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8), true);
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = in.readLine()) != null && !line.equals(END_MARKER)) sb.append(line).append('\n');
        received.add(sb.toString());
        out.println(ACK);
    }

    public void stop() {
        running = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (IOException ignored) { }
    }
}
