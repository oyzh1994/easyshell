package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKeyItem;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd查询键列表内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryKeysTabController extends RichTabController {

    /**
     * 键列表表格
     */
    @FXML
    private FXTableView<ShellEtcdKeyItem> keyTable;

    /**
     * 初始化键列表数据
     *
     * @param kvs          键值列表
     * @param valuesLoaded 是否包含值
     */
    public void init(List<ShellEtcdKV> kvs, boolean valuesLoaded) {
        List<ShellEtcdKeyItem> data = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(kvs)) {
            int index = 1;
            for (ShellEtcdKV kv : kvs) {
                data.add(ShellEtcdKeyItem.from(index++, kv, valuesLoaded));
            }
        }
        this.keyTable.setItem(data);
    }
}