package cn.oyzh.easyshell.iris.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * Iris 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<IrisForeignKey> {

    /**
     * 构造外键
     */
    public IrisForeignKey() {
        super(DBDialect.IRIS);
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public IrisForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    protected String referencedSchema() {
        return this.getReferencedDatabase();
    }

    @Override
    public void copy(IrisForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }

    /**
     * 显式记录的引用模式。
     *
     * <p>InterSystems IRIS 是「库+模式」方言，外键设计页“引用库/模式”列承载的是引用表所属模式，
     * 引用表下拉与引用字段下拉都按该模式查询。新增外键时该列在设计页可能尚未落值，
     * 因此必须能区分「用户显式选择的模式」与「按当前表模式回退出的值」，避免回退值污染原始快照。</p>
     *
     * @return 显式引用模式，未显式设置时返回 null
     */
    public String explicitReferencedSchema() {
        return super.getReferencedDatabase();
    }

    @Override
    public String getReferencedDatabase() {
        String schema = this.explicitReferencedSchema();
        if (StringUtil.isNotBlank(schema)) {
            return schema;
        }
        return this.getSchema();
    }
}
