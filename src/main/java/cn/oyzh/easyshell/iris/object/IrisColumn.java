package cn.oyzh.easyshell.iris.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.easyshell.iris.ShellIrisHelper;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * Iris数据库字段信息
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<IrisColumn> {

    /**
     * 构造Iris数据库字段
     */
    public IrisColumn() {
        super(DBDialect.IRIS);

    }

    /**
     * 构造Iris数据库字段
     *
     * @param name 字段名称
     */
    public IrisColumn(String name) {
        this();
        this.setName(name);
    }

    @Override
    public Object getDefaultValueFix() {
        String sql = ShellIrisHelper.defaultValueSql(this);
        if (StringUtil.isBlank(sql)) {
            return null;
        }
        return sql.substring(" DEFAULT ".length());
    }

    /**
     * 是否需要删除并重建生成列
     *
     * @return 结果
     */
    public boolean requiresGeneratedColumnRebuild() {
        return !this.isCreated()
                && !this.isDeleted()
                && (this.isGeneratedChanged()
                || (this.isGenerated() && this.isGeneratedExpressionChanged())
                || (this.isGenerated() && this.isGeneratedStorageChanged()));
    }

    @Override
    public boolean isDefaultValueSequence() {
        return false;
    }

    @Override
    public String getSequenceName() {
        return null;
    }

    @Override
    public void copy(IrisColumn column) {
        if (column != null) {
            this.copyColumn(column);
        }
    }

}
