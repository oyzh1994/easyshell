package cn.oyzh.easyshell.mongo.bucket;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;

/**
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoBucket implements ObjectComparator<MongoBucket>, ObjectCopier<MongoBucket> {

    private String name;

    private String dbName;

    /**
     * 获取名称
     *
     * @return 获取到的名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置名称
     *
     * @param name 名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取数据库名称
     *
     * @return 获取到的数据库名称
     */
    public String getDbName() {
        return dbName;
    }

    /**
     * 设置数据库名称
     *
     * @param dbName 数据库名称
     */
    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    @Override
    public boolean compare(MongoBucket table) {
        if (table == null) {
            return false;
        }
        if (table == this) {
            return true;
        }
        if (!StringUtil.equals(this.getName(), table.getName())) {
            return false;
        }
        return StringUtil.equals(this.getDbName(), table.getDbName());
    }

    @Override
    public void copy(MongoBucket gridFS) {
        if (gridFS != null) {
            this.setName(gridFS.getName());
            this.setDbName(gridFS.getDbName());
        }
    }
}
