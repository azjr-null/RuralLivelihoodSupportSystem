package rlsms.net;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Sends a report to the CentralReportServer and returns the acknowledgement line. */
public final class ReportClient {
    private ReportClient() { }

    public static String send(String host, int port, String report, int timeoutMillis) throws IOException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMillis);
            socket.setSoTimeout(timeoutMillis);
            PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            for (String line : report.split("\n")) out.println(line);
            out.println(CentralReportServer.END_MARKER);
            out.flush();
            String ack = in.readLine();
            if (ack == null) throw new IOException("Server closed connection without acknowledgement");
            return ack;
        }
    }
}
