import com.comsol.model.*;
import com.comsol.model.util.*;

public class ComsolConnectTest {
    public static void main(String[] args) {
        try {
            ModelUtil.connect("localhost", 2036);
            Model model = ModelUtil.create("TopologyOptimization");

            ComsolManager.setupParameters(model);
            ComsolManager.createGeometry(model);
            ComsolManager.setupVariables(model);
            ComsolManager.setupPhysics(model);

            // ★注目：メッシュの作成
            model.component("comp1").mesh().create("mesh1");
            model.component("comp1").mesh("mesh1").run();

            // ★注目：Studyの作成（1: 固体力学、2: RDE）
            model.study().create("std1");
            model.study("std1").feature().create("stat", "Stationary");
            model.study("std1").feature("stat").set("activate", new String[]{"solid", "on", "c", "off"});

            model.study().create("std2");
            model.study("std2").feature().create("stat", "Stationary");
            model.study("std2").feature("stat").set("activate", new String[]{"solid", "off", "c", "on"});

            // 積分設定
            model.component("comp1").numerical().create("int_vol", "Integration").set("expr", "chiV");
            model.component("comp1").numerical().create("int_absTd1", "Integration").set("expr", "abs(Td1)");

            double lagGv = 0.0;
            double gvMax = Params.GV_MAX;

            for (int iter = 0; iter < Params.MAX_LOOP; iter++) {
                // 1. 弾性解析
                model.study("std1").run();

                // 2. 正規化定数と体積の計算
                // ★注目：どの解(sol1)からデータを取るか明示するのだ
                model.component("comp1").numerical("int_vol").set("data", "dset1");
                model.component("comp1").numerical("int_absTd1").set("data", "dset1");
                
                double vol = model.component("comp1").numerical("int_vol").getReal()[0];
                double absTd1 = model.component("comp1").numerical("int_absTd1").getReal()[0];
                
                // 0除算を防ぐためのお守りなのだ
                if (absTd1 < 1e-10) absTd1 = 1.0;
                model.param().set("AbsTd1", String.valueOf(absTd1));

                // 3. ラグランジュ未定乗数の更新
                double gvEx = (vol / 1.0) - gvMax; 
                double lagGvD = (gvEx < 0) ? -Params.LAG_GV_DOWN * Math.abs(gvEx / gvMax) 
                                           : Params.LAG_GV_UP * Math.abs(gvEx / gvMax);
                lagGv += lagGvD;
                model.param().set("LagGv", String.valueOf(lagGv));

                // 4. RDEによる形状更新
                model.study("std2").run();

                // ★最重要：phi の結果を phi_old にコピーするのだ
                // これにより「今の解」が「次のステップの過去の解」になるのだ
                model.batch("copy_phi").set("type", "solution");
                model.component("comp1").variable("var1").set("phi_old", "withsol('dset2', phi)");
                
                System.out.println("Iter: " + iter + ", Vol: " + String.format("%.4f", vol) + ", Lag: " + String.format("%.4f", lagGv));
            }
            
            // 最後にモデルを保存して確認できるようにするのだ
            model.save("TopologyResult.mph");

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            ModelUtil.disconnect();
        }
    }
}