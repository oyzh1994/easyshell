package cn.oyzh.easyshell.tabs.etcdv3.server;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3ServerSnapshot;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.property.KeyValueProperty;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * etcdv3端点信息标签页控制器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public abstract class ShellEtcdV3InfoTabController extends SubTabController {

    /**
     * 信息表格
     */
    @FXML
    protected FXTableView<KeyValueProperty<String, Object>> infoTable;

    @Override
    public ShellEtcdV3ServerTabController parent() {
        return (ShellEtcdV3ServerTabController) super.parent();
    }

    /**
     * 使用最新快照刷新端点信息
     *
     * @param snapshot 快照
     */
    public void update(ShellEtcdV3ServerSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        render(this.infoTable, this.rows(snapshot));
    }

    /**
     * 构建信息行
     *
     * @param snapshot 快照
     * @return 信息行
     */
    protected abstract List<KeyValueProperty<String, Object>> rows(ShellEtcdV3ServerSnapshot snapshot);

    /**
     * 渲染表格内容
     *
     * @param table 表格
     * @param rows  数据行
     */
    protected static void render(FXTableView<KeyValueProperty<String, Object>> table, List<KeyValueProperty<String, Object>> rows) {
        if (table == null) {
            return;
        }
        ObservableList<KeyValueProperty<String, Object>> items = table.getItems();
        if (items.size() != rows.size()) {
            items.setAll(rows);
            return;
        }
        boolean changed = false;
        for (int i = 0; i < rows.size(); i++) {
            KeyValueProperty<String, Object> item = items.get(i);
            KeyValueProperty<String, Object> row = rows.get(i);
            if (!Objects.equals(item.getKey(), row.getKey())) {
                items.setAll(rows);
                return;
            }
            if (!Objects.equals(item.getValue(), row.getValue())) {
                item.setValue(row.getValue());
                changed = true;
            }
        }
        if (changed) {
            table.refresh();
        }
    }

    /**
     * 获取值为空时文本
     *
     * @param text 文本
     * @return 结果
     */
    protected static String value(String text) {
        return text == null || text.isEmpty() ? "—" : text;
    }

    /**
     * 格式化毫秒
     *
     * @param value 毫秒
     * @return 文本
     */
    protected static String formatMillis(double value) {
        if (!Double.isFinite(value)) {
            return "—";
        }
        if (Math.abs(value) >= 100) {
            return String.format(Locale.ROOT, "%.0f ms", value);
        }
        if (Math.abs(value) >= 10) {
            return String.format(Locale.ROOT, "%.1f ms", value);
        }
        return String.format(Locale.ROOT, "%.2f ms", value);
    }
}