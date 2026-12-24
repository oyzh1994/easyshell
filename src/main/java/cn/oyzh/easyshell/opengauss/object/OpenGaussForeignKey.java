package cn.oyzh.easyshell.opengauss.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * OpenGauss 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OpenGaussForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<OpenGaussForeignKey> {

    /**
     * 构造外键
     */
    public OpenGaussForeignKey() {
        super(DBDialect.OPENGAUSS);
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public OpenGaussForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(OpenGaussForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
