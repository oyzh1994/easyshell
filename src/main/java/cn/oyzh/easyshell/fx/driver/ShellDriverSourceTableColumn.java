package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.table.FXTableCell;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * 驱动列表来源列：区分远程安装、本地导入与随应用内置。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverSourceTableColumn extends FXTableColumn<ShellDriverItem, String> {

    /**
     * 构造ShellDriverSourceTableColumn实例
     */
    public ShellDriverSourceTableColumn() {
        this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getSourceText()));
        this.setCellFactory(column -> new FXTableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                super.setText(empty || item == null ? null : ShellI18nHelper.driverSource(item));
            }
        });
    }
}
