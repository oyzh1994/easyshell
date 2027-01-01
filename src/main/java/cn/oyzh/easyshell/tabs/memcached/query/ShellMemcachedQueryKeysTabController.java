package cn.oyzh.easyshell.tabs.memcached.query;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedKeyItem;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * memcached查询键列表内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryKeysTabController extends RichTabController {

    /**
     * 键列表表格
     */
    @FXML
    private FXTableView<ShellMemcachedKeyItem> keyTable;

    /**
     * 初始化键列表数据
     *
     * @param keys 键列表
     */
    public void init(List<ShellMemcachedKeyItem> keys) {
        List<ShellMemcachedKeyItem> data = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(keys)) {
            data.addAll(keys);
        }
        this.keyTable.setItem(data);
    }
}
