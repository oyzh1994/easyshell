package cn.oyzh.easyshell.cratedb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;

/**
 * CrateDB 外键（占位模型）。
 * <p>
 * CrateDB 不支持 FOREIGN KEY 约束（解析阶段即报错），外键树、设计页签与 DDL 均不启用，
 * 本类只用于满足公共模型工厂的类型约束。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<CrateDBForeignKey> {

    /**
     * 构造 CrateDBForeignKey 实例
     */
    public CrateDBForeignKey() {
        super(DBDialect.CRATEDB);
    }

    /**
     * 构造 CrateDBForeignKey 实例
     *
     * @param name 名称
     */
    public CrateDBForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public boolean isInvalid() {
        return true;
    }

    @Override
    public void copy(CrateDBForeignKey foreignKey) {
        if (foreignKey != null) {
            this.copyForeignKey(foreignKey);
        }
    }
}
