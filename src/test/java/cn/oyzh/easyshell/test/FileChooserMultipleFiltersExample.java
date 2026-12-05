package cn.oyzh.easyshell.test;

import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import cn.oyzh.fx.plus.chooser.FileExtensionFilter;
import javafx.application.Application;
import javafx.stage.Stage;
import java.io.File;
import java.util.List;

/**
 * JavaFX 文件选择器多过滤器的演示程序
 *
 * @author oyzh
 * @since 2025-03-28
 */
public class FileChooserMultipleFiltersExample extends Application {

    @Override
    public void start(Stage primaryStage) {
        // 显示文件选择对话框并获取用户选择的文件
        List<File> selectedFile = FXChooserHelper.chooseMultiple("选择图片文件",
                List.of(new FileExtensionFilter("PNG图片", "*.jpeg", "*.png"),
                        new FileExtensionFilter("JPEG图片", "*.jpg", "*.jpeg")),
                primaryStage);

        if (selectedFile != null) {
            // 处理用户选择的文件
            System.out.println("选择的文件: " + selectedFile.getFirst().getAbsolutePath());
        } else {
            System.out.println("未选择文件");
        }
    }

    /**
     * 程序入口
     *
     * @param args 参数
     */
    public static void main(String[] args) {
        launch(args);
    }

    public static class FileChooserMultipleFiltersExampleApp{

        /**
         * 程序入口
         *
         * @param args 参数
         */
        public static void main(String[] args) {
            System.setProperty("javafx.embed.singleThread", "true");

            FileChooserMultipleFiltersExample.main(args);
        }
    }
}