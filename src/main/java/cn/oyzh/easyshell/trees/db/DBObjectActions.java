package cn.oyzh.easyshell.trees.db;

import cn.oyzh.easyshell.util.db.ShellDB18nHelper;

/**
 * 数据库对象操作回调
 * <p>
 * 由叶子节点实现具体方言行为，菜单拼装与确认流程由公共层负责。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public interface DBObjectActions {

    /**
     * 是否支持指定菜单能力
     *
     * @param capability 菜单能力
     * @return 默认支持，方言可覆盖关闭不存在的入口
     */
    default boolean supports(DBObjectCapability capability) {
        return true;
    }

    /**
     * 打开对象
     */
    void open();

    /**
     * 设计对象
     */
    void design();

    /**
     * 重命名对象
     */
    void rename();

    /**
     * 清空数据
     */
    default void clear() {
    }

    /**
     * 清空数据并重置自增
     */
    default void truncate() {
    }

    /**
     * 删除对象
     */
    void delete();

    /**
     * 转储
     */
    default void dump() {
    }

    /**
     * 导出
     */
    default void export() {
    }

    /**
     * 克隆对象
     *
     * @param includeRecord 是否包含数据（仅表有效）
     */
    void cloneObject(boolean includeRecord);

    /**
     * 克隆表（含数据）的菜单文案
     * <p>
     * 方言可覆盖以保持原有文案。
     *
     * @return 菜单文案
     */
    default String cloneWithDataText() {
        return ShellDB18nHelper.tableTip3();
    }

    /**
     * 克隆表（仅结构）的菜单文案
     * <p>
     * 方言可覆盖以保持原有文案。
     *
     * @return 菜单文案
     */
    default String cloneStructureText() {
        return ShellDB18nHelper.tableTip4();
    }

    /**
     * 查看对象信息
     */
    default void showInfo() {
    }
}
