import com.comsol.model.*;
import com.comsol.model.util.*;

public class ComsolManager {

    public static void setupParameters(Model model) {
        ModelParam p = model.param();
        p.set("E0", String.valueOf(Params.E));
        p.set("nu", String.valueOf(Params.NU));
        p.set("matd", String.valueOf(Params.MATD));
        p.set("matw", String.valueOf(Params.MATW));
        
        // Lame coefficients
        p.set("lambda", "nu*E0/((1+nu)*(1-2*nu))");
        p.set("mu", "E0/(2*(1+nu))");
        
        // Topological derivative coefficients
        p.set("A2", "15*(1-nu)/(2*(1+nu)*(7-5*nu))");
        p.set("A1", "(-3*(1-nu)/(2*(1+nu)*(7-5*nu)))*((1-14*nu+15*nu^2)/(1-2*nu)^2)");
        
        p.set("tau", String.valueOf(Params.TAU));
        p.set("L_param", String.valueOf(Params.L));
        p.set("dt", String.valueOf(Params.DT));
        p.set("CdF", String.valueOf(Params.CDF));
        
        // ★修正：謎の L を削除したのだ
        
        p.set("LagGv", "0.0"); 
        p.set("AbsTd1", "1.0");
    }

    public static void createGeometry(Model model) {
        model.component().create("comp1", true);
        GeomSequence geom = model.component("comp1").geom().create("geom1", 2);
        
        geom.create("r1", "Rectangle").set("size", new String[]{"1.0", "0.44"}).set("pos", new String[]{"0.0", "0.0"});
        geom.create("r2", "Rectangle").set("size", new String[]{"1.0", "0.12"}).set("pos", new String[]{"0.0", "0.44"});
        geom.create("r3", "Rectangle").set("size", new String[]{"1.0", "0.44"}).set("pos", new String[]{"0.0", "0.56"});
        geom.run();
    }

    public static void setupVariables(Model model) {
        VariableFeature var = model.component("comp1").variable().create("var1");
        
        var.set("phi", "1.0"); 
        var.set("phi_old", "1.0"); // ★修正：RDEで使うために追加したのだ
        
        String chi = "(0.5+phi/matw*(15/16-phi^2/matw^2*(5/8-3/16*phi^2/matw^2)))*(phi>=-matw)*(phi<=matw)+1*(phi>matw)";
        var.set("chi", chi);
        var.set("chiP", "(1-matd)*chi+matd");
        
        String chiV = "(0.5+phi*(15/16-phi^2*(5/8-3/16*phi^2)))*(phi>=-1.0)*(phi<=1.0)+1*(phi>1.0)";
        var.set("chiV", chiV);

        var.set("ex", "ux"); 
        var.set("ey", "vy"); 
        var.set("exy", "uy+vx");
        var.set("Td1", "((A1*(ex+ey)^2 + 2*A2*(ex^2 + ey^2 + 0.5*exy^2))) * E0 * chiP");
    }

    public static void setupPhysics(Model model) {
        Physics solid = model.component("comp1").physics().create("solid", "SolidMechanics", "geom1");
        solid.feature("mmm1").set("youngsmodulus", "E0*chiP");
        solid.feature("mmm1").set("poissonsratio", "nu");
        
        // ★修正：配列 new int[]{} を使うのが COMSOL API のお作法なのだ
        solid.feature().create("fix1", "Fixed", 1).selection().set(new int[]{1}); 
        
        PhysicsFeature load = solid.feature().create("load1", "BoundaryLoad", 1);
        load.selection().set(new int[]{6});
        load.set("FperArea", new String[]{"0", "-1.0"});

        Physics pde = model.component("comp1").physics().create("c", "CoefficientFormPDE", "geom1");
        pde.field("dimensionless").field("phi");
        pde.feature("cve1").set("f", "(CdF*(Td1/AbsTd1 - LagGv) + phi_old/dt)");
        pde.feature("cve1").set("c", "tau*L_param^2");
        pde.feature("cve1").set("a", "1/dt");
        
        // ★修正：こちらも配列で指定するのだ
        pde.feature().create("dir1", "DirichletBoundaryCondition", 1).selection().set(new int[]{6});
        pde.feature("dir1").set("r", "1.0");
    }
}