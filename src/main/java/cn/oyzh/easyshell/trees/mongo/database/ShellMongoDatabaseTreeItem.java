package cn.oyzh.easyshell.trees.mongo.database;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.mongo.ShellMongoEventUtil;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.mongo.database.MongoDatabase;
import cn.oyzh.easyshell.mongo.function.MongoFunction;
import cn.oyzh.easyshell.mongo.record.MongoRecord;
import cn.oyzh.easyshell.mongo.user.MongoUser;
import cn.oyzh.easyshell.mongo.view.MongoView;
import cn.oyzh.easyshell.query.mongo.ShellMongoExecuteResult;
import cn.oyzh.easyshell.trees.mongo.ShellMongoTreeItem;
import cn.oyzh.easyshell.trees.mongo.bucket.ShellMongoBucketsTreeItem;
import cn.oyzh.easyshell.trees.mongo.collection.ShellMongoCollectionsTreeItem;
import cn.oyzh.easyshell.trees.mongo.function.ShellMongoFunctionsTreeItem;
import cn.oyzh.easyshell.trees.mongo.query.ShellMongoQueriesTreeItem;
import cn.oyzh.easyshell.trees.mongo.root.ShellMongoRootTreeItem;
import cn.oyzh.easyshell.trees.mongo.terminal.ShellMongoTerminalTreeItem;
import cn.oyzh.easyshell.trees.mongo.user.ShellMongoUsersTreeItem;
import cn.oyzh.easyshell.trees.mongo.view.ShellMongoViewsTreeItem;
import cn.oyzh.easyshell.util.mongo.ShellMongoViewFactory;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.menu.MenuItemManager;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;
import org.bson.BsonValue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * mongodb树数据库节点
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoDatabaseTreeItem extends ShellMongoTreeItem<ShellMongoDatabaseTreeItemValue> {

    /**
     * 当前值
     */
    private final MongoDatabase value;

    /**
     * 获取数据库对象
     *
     * @return 数据库对象
     */
    public MongoDatabase value() {
        return value;
    }

    /**
     * 构造数据库节点
     *
     * @param database 数据库对象
     * @param treeView 树视图
     */
    public ShellMongoDatabaseTreeItem(MongoDatabase database, RichTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        super.setFilterable(true);
        this.value = database;
        this.setValue(new ShellMongoDatabaseTreeItemValue(this));
    }

    @Override
    public ShellMongoRootTreeItem parent() {
        return (ShellMongoRootTreeItem) super.parent();
    }

    /**
     * 获取数据库名称
     *
     * @return 数据库名称
     */
    public String dbName() {
        return this.value.getName();
    }

    /**
     * 获取用户名
     *
     * @return 用户名
     */
    public String userName() {
        return this.info().getUser();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        if (!this.isChildEmpty()) {
            FXMenuItem closeDB = MenuItemHelper.closeDatabase(this::closeDB);
            items.add(closeDB);
        }
        FXMenuItem dropDB = MenuItemHelper.deleteDatabase(this::delete);
        items.add(dropDB);
        items.add(MenuItemManager.getSeparatorMenuItem());
        FXMenuItem dumpData = MenuItemHelper.dumpData(this::dump);
        items.add(dumpData);
        FXMenuItem runScriptFile = MenuItemHelper.runScriptFile(this::runScriptFile);
        items.add(runScriptFile);
        FXMenuItem transportData = MenuItemHelper.transportData(this::transportData);
        items.add(transportData);
        return items;
    }

    /**
     * 转储
     */
    private void dump() {
        ShellMongoViewFactory.dumpData(this.client(), this.dbName(), null, 1);
    }

    /**
     * 运行脚本文件
     */
    private void runScriptFile() {
        ShellMongoViewFactory.runScriptFile(this.client(), this.dbName());
    }

    /**
     * 传输数据
     */
    private void transportData() {
        ShellMongoViewFactory.transportData(this.shellConnect(), this.dbName());
    }

    @Override
    public void delete() {
        Task task = TaskBuilder.newBuilder()
                .onStart(() -> {
                    if (MessageBox.confirm(ShellI18nHelper.confirmDeleteDatabase(this.dbName()), this.getWindow())) {
                        if (this.parent().dropDatabase(this.dbName())) {
                            ShellMongoEventUtil.databaseDropped(this);
                            super.remove();
                        } else {
                            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                        }
                    }
                })
                .onSuccess(super::refresh)
                .build();
        super.startWaiting(task);
    }

    //    /**
    //     * 编辑数据库
    //     */
    //    public void editDB() {
    //        StageAdapter fxView = StageManager.parseStage(MongoDatabaseUpdateController.class, this.window());
    //        fxView.setProp("database", this.value);
    //        fxView.setProp("connectItem", this.parent());
    //        fxView.display();
    //    }

    /**
     * 关闭数据库
     */
    public void closeDB() {
        this.clearChild();
        this.collapse();
        this.setLoaded(false);
        ShellMongoEventUtil.databaseClosed(this);
    }

    @Override
    public void loadChild() {
        if (!this.isLoading() && !this.isLoaded()) {
            this.setLoaded(true);
            this.setLoading(true);
            Task task = TaskBuilder.newBuilder()
                    .onStart(() -> {
                        List<TreeItem<?>> typeItems = new ArrayList<>();
                        typeItems.add(new ShellMongoCollectionsTreeItem(this.getTreeView()));
                        typeItems.add(new ShellMongoViewsTreeItem(this.getTreeView()));
                        typeItems.add(new ShellMongoBucketsTreeItem(this.getTreeView()));
                        typeItems.add(new ShellMongoFunctionsTreeItem(this.getTreeView()));
                        typeItems.add(new ShellMongoUsersTreeItem(this.getTreeView()));
                        typeItems.add(new ShellMongoQueriesTreeItem(this.getTreeView()));
                        typeItems.add(new ShellMongoTerminalTreeItem(this.getTreeView()));
                        super.setChild(typeItems);
                    })
                    .onSuccess(this::expend)
                    .onError(ex -> {
                        this.setLoaded(false);
                        MessageBox.error(ex.getMessage(), this.getWindow());
                    })
                    .onFinish(() -> {
                        this.setLoading(false);
                        this.doFilter();
                        this.doSort();
                    })
                    .build();
            super.startWaiting(task);
        }

    }

    /**
     * 获取查询类型子节点
     *
     * @return 查询类型子节点
     */
    public ShellMongoQueriesTreeItem getQueryTypeChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellMongoQueriesTreeItem treeItem) {
                return treeItem;
            }
        }
        return null;
    }

    /**
     * 获取函数类型子节点
     *
     * @return 函数类型子节点
     */
    public ShellMongoFunctionsTreeItem getFunctionTypeChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellMongoFunctionsTreeItem treeItem) {
                return treeItem;
            }
        }
        return null;
    }

    /**
     * 获取集合类型子节点
     *
     * @return 集合类型子节点
     */
    public ShellMongoCollectionsTreeItem getCollectionTypeChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellMongoCollectionsTreeItem treeItem) {
                return treeItem;
            }
        }
        return null;
    }

    /**
     * 获取视图类型子节点
     *
     * @return 视图类型子节点
     */
    public ShellMongoViewsTreeItem getViewTypeChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellMongoViewsTreeItem treeItem) {
                return treeItem;
            }
        }
        return null;
    }

    /**
     * 获取mongodb客户端
     *
     * @return mongodb客户端
     */
    public ShellMongoClient client() {
        return this.parent().getClient();
    }

    /**
     * 获取mongodb信息
     *
     * @return mongodb信息
     */
    public ShellConnect info() {
        return this.parent().connect();
    }

