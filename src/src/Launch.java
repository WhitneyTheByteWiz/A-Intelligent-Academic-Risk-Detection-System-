import Dashboard.RiskDashboard;

/** Runs the Swing dashboard by default or the console interface with --console. */
public final class Launch {
    private Launch() {}

    public static void main(String[] args) {
        if (args.length == 0) {
            RiskDashboard.main(args);
        } else if (args.length == 1 && args[0].equals("--console")) {
            main.main(args);
        } else {
            System.out.println("Usage: java -jar Academic-Risk-Detection-System.jar [--console]");
        }
    }
}
