package cn.oyzh.easyshell.tabs.etcd.server;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdServerSnapshot;
import cn.oyzh.easyshell.etcd.ShellEtcdUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.property.KeyValueProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * etcd端点存储与版本标签页控制器
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdInfoStorageTabController extends ShellEtcdInfoTabController {

    @Override
    protected List<KeyValueProperty<String, Object>> rows(ShellEtcdServerSnapshot snapshot) {
        Long keys = snapshot.getKeyCount();
        long dbUsed = snapshot.getDbSizeInUse();
        long dbTotal = snapshot.getDbSize();
        List<KeyValueProperty<String, Object>> rows = new ArrayList<>();
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdRevision(), String.valueOf(snapshot.getRevision())));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdKeyCount(), keys == null ? "—" : String.valueOf(keys)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdDbSizeInUse(), ShellEtcdUtil.formatSize(dbUsed)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdDbSize(), ShellEtcdUtil.formatSize(dbTotal)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdDbRatio(),
                dbTotal <= 0 ? "—" : String.format(Locale.ROOT, "%.1f%%", dbUsed * 100.0 / dbTotal)));
        return rows;
    }
}