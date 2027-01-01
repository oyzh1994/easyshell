package cn.oyzh.easyshell.tabs.memcached.query;

import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.property.KeyValueProperty;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * memcached查询状态内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryStatTabController extends RichTabController {

    /**
     * 状态表格
     */
    @FXML
    private FXTableView<KeyValueProperty<String, Object>> statTable;

    /**
     * 初始化状态数据
     *
     * @param rows 状态行
     */
    public void init(List<KeyValueProperty<String, Object>> rows) {
        this.statTable.setItem(rows == null ? new ArrayList<>() : rows);
    }
}
