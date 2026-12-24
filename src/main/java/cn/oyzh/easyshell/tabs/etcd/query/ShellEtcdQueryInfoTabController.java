package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHeader;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import cn.oyzh.easyshell.etcd.ShellEtcdUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.property.KeyValueProperty;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * etcd查询信息内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryInfoTabController extends RichTabController {

    /**
     * 信息表格
     */
    @FXML
    private FXTableView<KeyValueProperty<String, Object>> infoTable;

    /**
     * 初始化信息数据
     *
     * @param data 信息数据
     */
    public void init(List<KeyValueProperty<String, Object>> data) {
        this.infoTable.setItem(data == null ? new ArrayList<>() : data);
    }

    /**
     * 构建端点状态信息行
     *
     * @param endpoint 端点地址
     * @param status   端点状态
     * @return 信息行
     */
    public static List<KeyValueProperty<String, Object>> statusRows(String endpoint, ShellEtcdStatus status) {
        List<KeyValueProperty<String, Object>> data = new ArrayList<>();
        if (status == null) {
            return data;
        }
        ShellEtcdHeader header = status.getHeader();
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdEndpoint(), value(endpoint)));
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdServerVersion(), value(status.getVersion())));
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdClusterId(), header == null ? "—" : value(header.getClusterId())));
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdMemberId(), header == null ? "—" : value(header.getMemberId())));
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdRevision(), header == null ? "—" : header.getRevision()));
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdLeader(), value(status.getLeader())));
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdDbSize(), sizeText(status.getDbSize())));
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdDbSizeInUse(), sizeText(status.getDbSizeInUse())));
        if (status.getDbSize() > 0) {
            data.add(KeyValueProperty.of(ShellI18nHelper.etcdDbRatio(),
                    String.format(Locale.ROOT, "%.1f%%", status.getDbSizeInUse() * 100.0 / status.getDbSize())));
        }
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdRaftTerm(), status.getRaftTerm()));
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdRaftIndex(), status.getRaftIndex()));
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdRaftAppliedIndex(), status.getRaftAppliedIndex()));
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdLearner(),
                status.isLearner() ? ShellI18nHelper.etcdYes() : ShellI18nHelper.etcdNo()));
        return data;
    }

    /**
     * 构建版本信息行
     *
     * @param version 版本信息
     * @return 信息行
     */
    public static List<KeyValueProperty<String, Object>> versionRows(ShellEtcdVersion version) {
        List<KeyValueProperty<String, Object>> data = new ArrayList<>();
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdServerVersion(),
                version == null ? "—" : value(version.getServerVersion())));
        data.add(KeyValueProperty.of(ShellI18nHelper.etcdClusterVersion(),
                version == null ? "—" : value(version.getClusterVersion())));
        return data;
    }

    /**
     * 获取值为空时文本
     *
     * @param text 文本
     * @return 结果
     */
    private static String value(String text) {
        return StringUtil.isBlank(text) ? "—" : text;
    }

    /**
     * 格式化大小文本
     *
     * @param bytes 字节数
     * @return 大小文本
     */
    private static String sizeText(long bytes) {
        return ShellEtcdUtil.formatSize(bytes) + " (" + bytes + " B)";
    }
}