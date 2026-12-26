package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Lease;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.property.KeyValueProperty;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3查询租约内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryLeaseTabController extends RichTabController {

    /**
     * 租约信息表格
     */
    @FXML
    private FXTableView<KeyValueProperty<String, Object>> leaseTable;

    /**
     * 关联键表格
     */
    @FXML
    private FXTableView<KeyValueProperty<String, String>> keyTable;

    /**
     * 初始化租约数据
     *
     * @param lease 租约
     */
    public void init(ShellEtcdV3Lease lease) {
        List<KeyValueProperty<String, Object>> info = new ArrayList<>();
        List<KeyValueProperty<String, String>> keys = new ArrayList<>();
        if (lease != null) {
            info.add(KeyValueProperty.of(ShellI18nHelper.etcdv3KeyLease(), lease.getId() == null ? "—" : lease.getId()));
            info.add(KeyValueProperty.of(ShellI18nHelper.etcdv3QueryRemainingTtl(), lease.getTtl()));
            info.add(KeyValueProperty.of(ShellI18nHelper.etcdv3QueryGrantedTtl(), lease.getGrantedTtl()));
            if (CollectionUtil.isNotEmpty(lease.getKeys())) {
                int index = 1;
                for (String key : lease.getKeys()) {
                    keys.add(KeyValueProperty.of(String.valueOf(index++), key));
                }
            }
        }
        this.leaseTable.setItem(info);
        this.keyTable.setItem(keys);
    }
}