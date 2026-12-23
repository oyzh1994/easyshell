package cn.oyzh.easyshell.trees.mongo.view;

import cn.oyzh.easyshell.mongo.record.MongoRecordPrimaryKey;
import cn.oyzh.common.dto.Paging;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.event.mongo.ShellMongoEventUtil;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.easyshell.mongo.record.MongoRecord;
import cn.oyzh.easyshell.mongo.record.MongoRecordFilter;
import cn.oyzh.easyshell.mongo.view.MongoView;
import cn.oyzh.easyshell.trees.mongo.ShellMongoTreeItem;
import cn.oyzh.easyshell.trees.mongo.database.ShellMongoDatabaseTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.mongo.ShellMongoViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;
import java.util.ArrayList;
import java.util.List;

/**
 * MongoDB 视图节点。
 *
 * @author oyzh
 * @since 2026-11-26
 */
public class ShellMongoViewTreeItem extends ShellMongoTreeItem<ShellMongoViewTreeItemValue> {

    private final MongoView value;

    /**
     * 构造ShellMongoViewTreeItem实例
     *
     * @param view 视图
     * @param treeView 树视图
     */
    public ShellMongoViewTreeItem(MongoView view, RichTreeView treeView) {
        super(treeView);
        this.value = view;
        this.setValue(new ShellMongoViewTreeItemValue(this));
    }

    @Override
    public ShellMongoViewsTreeItem parent() {
        return (ShellMongoViewsTreeItem) super.parent();
    }

    /**
     * 获取值
     *
     * @return 处理结果
     */
    public MongoView value() {
        return value;
    }

    /**
     * 获取视图名称
     *
     * @return 结果字符串
     */
    public String viewName() {
        return this.value.getName();
    }

    /**
     * 获取数据库名称
     *
     * @return 结果字符串
     */
    public String dbName() {
        return this.parent().dbName();
    }

    /**
     * 连接名称
     *
     * @return 结果字符串
     */
    public String connectName() {
        return this.parent().connectName();
    }

    /**
     * 获取数据库Item
     *
     * @return 处理结果
     */
    public ShellMongoDatabaseTreeItem dbItem() {
        return this.parent() == null ? null : this.parent().parent();
    }

    /**
     * 获取客户端
     *
     * @return 处理结果
     */
    public ShellMongoClient client() {
        return this.parent().client();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        FXMenuItem open = MenuItemHelper.openView(this::onPrimarySingleClick);
        FXMenuItem design = MenuItemHelper.designView(this::design);
        FXMenuItem info = MenuItemHelper.viewInfo(this::viewInfo);
        FXMenuItem delete = MenuItemHelper.deleteView(this::delete);
        FXMenuItem export = MenuItemHelper.exportData(this::export);
        items.add(open);
        items.add(design);
        items.add(delete);
        items.add(MenuItemHelper.separator());
        items.add(export);
        items.add(info);
        return items;
    }

    @Override
    public void onPrimarySingleClick() {
        ShellMongoEventUtil.viewOpen(this, this.dbItem());
    }

    /**
     * 执行design处理
     */
    private void design() {
        ShellMongoEventUtil.designView(this.value, this.dbItem());
    }

    /**
     * 执行视图信息处理
     */
    private void viewInfo() {
        ShellMongoViewFactory.viewInfo(this);
    }

    /**
     * 执行export处理
     */
    private void export() {
        // 旧实现：走集合导出入口，导出页按集合列出对象而不是视图
        // ShellMongoViewFactory.exportData(this.client(), this.dbName(), this.viewName());
        ShellMongoViewFactory.exportViewData(this.client(), this.dbName(), this.viewName());
    }

    @Override
    public void delete() {
        try {
            if (MessageBox.confirm(ShellI18nHelper.confirmDeleteView(this.viewName()), this.getWindow())) {
                this.client().dropView(this.dbName(), this.viewName());
                ShellMongoEventUtil.viewDropped(this, this.dbItem());
//                this.parent().clearViewSize();
                this.remove();
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 获取记录Page
     *
     * @param pageNo pageNo
     * @param limit 限制
     * @param filters 参数
     * @param columns 参数
     * @return 处理结果
     * @throws Exception 异常
     */
    public Paging<MongoRecord> recordPage(long pageNo, long limit,
                                          List<MongoRecordFilter> filters, DBColumns<MongoColumn> columns) throws Exception {
        DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
        param.setLimit(limit);
        param.setFilters(filters);
        param.setColumns(columns);
        param.setDbName(this.dbName());
        param.setStart(pageNo * limit);
        param.setCollectionName(this.viewName());
        List<MongoRecord> rows = this.client().selectCollectionRecords(param);
        long count = this.client().selectCollectionRecordCount(param);
        Paging<MongoRecord> paging = new Paging<>(rows, limit, count);
        paging.currentPage(pageNo);
        return paging;
    }
}
