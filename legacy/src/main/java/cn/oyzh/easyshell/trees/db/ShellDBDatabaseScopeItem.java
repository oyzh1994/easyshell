// 该标记接口已由 ShellDBScopeItem#dbName() 默认方法取代，
// 按项目约定「旧代码先整段注释、测试稳定后统一清理」保留原文，勿再实现。
//package cn.oyzh.easyshell.trees.db;
//
///**
// * 数据库层级标记
// * <p>
// * 供没有独立数据库节点、但需要向子节点提供库名称的树使用（如 H2 单库多模式）。
// * 实现该接口的节点会作为 {@link ShellDBTreeItem#dbName()} 的查找依据。
// *
// * @author oyzh
// * @since 2026-12-05
// */
//public interface ShellDBDatabaseScopeItem {
//
//    /**
//     * 获取数据库名称
//     *
//     * @return 数据库名称
//     */
//    String databaseName();
//}
