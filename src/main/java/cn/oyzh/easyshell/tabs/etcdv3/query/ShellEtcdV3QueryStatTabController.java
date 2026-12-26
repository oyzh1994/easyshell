package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Util;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.property.KeyValueProperty;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3查询状态内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryStatTabController extends RichTabController {

    /**
     * 状态表格
     */
    @FXML
    private FXTableView<KeyValueProperty<String, Object>> statTable;

    /**
     * 初始化状态数据
     *
     * @param kv       键值
     * @param leaseTtl 关联租约的剩余TTL（秒），小于0表示未获取或无租约
     */
    public void init(ShellEtcdV3KV kv, long leaseTtl) {
        List<KeyValueProperty<String, Object>> data = new ArrayList<>();
        if (kv != null) {
            data.add(KeyValueProperty.of(I18nHelper.key(), kv.keyText()));
            data.add(KeyValueProperty.of(ShellI18nHelper.etcdv3QueryValueSize(), ShellEtcdV3Util.formatSize(kv.valueSize())));
            data.add(KeyValueProperty.of(ShellI18nHelper.etcdv3CreateRevision(), kv.getCreateRevision()));
            data.add(KeyValueProperty.of(ShellI18nHelper.etcdv3ModRevision(), kv.getModRevision()));
            data.add(KeyValueProperty.of(ShellI18nHelper.etcdv3KeyVersion(), kv.getVersion()));
            data.add(KeyValueProperty.of(ShellI18nHelper.etcdv3KeyLease(), kv.hasLease() ? kv.getLease() : "—"));
            if (kv.hasLease()) {
                data.add(KeyValueProperty.of(ShellI18nHelper.etcdv3QueryRemainingTtl(), leaseTtl >= 0 ? leaseTtl : "—"));
            }
        }
        this.statTable.setItem(data);
    }
}