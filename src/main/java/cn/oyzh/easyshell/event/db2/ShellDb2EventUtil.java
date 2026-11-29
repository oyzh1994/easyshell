package cn.oyzh.easyshell.event.db2;

import cn.oyzh.easyshell.db2.function.Db2Function;
import cn.oyzh.easyshell.db2.procedure.Db2Procedure;
import cn.oyzh.easyshell.db2.schema.Db2Schema;
import cn.oyzh.easyshell.db2.sequence.Db2Sequence;
import cn.oyzh.easyshell.db2.table.Db2Table;
import cn.oyzh.easyshell.db2.view.Db2View;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.db2.function.ShellDb2FunctionDesignEvent;
import cn.oyzh.easyshell.event.db2.function.ShellDb2FunctionDroppedEvent;
import cn.oyzh.easyshell.event.db2.function.ShellDb2FunctionRenamedEvent;
import cn.oyzh.easyshell.event.db2.procedure.ShellDb2ProcedureDesignEvent;
import cn.oyzh.easyshell.event.db2.procedure.ShellDb2ProcedureDroppedEvent;
import cn.oyzh.easyshell.event.db2.procedure.ShellDb2ProcedureRenamedEvent;
import cn.oyzh.easyshell.event.db2.query.ShellDb2QueryAddEvent;
import cn.oyzh.easyshell.event.db2.query.ShellDb2QueryDeletedEvent;
import cn.oyzh.easyshell.event.db2.query.ShellDb2QueryOpenEvent;
import cn.oyzh.easyshell.event.db2.query.ShellDb2QueryRenamedEvent;
import cn.oyzh.easyshell.event.db2.schema.ShellDb2SchemaAddedEvent;
import cn.oyzh.easyshell.event.db2.schema.ShellDb2SchemaClosedEvent;
import cn.oyzh.easyshell.event.db2.schema.ShellDb2SchemaDroppedEvent;
import cn.oyzh.easyshell.event.db2.schema.ShellDb2SchemaUpdatedEvent;
import cn.oyzh.easyshell.event.db2.sequence.ShellDb2SequenceDesignEvent;
import cn.oyzh.easyshell.event.db2.sequence.ShellDb2SequenceDroppedEvent;
import cn.oyzh.easyshell.event.db2.sequence.ShellDb2SequenceRenamedEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableAlertedEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableClearedEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableDesignEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableDroppedEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableOpenEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableRenamedEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableTruncatedEvent;
import cn.oyzh.easyshell.event.db2.terminal.ShellDb2TerminalOpenEvent;
import cn.oyzh.easyshell.event.db2.view.ShellDb2ViewAlertedEvent;
import cn.oyzh.easyshell.event.db2.view.ShellDb2ViewDesignEvent;
import cn.oyzh.easyshell.event.db2.view.ShellDb2ViewDroppedEvent;
import cn.oyzh.easyshell.event.db2.view.ShellDb2ViewOpenEvent;
import cn.oyzh.easyshell.event.db2.view.ShellDb2ViewRenamedEvent;
import cn.oyzh.easyshell.trees.db2.function.ShellDb2FunctionTreeItem;
import cn.oyzh.easyshell.trees.db2.procedure.ShellDb2ProcedureTreeItem;
import cn.oyzh.easyshell.trees.db2.query.ShellDb2QueryTreeItem;
import cn.oyzh.easyshell.trees.db2.root.ShellDb2RootTreeItem;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.easyshell.trees.db2.sequence.ShellDb2SequenceTreeItem;
import cn.oyzh.easyshell.trees.db2.table.ShellDb2TableTreeItem;
import cn.oyzh.easyshell.trees.db2.view.ShellDb2ViewTreeItem;
import cn.oyzh.event.EventUtil;

