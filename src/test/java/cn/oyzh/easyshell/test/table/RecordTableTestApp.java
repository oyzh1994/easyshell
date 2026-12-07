package cn.oyzh.easyshell.test.table;

import cn.oyzh.easyshell.fx.db.record.ShellDBRecordTableView;
import cn.oyzh.easyshell.mysql.object.MysqlRecord;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.fx.plus.ext.FXApplication;
import cn.oyzh.fx.plus.theme.ThemeManager;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * MySQL 记录表格视图的测试应用
 *
 * @author oyzh
 * @since 2026-05-29
 */
public class RecordTableTestApp extends FXApplication {

    /**
     * 程序入口
     *
     * @param args 参数
     */
    public static void main(String[] args) {
        launch(RecordTableTestApp.class, args);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        super.start(primaryStage);

        ThemeManager.apply(ThemeManager.defaultTheme);

        FXTabPane tabPane1 = new FXTabPane();
        FXTab tab1 = new FXTab("测试");

        tabPane1.getTabs().add(tab1);

        FXTabPane tabPane2 = new FXTabPane();
        tab1.setContent(tabPane2);

        ShellDBRecordTableView<MysqlRecord> tableView = new ShellDBRecordTableView<MysqlRecord>();

        tableView.getColumns().add(new FXTableColumn<>("列1"));
        tableView.getColumns().add(new FXTableColumn<>("列2"));
        tableView.getColumns().add(new FXTableColumn<>("列3"));
        tableView.getColumns().add(new FXTableColumn<>("列4"));
        tableView.getColumns().add(new FXTableColumn<>("列5"));
        tableView.getColumns().add(new FXTableColumn<>("列6"));

        tabPane2.getTabs().add(new FXTab("内容1"));
        tabPane2.getTabs().add(new FXTab("内容", tableView));


        primaryStage.setScene(new Scene(tabPane1));
        primaryStage.show();

    }

    @Override
    protected void initSystemTray() {

    }

    public static class RecordTableTestAppStarter {

        /**
         * 程序入口
         *
         * @param args 参数
         */
        public static void main(String[] args) {
            RecordTableTestApp.main(args);
        }

    }


}
