package cn.oyzh.easyshell.mongo.condition;


import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBCondition;
import org.bson.conversions.Bson;

/**
 * 条件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class MongoCondition extends DBCondition {

    /**
     * 构造MongoCondition实例
     */
    public MongoCondition() {
        super();
    }

    /**
     * 构造MongoCondition实例
     *
     * @param name 名称
     * @param value 值
     */
    public MongoCondition(String name, String value) {
        super(name, value);
    }

    /**
     * 构造MongoCondition实例
     *
     * @param name 名称
     * @param value 值
     * @param requireCondition require条件
     */
    public MongoCondition(String name, String value, boolean requireCondition) {
        super(name, value, requireCondition);
    }

    @Override
    public Bson wrapCondition(String columnName, Object condition) {
        return null;
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.MONGODB;
    }
}
