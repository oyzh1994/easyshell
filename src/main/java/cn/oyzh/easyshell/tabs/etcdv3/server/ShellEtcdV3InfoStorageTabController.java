package cn.oyzh.easyshell.tabs.etcdv3.server;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3ServerSnapshot;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Util;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.property.KeyValueProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * etcdv3端点存储与版本标签页控制器
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdV3InfoStorageTabController extends ShellEtcdV3InfoTabController {

    @Override
    protected List<KeyValueProperty<String, Object>> rows(ShellEtcdV3ServerSnapshot snapshot) {
        Long keys = snapshot.getKeyCount();
        long dbUsed = snapshot.getDbSizeInUse();
        long dbTotal = snapshot.getDbSize();
        List<KeyValueProperty<String, Object>> rows = new ArrayList<>();
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3Revision(), String.valueOf(snapshot.getRevision())));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3KeyCount(), keys == null ? "—" : String.valueOf(keys)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3DbSizeInUse(), ShellEtcdV3Util.formatSize(dbUsed)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3DbSize(), ShellEtcdV3Util.formatSize(dbTotal)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3DbRatio(),
                dbTotal <= 0 ? "—" : String.format(Locale.ROOT, "%.1f%%", dbUsed * 100.0 / dbTotal)));
        return rows;
    }
}