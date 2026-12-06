package cn.oyzh.easyshell.trees.oracle.procedure;

import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureEventUtil;
import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.procedure.OracleProcedure;
import cn.oyzh.easyshell.trees.db.group.ShellDBProcedureGroupTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;

/**
 * Oracle数据库树过程类型节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOracleProceduresTreeItem extends ShellDBProcedureGroupTreeItem<ShellDBObjectGroupTreeItemValue, OracleProcedure, ShellOracleClient, ShellOracleSchemaTreeItem> {

    /**
     * 构造Oracle数据库树过程类型节点
     *
     * @param treeView 树视图
     */
    public ShellOracleProceduresTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::procedure, ProcedureSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<OracleProcedure> selectItems() {
        return this.client().selectProceduresSimple(this.dbName(), this.schema());
    }

    @Override
    protected ShellDBProcedureTreeItem<?, OracleProcedure, ShellOracleClient, ?> createItemNode(OracleProcedure item) {
        return new ShellOracleProcedureTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(ShellDBProcedureTreeItem<?, OracleProcedure, ShellOracleClient, ?> node, OracleProcedure item) {
        if (node instanceof ShellOracleProcedureTreeItem procedureItem) {
            procedureItem.value().copy(item);
        }
    }

    // 旧实现：已由父类 ShellDBProcedureGroupTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected MenuItem createAddMenuItem() {
    //        return MenuItemHelper.addProcedure(this::addProcedure);
    //    }


    /**
     * 新增过程
     */
    @Override
    protected void addProcedure() {
        OracleProcedure procedure = new OracleProcedure();
        procedure.setDbName(this.dbName());
        procedure.setSchema(this.schema());
        ShellDBProcedureEventUtil.designProcedure(procedure, this.parent());
    }

    /**
     * 获取过程数量
     *
     * @return 过程数量
     */
    public Integer getProcedureSize() {
        return this.getObjectSize();
    }

    // 旧实现：挂载节点与新增事件已由分组父类统一实现，原文注释保留待清理。
    //    /**
    //     * 新增过程并刷新排序
    //     *
    //     * @param procedure 过程对象
    //     */
    //    public void addProcedure(OracleProcedure procedure) {
    //        this.addItem(procedure);
    //        ShellDBProcedureEventUtil.procedureAdded(procedure, this.parent());
    //    }
}
