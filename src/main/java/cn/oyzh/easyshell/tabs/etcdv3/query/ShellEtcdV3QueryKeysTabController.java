package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KeyItem;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3查询键列表内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryKeysTabController extends RichTabController {

    /**
     * 键列表表格
     */
    @FXML
    private FXTableView<ShellEtcdV3KeyItem> keyTable;

    /**
     * 初始化键列表数据
     *
     * @param kvs          键值列表
     * @param valuesLoaded 是否包含值
     */
    public void init(List<ShellEtcdV3KV> kvs, boolean valuesLoaded) {
        List<ShellEtcdV3KeyItem> data = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(kvs)) {
            int index = 1;
            for (ShellEtcdV3KV kv : kvs) {
                data.add(ShellEtcdV3KeyItem.from(index++, kv, valuesLoaded));
            }
        }
        this.keyTable.setItem(data);
    }
}