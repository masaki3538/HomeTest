public class Params {
    // Solid Mechanics [cite: 18-20]
    public static final double E = 1.0;
    public static final double NU = 0.3;
    public static final double MATD = 1e-3;
    public static final double MATW = 0.5;

    // Optimization [cite: 21, 22]
    public static final int MAX_LOOP = 100;
    public static final double EPS_OPT = 1e-4;
    public static final int FLAG_OPT_MAX = 5;

    // Volume Constraint [cite: 26-28]
    public static final double GV_MAX = 0.4;
    public static final int GV_LOOP = 30;
    public static final double LAG_GV_UP = 0.5;
    public static final double LAG_GV_DOWN = 0.5;

    // Level Set Function [cite: 29-31]
    public static final double L = 1.0;
    public static final double TAU = 1.0e-4;
    public static final double CDF = 0.7;
    public static final double DT = 0.5;

    // Mesh [cite: 24, 25]
    public static final String HMIN = "1.0e-2";
    public static final String HMAX = "3.0e-2";
}