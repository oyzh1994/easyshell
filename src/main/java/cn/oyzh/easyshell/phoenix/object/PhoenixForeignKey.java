package cn.oyzh.easyshell.phoenix.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;

/**
 * Phoenix 外键（占位模型）。
 * <p>
 * Phoenix 不支持 FOREIGN KEY 约束（解析阶段即报错），外键树、设计页签与 DDL 均不启用，
 * 本类只用于满足公共模型工厂的类型约束。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class PhoenixForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<PhoenixForeignKey> {

    /**
     * 构造 PhoenixForeignKey 实例
     */
    public PhoenixForeignKey() {
        super(DBDialect.PHOENIX);
    }

    /**
     * 构造 PhoenixForeignKey 实例
     *
     * @param name 名称
     */
    public PhoenixForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public boolean isInvalid() {
        return true;
    }

    @Override
    public void copy(PhoenixForeignKey foreignKey) {
        if (foreignKey != null) {
            this.copyForeignKey(foreignKey);
        }
    }
}
