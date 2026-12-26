package cn.oyzh.easyshell.dto.etcdv3;

import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Util;

/**
 * etcdv3键列表表格行
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3KeyItem {

    /**
     * 序号
     */
    private String index;

    /**
     * 键
     */
    private String key;

    /**
     * 值（未加载时为空）
     */
    private String value;

    /**
     * 值大小（未加载时为空）
     */
    private String size;

    /**
     * 创建版本
     */
    private String createRevision;

    /**
     * 修改版本
     */
    private String modRevision;

    /**
     * 版本号
     */
    private String version;

    /**
     * 租约id
     */
    private String lease;

    /**
     * 由键值转换
     *
     * @param index        序号
     * @param kv           键值
     * @param valuesLoaded 是否包含值
     * @return 表格行
     */
    public static ShellEtcdV3KeyItem from(int index, ShellEtcdV3KV kv, boolean valuesLoaded) {
        ShellEtcdV3KeyItem item = new ShellEtcdV3KeyItem();
        item.index = String.valueOf(index);
        if (kv == null) {
            return item;
        }
        item.key = kv.keyText();
        item.value = valuesLoaded ? kv.valueText() : "";
        item.size = valuesLoaded ? ShellEtcdV3Util.formatSize(kv.valueSize()) : "";
        item.createRevision = String.valueOf(kv.getCreateRevision());
        item.modRevision = String.valueOf(kv.getModRevision());
        item.version = String.valueOf(kv.getVersion());
        item.lease = kv.hasLease() ? kv.getLease() : "—";
        return item;
    }

    /**
     * 获取序号
     *
     * @return 序号
     */
    public String getIndex() {
        return index;
    }

    /**
     * 获取键
     *
     * @return 键
     */
    public String getKey() {
        return key;
    }

    /**
     * 获取值
     *
     * @return 值
     */
    public String getValue() {
        return value;
    }

    /**
     * 获取值大小
     *
     * @return 值大小
     */
    public String getSize() {
        return size;
    }

    /**
     * 获取创建版本
     *
     * @return 创建版本
     */
    public String getCreateRevision() {
        return createRevision;
    }

    /**
     * 获取修改版本
     *
     * @return 修改版本
     */
    public String getModRevision() {
        return modRevision;
    }

    /**
     * 获取版本号
     *
     * @return 版本号
     */
    public String getVersion() {
        return version;
    }

    /**
     * 获取租约id
     *
     * @return 租约id
     */
    public String getLease() {
        return lease;
    }
}