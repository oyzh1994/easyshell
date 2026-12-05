package cn.oyzh.easyshell.mongo.collection;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBName;

/**
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoCollection implements DBName, ObjectComparator<MongoCollection>, ObjectCopier<MongoCollection> {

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
    public boolean compare(MongoCollection collection) {
        if (collection == null) {
            return false;
        }
        if (collection == this) {
            return true;
        }
        if (!StringUtil.equals(this.getName(), collection.getName())) {
            return false;
        }
        return StringUtil.equals(this.getDbName(), collection.getDbName());
    }

    @Override
    public void copy(MongoCollection collection) {
        if (collection != null) {
            this.setName(collection.getName());
            this.setDbName(collection.getDbName());
        }
    }
}
