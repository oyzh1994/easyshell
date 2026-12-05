package cn.oyzh.easyshell.test.projectcover;

import cn.oyzh.fx.plus.util.FXCoverChecker;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.application.Application;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.net.URISyntaxException;

/**
 * easyshell 界面覆盖率检查的启动程序
 *
 * @author oyzh
 * @since 2026-09-06
 */
public class EasyShellCoverStarter extends Application {

    /**
     * 程序入口
     *
     * @param args 参数
     * @throws URISyntaxException 异常
     */
    public static void main(String[] args) throws URISyntaxException {
        launch(EasyShellCoverStarter.class, args);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        StageManager.setPrimaryStage(primaryStage);
        FXCoverChecker coverChecker = new FXCoverChecker();
        coverChecker.setProjectPath(EasyShellCoverStarter.class.getResource("").toExternalForm());
        coverChecker.tabCheck();
        coverChecker.viewCheck();
        coverChecker.popupCheck();

        for (Class<?> aClass : coverChecker.getClasses()) {
            StageAttribute attribute = aClass.getAnnotation(StageAttribute.class);
            if (attribute == null) {
                continue;
            }
            if (attribute.modality()== Modality.NONE) {
                System.out.println(aClass.getName());
            }
        }

        StageManager.exit();
    }
}
