package cn.oyzh.easyshell.mongo.column;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.mongo.ShellMongoUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import org.bson.Document;
import org.bson.types.Code;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.Date;

/**
 * mongodb字段
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoColumn extends DBObject implements DBColumn, ObjectCopier<MongoColumn> {

    /**
     * 别名，优先name显示
     */
    private String aliasName;

    public MongoColumn() {

    }

    public MongoColumn(String name) {
        this.setName(name);
    }

    public MongoColumn(String name, String aliasName) {
        this.setName(name);
        this.aliasName = aliasName;
    }

    /**
     * 是否支持对象id
     *
     * @return 结果
     */
    public boolean supportObjectId() {
        return StringUtil.equalsIgnoreCase(this.getType(), "objectid");
    }

    /**
     * 是否支持代码
     *
     * @return 结果
     */
    public boolean supportCode() {
        return StringUtil.equalsIgnoreCase(this.getType(), "code");
    }


    @Override
    public void copy(MongoColumn column) {
        if (column != null) {
            this.setAliasName(column.getAliasName());
        }
    }

    public boolean is_id() {
        return ShellMongoUtil.ID.equalsIgnoreCase(this.getName());
    }

    public String getAliasName() {
        return aliasName;
    }

    public void setAliasName(String aliasName) {
        this.aliasName = aliasName;
    }

    public String displayName() {
        return this.aliasName == null ? this.getName() : this.aliasName;
    }

    @Override
    public boolean supportTimestamp() {
        return StringUtil.equalsIgnoreCase(this.getType(), "date");
    }

    @Override
    public boolean isPrimaryKey() {
        return this.is_id();
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.MONGODB;
    }

    @Override
    public Object getDefaultValue() {
        // 对象id
        if (this.supportObjectId()) {
            return null;
        }
        // id字段
        if (this.is_id()) {
            if (this.supportString()) {
                return new ObjectId().toHexString();
            }
            if (this.supportBinary()) {
                return new ObjectId().toByteArray();
            }
            return null;
        }
        if (this.supportInteger()) {
            return 0;
        }
        if (this.supportBigInteger()) {
            return 0L;
        }
        if (this.supportDigits()) {
            return 0d;
        }
        if (this.supportJsonArray()) {
            return new ArrayList<>();
        }
        if (this.supportJson()) {
            return new Document();
        }
        if (this.supportTimestamp()) {
            return new Date();
        }
        if (this.supportBinary()) {
            return new byte[]{};
        }
        if (this.supportBoolean()) {
            return false;
        }
        if (this.supportCode()) {
            return new Code("""
                    function func(){}
                    """);
        }
        return "";
    }
}