/**
 * Db2数据库事件工具类，用于发布Db2相关事件
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2EventUtil {

    /**
     * 表打开事件
     *
     * @param item   表节点
     * @param dbItem 数据库节点
     */
    public static void tableOpen(ShellDb2TableTreeItem item, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2TableOpenEvent event = new ShellDb2TableOpenEvent();
        event.data(item);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 表结构变更事件
     *
     * @param tableName 表名称
     * @param dbItem    数据库节点
     */
    public static void tableAlerted(String tableName, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2TableAlertedEvent event = new ShellDb2TableAlertedEvent();
        event.data(tableName);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 表重命名事件
     *
     * @param tableName    表名称
     * @param newTableName 新表名称
     * @param dbItem       数据库节点
     */
    public static void tableRenamed(String tableName, String newTableName, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2TableRenamedEvent event = new ShellDb2TableRenamedEvent();
        event.setDbItem(dbItem);
        event.data(tableName);
        event.setNewTableName(newTableName);
        EventUtil.post(event);
    }

    /**
     * 视图重命名事件
     *
     * @param viewName    视图名称
     * @param newViewName 新视图名称
     * @param dbItem      数据库节点
     */
    public static void viewRenamed(String viewName, String newViewName, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2ViewRenamedEvent event = new ShellDb2ViewRenamedEvent();
        event.setDbItem(dbItem);
        event.data(viewName);
        event.setNewViewName(newViewName);
        EventUtil.post(event);
    }

    /**
     * 函数重命名事件
     *
     * @param functionName    函数名称
     * @param newFunctionName 新函数名称
     * @param dbItem          数据库节点
     */
    public static void functionRenamed(String functionName, String newFunctionName, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2FunctionRenamedEvent event = new ShellDb2FunctionRenamedEvent();
        event.setDbItem(dbItem);
        event.data(functionName);
        event.setNewFunctionName(newFunctionName);
        EventUtil.post(event);
    }

    /**
     * 存储过程重命名事件
     *
     * @param procedureName    存储过程名称
     * @param newProcedureName 新存储过程名称
     * @param dbItem           数据库节点
     */
    public static void procedureRenamed(String procedureName, String newProcedureName, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2ProcedureRenamedEvent event = new ShellDb2ProcedureRenamedEvent();
        event.setDbItem(dbItem);
        event.data(procedureName);
        event.setNewProcedureName(newProcedureName);
        EventUtil.post(event);
    }

    /**
     * 表清空事件
     *
     * @param tableItem 表节点
     * @param dbItem    数据库节点
     */
    public static void tableCleared(ShellDb2TableTreeItem tableItem, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2TableClearedEvent event = new ShellDb2TableClearedEvent();
        event.setDbItem(dbItem);
        event.data(tableItem);
        EventUtil.post(event);
    }

    /**
     * 表截断事件
     *
     * @param tableItem 表节点
     * @param dbItem    数据库节点
     */
    public static void tableTruncated(ShellDb2TableTreeItem tableItem, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2TableTruncatedEvent event = new ShellDb2TableTruncatedEvent();
        event.setDbItem(dbItem);
        event.data(tableItem);
        EventUtil.post(event);
    }

    /**
     * 表删除事件
     *
     * @param tableItem 表节点
     * @param dbItem    数据库节点
     */
    public static void tableDropped(ShellDb2TableTreeItem tableItem, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2TableDroppedEvent event = new ShellDb2TableDroppedEvent();
        event.setDbItem(dbItem);
        event.data(tableItem);
        EventUtil.post(event);
    }

    /**
     * 模式关闭事件
     *
     * @param dbItem 数据库节点
     */
    public static void schemaClosed(ShellDb2SchemaTreeItem dbItem) {
        ShellDb2SchemaClosedEvent event = new ShellDb2SchemaClosedEvent();
        event.data(dbItem);
        EventUtil.post(event);
    }

    /**
     * 模式新增事件
     *
     * @param connectItem 连接节点
     * @param schema      模式
     */
    public static void schemaAdded(ShellDb2RootTreeItem connectItem, Db2Schema schema) {
        ShellDb2SchemaAddedEvent event = new ShellDb2SchemaAddedEvent();
        event.data(schema);
        event.setConnectItem(connectItem);
        EventUtil.post(event);
    }

    /**
     * 模式更新事件
     *
     * @param connectItem 连接节点
     * @param schema      模式
     */
    public static void schemaUpdated(ShellDb2RootTreeItem connectItem, Db2Schema schema) {
        ShellDb2SchemaUpdatedEvent event = new ShellDb2SchemaUpdatedEvent();
        event.data(schema);
        event.setConnectItem(connectItem);
        EventUtil.post(event);
    }

    /**
     * 模式删除事件
     *
     * @param dbItem 数据库节点
     */
    public static void schemaDropped(ShellDb2SchemaTreeItem dbItem) {
        ShellDb2SchemaDroppedEvent event = new ShellDb2SchemaDroppedEvent();
        event.data(dbItem);
        EventUtil.post(event);
    }

    /**
     * 查询新增事件
     *
     * @param item 数据库节点
     */
    public static void queryAdd(ShellDb2SchemaTreeItem item) {
        ShellDb2QueryAddEvent event = new ShellDb2QueryAddEvent();
        event.data(item);
        EventUtil.post(event);
    }

    /**
     * 查询删除事件
     *
     * @param item 查询节点
     */
    public static void queryDeleted(ShellDb2QueryTreeItem item) {
        ShellDb2QueryDeletedEvent event = new ShellDb2QueryDeletedEvent();
        event.data(item);
        EventUtil.post(event);
    }

    /**
     * 查询打开事件
     *
     * @param query 查询
     * @param item  数据库节点
     */
    public static void queryOpen(ShellQuery query, ShellDb2SchemaTreeItem item) {
        ShellDb2QueryOpenEvent event = new ShellDb2QueryOpenEvent();
        event.data(query);
        event.setDbItem(item);
        EventUtil.post(event);
    }

    /**
     * 查询重命名事件
     *
     * @param item    查询阶段
     * @param queryName 查询名称
     */
    public static void queryRenamed(ShellDb2QueryTreeItem item, String queryName) {
        ShellDb2QueryRenamedEvent event = new ShellDb2QueryRenamedEvent();
        event.data(item);
        event.setQueryName(queryName);
        EventUtil.post(event);
    }

    /**
     * 视图打开事件
     *
     * @param item   视图节点
     * @param dbItem 数据库节点
     */
    public static void viewOpen(ShellDb2ViewTreeItem item, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2ViewOpenEvent event = new ShellDb2ViewOpenEvent();
        event.data(item);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 函数设计事件
     *
     * @param function 函数
     * @param dbItem   数据库节点
     */
    public static void designFunction(Db2Function function, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2FunctionDesignEvent event = new ShellDb2FunctionDesignEvent();
        event.data(function);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 存储过程设计事件
     *
     * @param procedure 存储过程
     * @param dbItem    数据库节点
     */
    public static void designProcedure(Db2Procedure procedure, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2ProcedureDesignEvent event = new ShellDb2ProcedureDesignEvent();
        event.data(procedure);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 视图变更事件
     *
     * @param viewName 视图名称
     * @param dbItem   数据库节点
     */
    public static void viewAlerted(String viewName, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2ViewAlertedEvent event = new ShellDb2ViewAlertedEvent();
        event.data(viewName);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 视图设计事件
     *
     * @param dbView 视图
     * @param dbItem 数据库节点
     */
    public static void designView(Db2View dbView, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2ViewDesignEvent event = new ShellDb2ViewDesignEvent();
        event.data(dbView);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 视图删除事件
     *
     * @param treeItem 视图节点
     */
    public static void dropView(ShellDb2ViewTreeItem treeItem) {
        ShellDb2ViewDroppedEvent event = new ShellDb2ViewDroppedEvent();
        event.data(treeItem);
        EventUtil.postSync(event);
    }

    /**
     * 函数删除事件
     *
     * @param treeItem 函数节点
     */
    public static void dropFunction(ShellDb2FunctionTreeItem treeItem) {
        ShellDb2FunctionDroppedEvent event = new ShellDb2FunctionDroppedEvent();
        event.data(treeItem);
        EventUtil.postSync(event);
    }

    /**
     * 存储过程删除事件
     *
     * @param treeItem 存储过程节点
     */
    public static void dropProcedure(ShellDb2ProcedureTreeItem treeItem) {
        ShellDb2ProcedureDroppedEvent event = new ShellDb2ProcedureDroppedEvent();
        event.data(treeItem);
        EventUtil.postSync(event);
    }

    /**
     * 表设计事件
     *
     * @param table  表
     * @param dbItem 数据库节点
     */
    public static void designTable(Db2Table table, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2TableDesignEvent event = new ShellDb2TableDesignEvent();
        event.data(table);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 终端打开事件
     *
     * @param dbItem 数据库节点
     */
    public static void terminalOpen(ShellDb2SchemaTreeItem dbItem) {
        ShellDb2TerminalOpenEvent event = new ShellDb2TerminalOpenEvent();
        event.data(dbItem);
        EventUtil.post(event);
    }

    public static void designSequence(Db2Sequence sequence, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2SequenceDesignEvent event = new ShellDb2SequenceDesignEvent();
        event.data(sequence);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    public static void dropSequence(ShellDb2SequenceTreeItem treeItem) {
        ShellDb2SequenceDroppedEvent event = new ShellDb2SequenceDroppedEvent();
        event.data(treeItem);
        EventUtil.postSync(event);
    }

    public static void sequenceRenamed(String oldSequenceName, String newSequenceName, ShellDb2SchemaTreeItem dbItem) {
        ShellDb2SequenceRenamedEvent event = new ShellDb2SequenceRenamedEvent();
        event.setDbItem(dbItem);
        event.data(oldSequenceName);
        event.setNewSequenceName(newSequenceName);
        EventUtil.post(event);
    }
}
