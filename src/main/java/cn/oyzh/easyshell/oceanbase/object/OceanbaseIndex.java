package cn.oyzh.easyshell.oceanbase.object;
import java.util.Locale;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * OceanBase索引
 *
 * <p>公共字段、字段列表与状态维护逻辑已提升至 {@link DBIndex}，
 * 此类仅保留 OceanBase 特有的类型/方式解析规则。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OceanbaseIndex extends ShellDBIndexBase implements DBIndex, ObjectCopier<OceanbaseIndex> {

    /**
     * 构造OceanbaseIndex实例
     */
    public OceanbaseIndex() {
        super(DBDialect.OCEANBASE);
    }

    /**
     * 根据索引类型与唯一性设置类型和方式
     *
     * @param type       索引类型
     * @param noneUnique 非唯一标识
     */
    public void type(String type, int noneUnique) {
        String resolvedType = StringUtil.equalsAnyIgnoreCase(type, "FULLTEXT", "SPATIAL")
                ? type.toUpperCase(Locale.ROOT) : "NORMAL";
        String resolvedMethod;
        if (StringUtil.equalsAnyIgnoreCase(type, "HASH", "BTREE")) {
            resolvedMethod = type.toUpperCase(Locale.ROOT);
        } else if (StringUtil.equalsAnyIgnoreCase(type, "FULLTEXT", "SPATIAL")) {
            resolvedMethod = "";
        } else {
            resolvedMethod = "BTREE";
        }
        this.setUnique(noneUnique == 0);
        this.setType(resolvedType);
        this.setMethod(resolvedMethod);
    }

    @Override
    public void copy(OceanbaseIndex index) {
        this.copyIndex(index);
    }
}
