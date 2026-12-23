package cn.oyzh.easyshell.tabs.duckdb.home;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.duckdb.ShellDuckdbHelper;
import cn.oyzh.easyshell.tabs.duckdb.ShellDuckdbTabPane;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Duckdb 主页标签页控制器。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellDuckdbHomeTabController extends RichTabController implements Initializable {

    /**
     * 类型
     */
    @FXML
    private FXLabel type;

    /**
     * 版本
     */
    @FXML
    private FXLabel version;

    /**
     * 文件路径
     */
    @FXML
    private FXLabel filePath;

    /**
     * 文件格式
     */
    @FXML
    private FXLabel fileFormat;

    /**
     * 文件大小
     */
    @FXML
    private FXLabel fileSize;

    /**
     * 修改时间
     */
    @FXML
    private FXLabel modifiedTime;

    /**
     * 只读状态
     */
    @FXML
    private FXLabel readOnly;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.tabPaneProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue instanceof ShellDuckdbTabPane tabPane) {
                if (tabPane.getClient() != null) {
                    this.initInfo(tabPane.getClient());
                } else {
                    tabPane.clientProperty().addListener((observable1, oldValue1, newValue1) -> {
                        if (newValue1 != null) {
                            this.initInfo(newValue1);
                        }
                    });
                }
            }
        });
        super.flushTab();
    }

    /**
     * 初始化信息
     *
     * @param client 客户端
     */
    private void initInfo(ShellDuckdbClient client) {
        try {
            if (client.isClosed()) {
                return;
            }
            this.type.text(client.selectProduct());
            this.version.text(client.selectVersion());
            String path = ShellDuckdbHelper.connConfig(client.getShellConnect()).getFilePath();
            this.filePath.text(path);
            this.fileFormat.text(ShellDuckdbHelper.fileFormat(path));
            Path file = path == null ? null : Path.of(path);
            if (file != null && Files.isRegularFile(file)) {
                this.fileSize.text(NumberUtil.formatSize(Files.size(file), 2));
                this.modifiedTime.text(DateHelper.formatDateTime(Files.getLastModifiedTime(file).toInstant()));
            } else {
                this.fileSize.text("");
                this.modifiedTime.text("");
            }
            this.readOnly.text(String.valueOf(client.isReadonly()));
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }
}
