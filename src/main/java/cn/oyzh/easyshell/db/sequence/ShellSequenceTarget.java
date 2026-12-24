package cn.oyzh.easyshell.db.sequence;

import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBScopeTarget;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.sequence.DBSequence;

/**
 * 序列设计目标（模式节点）
 * <p>
 * 公共序列设计页只依赖本接口：序列的查询、创建、修改、删除继续走
 * {@link ShellDBScopeTarget} 已统一的 DBClient 入口；SQL 预览由各方言直接调用
 * 自己的生成器，不引入统一工厂。方言差异（ORDER 支持、新建默认值、
 * restartSupported 等）都收敛在本接口的实现里。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public interface ShellSequenceTarget<C extends ShellBaseClient & DBClient> extends ShellDBScopeTarget<C>, DBDialectObject {

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    String connectName();

    /**
     * 创建一个新的序列对象
     *
     * @return 序列对象
     */
    DBSequence newSequence();

    /**
     * 获取序列分组树节点（新建成功后挂树用）
     *
     * @return 序列分组节点
     */
    ShellDBSequencesTreeItem<?> getSequenceTypeChild();

    /**
     * 序列高级表单字段。
     */
    enum SequenceField {

        /**
         * 最小值。
         */
        MIN,

        /**
         * 最大值。
         */
        MAX,

        /**
         * 当前值/起始值。
         */
        CURRENT,

        /**
         * 递增步长。
         */
        INCREMENT,

        /**
         * 缓存大小。
         */
        CACHE,

        /**
         * 循环选项。
         */
        CYCLE
    }

    /**
     * 是否支持 ORDER 选项
     *
     * @return 是否支持
     */
    default boolean supportsSequenceOrder() {
        return true;
    }

    /**
     * 当前序列是否支持指定高级字段。
     * <p>
     * 部分数据库的不同序列类型支持的字段不同，方言可按序列实例动态隐藏不支持的输入项，
     * 避免用户填写后被服务端静默忽略。
     *
     * @param sequence 序列；新建场景可能为默认对象或 {@code null}
     * @param field    表单字段
     * @return 是否支持
     */
    default boolean supportsSequenceField(DBSequence sequence, SequenceField field) {
        return true;
    }

    /**
     * 是否支持 RESTART 当前值
     *
     * @return 是否支持
     */
    default boolean supportsSequenceRestart() {
        return false;
    }

    /**
     * 新建序列时补方言默认值
     *
     * @param sequence 新序列
     */
    default void applySequenceDefaults(DBSequence sequence) {
    }

    /**
     * 生成创建预览 SQL（由各方言调用自己的生成器）
     *
     * @param param 创建参数
     * @return SQL
     */
    default String createSequenceSql(DBSequenceCreateParam<?> param) {
        throw new UnsupportedOperationException("Sequence create preview is not supported by " + this.getDialect());
    }

    /**
     * 生成修改预览 SQL（由各方言调用自己的生成器）
     *
     * @param param 修改参数
     * @return SQL
     */
    default String alertSequenceSql(DBSequenceAlertParam<?> param) {
        throw new UnsupportedOperationException("Sequence alter preview is not supported by " + this.getDialect());
    }
}
