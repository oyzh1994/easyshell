package cn.oyzh.easyshell.trees.db;

/**
 * 数据库作用域节点
 * <p>
 * 根节点、数据库节点与模式节点通过该接口回答自身所处的作用域维度：
 * {@link #scopeName()} 必须自报本节点名称，{@link #dbName()} 与 {@link #schema()}
 * 表示本节点自身拥有的库维度与模式维度，没有该维度时返回 {@code null}，
 * 由 {@code ShellDBTreeItem} 继续向上查找。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public interface ShellDBScopeItem {

    /**
     * 获取作用域名称
     * <p>
     * 实现者必须自报本节点名称，不得依赖父链查找。
     *
     * @return 作用域名称
     */
    String scopeName();

    /**
     * 获取本节点自身的库名称
     * <p>
     * 只有库维度（含无独立数据库节点的 H2、SQLite 根节点）返回名称；
     * 模式节点返回 {@code null}，由上层库节点或根节点回答。
     *
     * @return 库名称，本层无库维度时返回null
     */
    default String dbName() {
        return null;
    }

    /**
     * 获取本节点自身的模式名称
     * <p>
     * 只有模式维度（含单库多模式的 H2 根节点）返回名称；
     * 库节点与无模式维度的方言返回 {@code null}。
     *
     * @return 模式名称，本层无模式维度时返回null
     */
    default String schema() {
        return null;
    }

    /**
     * 获取数据工作流作用域名称
     * <p>
     * 数据导入、导出、转储等页面按「作用域」定位对象：库级方言取库名，模式级方言取模式名，
     * 库与模式分层的方言（PostgreSQL、SQL Server）取「库.模式」。
     * 默认取本节点拥有的模式维度，没有模式维度时取库维度；分层方言在模式节点覆写。
     *
     * @return 作用域名称，本层无法确定时返回null
     */
    default String dataScope() {
        String schema = this.schema();
        return schema == null ? this.dbName() : schema;
    }

}
