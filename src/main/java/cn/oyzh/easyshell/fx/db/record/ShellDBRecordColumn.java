package cn.oyzh.easyshell.fx.db.record;

import cn.oyzh.easyshell.db.record.ShellDBRecordTarget;
import cn.oyzh.easyshell.db.record.ShellDBRecordTargets;
import cn.oyzh.easyshell.fx.record.ShellRecordColumn;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * 统一记录表格列。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDBRecordColumn extends ShellRecordColumn<DBRecord> {

    /**
     * 字段信息
     */
    private final DBColumn column;

    /**
     * 记录页目标
     */
    private final ShellDBRecordTarget target;

    /**
     * 构造记录表格列
     *
     * @param column 字段信息
     * @param target 记录页目标
     */
    public ShellDBRecordColumn(DBColumn column, ShellDBRecordTarget target) {
        super(column.getName(),
                typeText(column.getType(), column.getSize(), column.supportSize()),
                ShellDBRecordTargets.columnComment(column),
                column.isPrimaryKey());
        this.column = column;
        this.target = target;
        this.setCellValueFactory(p -> p.getValue().getProperty(column.getName()));
        this.setPrefWidth(DBUtil.suitableColumnWidth(column));
    }

    @Override
    protected void showColumnInfo() {
        if (this.target != null) {
            this.target.showColumnInfo(this.column);
        }
    }
}
