package cn.oyzh.easyshell.util.db;

import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBNodeUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDBNodeUtil() {
    }

    /**
     * 按字段类型生成展示标签。
     * <p>
     * 通用标签基于 {@link DBColumn} 基类判断，方言差异（唯一键、隐藏列、生成列）
     * 通过字段子实现类区分。
     *
     * @param column 字段
     * @return 标签列表
     */
    public static List<FXLabel> generateTags(DBColumn column) {
        List<FXLabel> labels = new ArrayList<>();
        if (column.isNullable()) {
            FXLabel label = new FXLabel(I18nHelper.nullable());
            label.addClass("tag_nullable");
            labels.add(label);
        }
        if (column.isAutoIncrement()) {
            FXLabel label = new FXLabel(I18nHelper.autoIncrement());
            label.addClass("tag_autoIncrement");
            labels.add(label);
        }
        if (column.isUpdateOnCurrentTimestamp()) {
            FXLabel label = new FXLabel(I18nHelper.updateByCurrentTimestamp());
            label.addClass("tag_updateOnCurrentTimestamp");
            labels.add(label);
        }
        if (column.isPrimaryKey()) {
            FXLabel label = new FXLabel(I18nHelper.primaryKey());
            label.addClass("tag_primaryKey");
            labels.add(label);
        }
        if (column.isUnsigned()) {
            FXLabel label = new FXLabel(I18nHelper.unsigned());
            label.addClass("tag_unsigned");
            labels.add(label);
        }
        if (column.isZeroFill()) {
            FXLabel label = new FXLabel(I18nHelper.zeroFill());
            label.addClass("tag_zeroFill");
            labels.add(label);
        }
        if (column.isGenerated()) {
            FXLabel label = new FXLabel(ShellI18nHelper.dbGeneratedColumn());
            label.addClass("tag_generated");
            labels.add(label);
        }
        if (column.isVirtual()) {
            FXLabel label = new FXLabel(ShellI18nHelper.dbVirtualColumn());
            label.addClass("tag_virtual");
            labels.add(label);
        }
        // 方言差异：唯一键，isUnique 为 H2、SQLite 子类自有方法
        boolean unique = false;
        if (column instanceof H2Column c) {
            unique = c.isUnique();
        } else if (column instanceof HsqldbColumn c) {
            unique = c.isUnique();
        } else if (column instanceof DerbyColumn c) {
            unique = c.isUnique();
        } else if (column instanceof SQLiteColumn c) {
            unique = c.isUnique();
        }
        if (unique) {
            FXLabel label = new FXLabel(ShellI18nHelper.shellSqliteUnique());
            label.addClass("tag_primaryKey");
            labels.add(label);
        }
        // 方言差异：隐藏列
        if (column instanceof SQLiteColumn c && c.isHidden()) {
            FXLabel label = new FXLabel(ShellI18nHelper.dbHidden());
            label.addClass("tag_unsigned");
            labels.add(label);
        }
        return labels;
    }

}
