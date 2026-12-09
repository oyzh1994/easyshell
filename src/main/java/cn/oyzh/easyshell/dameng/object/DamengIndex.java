package cn.oyzh.easyshell.dameng.object;
import java.util.Locale;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * 达梦索引
 *
 * <p>公共字段、字段列表与状态维护逻辑已提升至 {@link DBIndex}，
 * 此类仅保留达梦特有的类型/方式解析规则与方法前缀。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class DamengIndex extends ShellDBIndexBase implements DBIndex, ObjectCopier<DamengIndex> {

    /**
     * 构造DamengIndex实例
     */
    public DamengIndex() {
        super(DBDialect.DAMENG);
    }

    /**
     * 根据索引类型与唯一性设置类型和方式
     *
     * @param type       索引类型
     * @param noneUnique 非唯一标识
     */
    public void type(String type, int noneUnique) {
        this.setUnique(noneUnique == 0);
        this.setType("NORMAL");
        String method;
        if (StringUtil.containsIgnoreCase(type, "BITMAP")) {
            method = "BITMAP";
        } else if (StringUtil.containsIgnoreCase(type, "FUNCTION")) {
            method = "FUNCTION";
        } else if (StringUtil.containsIgnoreCase(type, "FULLTEXT")
                || StringUtil.containsIgnoreCase(type, "CONTEXT")) {
            method = "FULLTEXT";
        } else if (StringUtil.containsIgnoreCase(type, "CLUSTER")) {
            method = "CLUSTER";
        } else if (StringUtil.containsIgnoreCase(type, "SPATIAL")) {
            method = "SPATIAL";
        } else if (StringUtil.equalsAnyIgnoreCase(type, "HASH", "BTREE")) {
            method = type.toUpperCase(Locale.ROOT);
        } else {
            method = "BTREE";
        }
        this.setMethod(method);
    }

    /**
     * 获取 CREATE INDEX 前的方法前缀。
     * BTREE 和函数索引使用默认 CREATE INDEX 语法，不输出前缀。
     *
     * @return 方法前缀
     */
    public String methodPrefix() {
        String method = this.getMethod();
        if (StringUtil.equalsAnyIgnoreCase(method,
                "HASH", "BITMAP", "CLUSTER", "FULLTEXT", "SPATIAL")) {
            return method.toUpperCase(Locale.ROOT);
        }
        return "";
    }

    @Override
    public boolean isInvalid() {
        // 设计页不展示索引类型，类型由方言固定，不参与必填校验
        return StringUtil.isBlank(this.getName()) || !this.hasColumns();
    }

    @Override
    public void copy(DamengIndex index) {
        this.copyIndex(index);
    }
}
