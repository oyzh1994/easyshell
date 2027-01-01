package cn.oyzh.easyshell.tabs.memcached.query;

import cn.oyzh.easyshell.dto.memcached.ShellMemcachedValue;
import cn.oyzh.easyshell.memcached.ShellMemcachedUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.property.KeyValueProperty;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * memcached查询状态标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryStatTab extends RichTab {

    /**
     * 标题键
     */
    private String title;

    /**
     * 初始化键值状态数据
     *
     * @param value 键值
     */
    public void init(ShellMemcachedValue value) {
        String key = value == null ? "" : value.getKey();
        this.title = ShellI18nHelper.memcachedQueryTabTitle(I18nHelper.stat(), key);
        List<KeyValueProperty<String, Object>> rows = new ArrayList<>();
        if (value != null) {
            rows.add(KeyValueProperty.of(ShellI18nHelper.memcachedQueryKey(), value.getKey()));
            rows.add(KeyValueProperty.of(ShellI18nHelper.memcachedQueryFlags(), value.getFlags()));
            rows.add(KeyValueProperty.of(ShellI18nHelper.memcachedQuerySize(), ShellMemcachedUtil.formatSize(value.valueSize())));
            rows.add(KeyValueProperty.of(ShellI18nHelper.memcachedQueryCas(), value.hasCas() ? value.getCas() : "—"));
            rows.add(KeyValueProperty.of(ShellI18nHelper.memcachedQueryTtl(), value.getTtlSeconds() == null ? "—"
                    : value.getTtlSeconds() < 0 ? ShellI18nHelper.memcachedKeyTtlNever() : ShellMemcachedUtil.formatTtl(value.getTtlSeconds())));
        }
        super.flush();
        this.controller().init(rows);
    }

    /**
     * 初始化统计数据
     *
     * @param title 标题
     * @param stats 统计数据
     */
    public void init(String title, Map<String, String> stats) {
        this.title = ShellI18nHelper.memcachedQueryTabTitle(I18nHelper.stat(), title == null ? "" : title);
        List<KeyValueProperty<String, Object>> rows = new ArrayList<>();
        if (stats != null) {
            stats.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> rows.add(KeyValueProperty.of(entry.getKey(), entry.getValue())));
        }
        super.flush();
        this.controller().init(rows);
    }

    /**
     * 初始化统计行
     *
     * @param title 标题
     * @param rows  统计行
     */
    public void init(String title, List<KeyValueProperty<String, Object>> rows) {
        this.title = ShellI18nHelper.memcachedQueryTabTitle(I18nHelper.stat(), title == null ? "" : title);
        super.flush();
        this.controller().init(rows);
    }

    @Override
    protected String url() {
        return "/tabs/memcached/query/shellMemcachedQueryStatTab.fxml";
    }

    @Override
    protected ShellMemcachedQueryStatTabController controller() {
        return (ShellMemcachedQueryStatTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return this.title;
    }

    @Override
    public void initNode() {
        this.closable(false);
        super.initNode();
    }

    /**
     * 创建memcached查询状态标签页
     *
     * @param value 键值
     * @return memcached查询状态标签页
     */
    public static ShellMemcachedQueryStatTab of(ShellMemcachedValue value) {
        ShellMemcachedQueryStatTab tab = new ShellMemcachedQueryStatTab();
        tab.init(value);
        return tab;
    }

    /**
     * 创建memcached查询统计标签页
     *
     * @param title 标题
     * @param stats 统计数据
     * @return memcached查询统计标签页
     */
    public static ShellMemcachedQueryStatTab of(String title, Map<String, String> stats) {
        ShellMemcachedQueryStatTab tab = new ShellMemcachedQueryStatTab();
        tab.init(title, stats);
        return tab;
    }

    /**
     * 创建memcached查询统计标签页
     *
     * @param title 标题
     * @param rows  统计行
     * @return memcached查询统计标签页
     */
    public static ShellMemcachedQueryStatTab of(String title, List<KeyValueProperty<String, Object>> rows) {
        ShellMemcachedQueryStatTab tab = new ShellMemcachedQueryStatTab();
        tab.init(title, rows);
        return tab;
    }
}
