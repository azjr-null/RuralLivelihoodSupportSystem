package rlsms;

import rlsms.net.CentralReportServer;
import rlsms.ui.RuralLivelihoodAppGUI;
import javax.swing.SwingUtilities;

/**
 * Entry point.
 *   (no args)  launch the Swing desktop application
 *   --demo     run the 8 integrated test cases in the console
 *   --server   run only the CentralReportServer on port 5050
 */
public final class Main {
    private Main() { }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equalsIgnoreCase("--demo")) {
            System.exit(TestRunner.runAll());
        } else if (args.length > 0 && args[0].equalsIgnoreCase("--server")) {
            CentralReportServer server = new CentralReportServer(CentralReportServer.DEFAULT_PORT);
            server.start();
            System.out.println("CentralReportServer listening on port " + server.getPort() + " (Ctrl+C to stop)");
            Thread.currentThread().join();
        } else {
            SwingUtilities.invokeLater(() -> new RuralLivelihoodAppGUI().setVisible(true));
        }
    }
}