//    /**
//     * 获取连接名称
//     *
//     * @return 连接名称
//     */
//    public String infoName() {
//        return this.info().getName();
//    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String connectName() {
        return this.info().getName();
    }

    @Override
    public void onPrimaryDoubleClick() {
        if (!this.isLoaded()) {
            this.loadChild();
        } else {
            super.onPrimaryDoubleClick();
        }
    }

    @Override
    public boolean itemVisible() {
        return this.isVisible();
    }

    //@Override
    //public synchronized void doFilter(RichTreeItemFilter itemFilter) {
    //    super.doFilter(itemFilter);
    //    this.refresh();
    //}

    /**
     * 获取shell连接信息
     *
     * @return shell连接信息
     */
    public ShellConnect shellConnect() {
        return this.client().getShellConnect();
    }

    /**
     * 删除集合
     *
     * @param collectionName 集合名称
     */
    public void dropCollection(String collectionName) {
        this.client().dropCollection(this.dbName(), collectionName);
    }

    /**
     * 清空集合
     *
     * @param collectionName 集合名称
     */
    public void clearCollection(String collectionName) {
        this.client().clearCollection(this.dbName(), collectionName);
    }

    /**
     * 删除存储桶
     *
     * @param bucketName 存储桶名称
     */
    public void dropBucket(String bucketName) {
        this.client().dropBucket(this.dbName(), bucketName);
    }

    /**
     * 清空存储桶
     *
     * @param bucketName 存储桶名称
     */
    public void clearBucket(String bucketName) {
        this.client().clearBucket(this.dbName(), bucketName);
    }

    /**
     * 执行单条脚本
     *
     * @param script 脚本
     * @return 执行结果
     * @throws Exception 异常
     */
    public ShellMongoExecuteResult executeSingleScript(String script) throws Exception {
        return this.client().executeSingleScript(this.dbName(), script);
    }

    /**
     * 执行脚本
     *
     * @param script 脚本
     * @return 执行结果集
     */
    public DBQueryResults<ShellMongoExecuteResult> executeScript(String script) {
        return this.client().executeScript(this.dbName(), script);
    }

    /**
     * 删除集合记录
     *
     * @param record 记录
     * @return 受影响行数
     */
    public long deleteCollectionRecord(MongoRecord record) {
        return this.client().deleteCollectionRecord(record);
    }

    /**
     * 更新集合记录
     *
     * @param record 记录
     * @return 受影响行数
     */
    public long updateCollectionRecord(MongoRecord record) {
        return this.client().updateCollectionRecord(record);
    }

    /**
     * 新增集合记录
     *
     * @param record 记录
     * @return 主键
     */
    public BsonValue insertCollectionRecord(MongoRecord record) {
        return this.client().insertCollectionRecord(record);
    }

    /**
     * 查询单条集合记录
     *
     * @param collectionName 集合名称
     * @param id             主键
     * @return 集合记录
     */
    public MongoRecord selectCollectionRecord(String collectionName, Object id) {
        return this.client().selectCollectionRecord(this.dbName(), collectionName, id);
    }

    /**
     * 删除函数
     *
     * @param value 函数对象
     */
    public void dropFunction(MongoFunction value) {
        this.client().dropFunction(this.dbName(), value.getName());
    }

    /**
     * 重命名函数
     *
     * @param oldName 原函数名称
     * @param newName 新函数名称
     */
    public void renameFunction(String oldName, String newName) {
        this.client().renameFunction(this.dbName(), oldName, newName);
    }

    /**
     * 查询函数
     *
     * @param functionName 函数名称
     * @return 函数对象
     */
    public MongoFunction selectFunction(String functionName) {
        return this.client().selectFunction(this.dbName(), functionName);
    }

    /**
     * 查询视图
     *
     * @param viewName 视图名称
     * @return 视图
     */
    public MongoView selectView(String viewName) {
        return this.client().selectView(this.dbName(), viewName);
    }

    /**
     * 创建函数
     *
     * @param function 函数对象
     */
    public void createFunction(MongoFunction function) {
        this.client().createFunction(this.dbName(), function.getName(), function.getCode());
    }

    /**
     * 修改函数
     *
     * @param function 函数对象
     */
    public void alertFunction(MongoFunction function) {
        this.client().alertFunction(this.dbName(), function.getName(), function.getCode());
    }

    /**
     * 重命名集合
     *
     * @param oldName 原集合名称
     * @param newName 新集合名称
     */
    public void renameCollection(String oldName, String newName) {
        this.client().renameCollection(this.dbName(), oldName, newName);
    }

    /**
     * 获取集合名称列表
     *
     * @return 集合名称列表
     */
    public List<String> listCollectionNames() {
        return this.client().listCollectionNames(this.dbName());
    }

    /**
     * 获取用户数量
     *
     * @return 用户数量
     */
    public long userSize() {
        return this.client().userSize(this.dbName());
    }

    /**
     * 获取存储桶名称列表
     *
     * @return 存储桶名称列表
     */
    public List<String> listBucketNames() {
        try {
            return this.client().listBucketNames(this.dbName());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return Collections.emptyList();
    }

    /**
     * 执行脚本
     *
     * @param script 脚本
     * @return 执行结果
     * @throws Exception 异常
     */
    public Object eval(String script) throws Exception {
        return this.client().eval(this.dbName(), script);
    }

    /**
     * 获取数据库名称列表
     *
     * @return 数据库名称列表
     */
    public List<String> listDatabaseNames() {
        return this.client().listDatabaseNames();
    }

    /**
     * 创建用户
     *
     * @param mongoUser 用户对象
     * @return 是否创建成功
     */
    public boolean createUser(MongoUser mongoUser) {
        return this.client().createUser(this.dbName(), mongoUser);
    }

    /**
     * 删除用户
     *
     * @param user 用户名
     * @return 是否删除成功
     */
    public boolean dropUser(String user) {
        return this.client().dropUser(this.dbName(), user);
    }
}
