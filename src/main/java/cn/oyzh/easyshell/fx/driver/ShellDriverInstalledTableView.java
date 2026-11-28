package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.driver.ShellDriverVersionItem;
import cn.oyzh.fx.plus.controls.table.FXTableView;

/**
 * 已安装驱动版本列表。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverInstalledTableView extends FXTableView<ShellDriverVersionItem> {

    {
        this.setFixedCellSize(48);
        this.getStyleClass().add("driver-table");
        this.getStyleClass().add("driver-installed-table");
    }
}
