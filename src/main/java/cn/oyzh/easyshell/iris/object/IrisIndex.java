package cn.oyzh.easyshell.iris.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;

/**
 * InterSystems IRIS索引
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisIndex extends ShellDBIndexBase implements DBIndex, ObjectCopier<IrisIndex> {

    /**
     * 构造IrisIndex实例
     */
    public IrisIndex() {
        super(DBDialect.IRIS);
    }

    /**
     * 构造IrisIndex实例
     *
     * @param name 名称
     */
    public IrisIndex(String name) {
        this();
        this.setName(name);
    }

    /**
     * 根据元数据类型与唯一性设置索引属性
     *
     * @param type       索引类型或索引名
     * @param noneUnique 非唯一标识（0为唯一）
     */
    public void type(String type, int noneUnique) {
        this.setUnique(noneUnique == 0);
        this.setType("NORMAL");
        if (StringUtil.containsIgnoreCase(type, "BITMAP")) {
            this.setMethod("BITMAP");
        } else {
            this.setMethod("BTREE");
        }
    }

    /**
     * 获取 CREATE INDEX 前的方法前缀（不含首尾空格）
     *
     * @return 方法前缀
     */
    public String methodPrefix() {
        if ("BITMAP".equalsIgnoreCase(this.getMethod())) {
            return "BITMAP";
        }
        return "";
    }

    @Override
    public boolean isInvalid() {
        // 设计页不展示索引类型，类型由方言固定，不参与必填校验
        return StringUtil.isBlank(this.getName()) || !this.hasColumns();
    }

    @Override
    public void copy(IrisIndex index) {
        if (index != null) {
            this.copyIndex(index);
        }
    }
}
