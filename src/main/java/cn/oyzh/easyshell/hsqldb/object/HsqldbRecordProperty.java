package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbDataUtil;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbNodeUtil;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbRecordUtil;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.plus.gui.text.field.BinaryTextFiled;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.util.ClipboardUtil;

/**
 * Hsqldb记录属性
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbRecordProperty extends DBRecordProperty {

    /**
     * 表记录
     */
    private HsqldbRecord record;

    /**
     * 构造记录属性
     *
     * @param record   记录
     * @param column   字段
     * @param value    值
     * @param readonly 是否只读
     */
    public HsqldbRecordProperty(HsqldbRecord record, HsqldbColumn column, Object value, boolean readonly) {
        super(value);
        this.column = column;
        this.record = record;
        // this.columns = columns;
        if (!readonly) {
            this.original = value;
        }
        this.readonly = readonly;
    }

    @Override
    public Object get() {
        if (this.isReadonly() || !this.isChanged() || this.node == null) {
            return super.get();
        }
        if (this.setToNullFlag) {
            return null;
        }
        try {
            return ShellHsqldbNodeUtil.getNodeVal(this.node);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void set(Object newValue) {
        super.set(newValue);
        if (this.node != null) {
            ShellHsqldbNodeUtil.setNodeVal(this.node, newValue);
        }
    }

    @Override
    public Object getValue() {
        if (this.isReadonly()) {
            return ShellHsqldbRecordUtil.formatValue(super.getValue(), this.getColumn());
        }
        if (this.node == null) {
            this.node = ShellHsqldbRecordUtil.getNode(this, super.get(), this.getColumn());
            TableViewUtil.rowOnCtrlS(this.node);
            TableViewUtil.selectRowOnMouseClicked(this.node);
        }
        return this.node;
    }

    @Override
    public boolean isReadonly() {
        // 生成列由数据库计算；查询结果字段在解析后可能才补充 generated 标记，因此动态判断
        return super.isReadonly() || (this.column != null && this.column.isGenerated());
    }

    @Override
    public void discard() {
        if (this.isChanged() && this.node != null) {
            ShellHsqldbNodeUtil.setNodeVal(this.node, super.get());
        }
        super.setChanged(false);
    }

    @Override
    public void setChanged(boolean changed) {
        // 记录页控制器按「scope:表名」注册监听器，Hsqldb 的 scope 是模式名（ShellHsqldbSchemaTreeItem.scopeName），
        // 而字段的 dbName 是库名，用它拼键会和控制器对不上：单元格改完 apply 与 Ctrl+S 一直是禁用状态。
        // 与 PG/SQLServer/DB2/达梦/Oracle 等库+模式方言保持一致，优先用 schema，空值回退库名。
        String scope = this.column.getSchema();
        if (StringUtil.isBlank(scope)) {
            scope = this.column.getDbName();
        }
        DBStatusListener listener = DBStatusListenerManager.getListener(scope + ":" + this.column.getTableName());
        if (listener != null) {
            listener.changed(null, null, null);
        }
        // 重新格式化值
        if (!changed && this.node instanceof BinaryTextFiled filed) {
            filed.setText(BinaryTextFiled.format(filed.getValue(), filed.getScale()));
        }
        this.setToNullFlag = false;
        super.setChanged(changed);
    }

    @Override
    public void updateOriginal() {
        try {
            if (this.isChanged() && this.node != null) {
                super.set(ShellHsqldbNodeUtil.getNodeVal(this.node));
            }
            this.original = super.get();
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 复制为insert语句
     */
    public void vCopyAsInsertSql() {
        DBColumns<HsqldbColumn> columns = this.record.getColumns();
        String sql = ShellHsqldbDataUtil.toInsertSql(columns, this.record, true);
        ClipboardUtil.copy(sql);
    }

    /**
     * 复制为update语句
     */
    public void vCopyAsUpdateSql() {
        DBColumns<HsqldbColumn> columns = this.record.getColumns();
        String sql = ShellHsqldbDataUtil.toUpdateSql(columns, this.record);
        ClipboardUtil.copy(sql);
    }

    @Override
    public HsqldbColumn getColumn() {
        return (HsqldbColumn) super.getColumn();
    }

    /**
     * 设置字段
     *
     * @param column 字段
     */
    public void setColumn(HsqldbColumn column) {
        this.column = column;
    }

    @Override
    public void destroy() {
        if (this.node != null) {
            this.column = null;
            this.record = null;
            super.destroy();
        }
    }
}
