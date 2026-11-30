package cn.oyzh.easyshell.db2.view;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.column.Db2Columns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.DBView;
import javafx.beans.property.SimpleStringProperty;

import java.util.Collections;
import java.util.List;

/**
 * Db2视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2View extends DBObject implements DBView, ObjectCopier<Db2View>, ObjectComparator<Db2View> {

    /**
     * 是否可变更
     */
    private boolean updatable;

    /**
     * 安全性
     */
    private String securityType;

    /**
     * 视图定义
     */
    private SimpleStringProperty definitionProperty;

    /**
     * 获取视图定义属性
     *
     * @return 视图定义属性
     */
    public SimpleStringProperty definitionProperty() {
        if (this.definitionProperty == null) {
            this.definitionProperty = new SimpleStringProperty();
        }
        return this.definitionProperty;
    }

    /**
     * 设置视图定义
     *
     * @param definition 视图定义
     */
    public void setDefinition(String definition) {
        this.definitionProperty().setValue(definition);
    }

    /**
     * 获取视图定义
     *
     * @return 视图定义
     */
    public String getDefinition() {
        return this.definitionProperty == null ? null : this.definitionProperty.get();
    }

    /**
     * 视图创建定义
     */
    private String createDefinition;

    /**
     * 设置视图创建定义
     *
     * @param createDefinition 视图创建定义
     */
    public void setCreateDefinition(String createDefinition) {
        this.createDefinition = createDefinition;
    }

    /**
     * 获取视图创建定义
     *
     * @return 视图创建定义
     */
    public String getCreateDefinition() {
        return this.createDefinition;
    }

    @Override
    public void copy(Db2View f) {
        if (f != null) {
            this.setComment(f.getComment());
            this.setColumns(f.getColumns());
            this.setUpdatable(f.isUpdatable());
            this.setDefinition(f.getDefinition());
            this.setSecurityType(f.getSecurityType());
        }
    }

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 表字段
     */
    protected Db2Columns columns;

    /**
     * 表名称
     */
    private SimpleStringProperty nameProperty;

    /**
     * 表注释
     */
    private SimpleStringProperty commentProperty;

    /**
     * 获取视图名称属性
     *
     * @return 视图名称属性
     */
    public SimpleStringProperty nameProperty() {
        if (this.nameProperty == null) {
            this.nameProperty = new SimpleStringProperty();
        }
        return this.nameProperty;
    }

    @Override
    public void setName(String name) {
        name = ShellDb2Helper.trimName(name);
        this.nameProperty().setValue(name);
    }

    @Override
    public String getName() {
        return this.nameProperty == null ? null : this.nameProperty.get();
    }

    /**
     * 获取视图注释属性
     *
     * @return 视图注释属性
     */
    public SimpleStringProperty commentProperty() {
        if (this.commentProperty == null) {
            this.commentProperty = new SimpleStringProperty();
        }
        return this.commentProperty;
    }

    @Override
    public void setComment(String comment) {
        this.commentProperty().setValue(comment);
    }

    @Override
    public String getComment() {
        return this.commentProperty == null ? null : this.commentProperty.get();
    }

    /**
     * 主键是否变更
     *
     * @return 结果
     */
    public boolean primaryKeyChanged() {
        if (this.hasColumns()) {
            boolean b1 = this.columns.primaryKeyChanged();
            if (b1) {
                return true;
            }
            for (Db2Column column : this.columns.createdList()) {
                if (column.isPrimaryKey()) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 获取主键字段列表
     *
     * @return 主键字段列表
     */
    public List<Db2Column> primaryKeys() {
        if (this.hasColumns()) {
            return this.columns.primaryKeys();
        }
        return Collections.emptyList();
    }

    /**
     * 是否有主键
     *
     * @return 结果
     */
    public boolean hasPrimaryKey() {
        return CollectionUtil.isNotEmpty(this.primaryKeys());
    }

    /**
     * 是否包含字段
     *
     * @return 结果
     */
    public boolean hasColumns() {
        return this.columns != null && !this.columns.isEmpty();
    }

    /**
     * 是否包含注释
     *
     * @return 结果
     */
    public boolean hasComment() {
        return this.getComment() != null;
    }

    /**
     * 获取字段集合
     *
     * @return 字段集合
     */
    public Db2Columns columns() {
        if (this.columns == null) {
            this.columns = new Db2Columns();
        }
        return this.columns;
    }

    @Override
    public boolean compare(Db2View view) {
        if (view == null) {
            return false;
        }
        if (view == this) {
            return true;
        }
        if (!StringUtil.equals(this.getName(), view.getName())) {
            return false;
        }
        return StringUtil.equals(this.getSchema(), view.getSchema());
    }

    /**
     * 移除字段
     *
     * @param column 字段
     */
    public void removeColumn(Db2Column column) {
        if (column != null && this.columns != null) {
            this.columns().remove(column);
        }
    }

//    /**
//     * 是否新数据
//     *
//     * @return 结果
//     */
//
//    public boolean isNew() {
//        return StringUtil.isBlank(this.getName());
//    }

    @Override
    public boolean isUpdatable() {
        return updatable;
    }

    @Override
    public void setUpdatable(boolean updatable) {
        this.updatable = updatable;
    }

    /**
     * 获取安全性
     *
     * @return 安全性
     */
    public String getSecurityType() {
        return securityType;
    }

    /**
     * 设置安全性
     *
     * @param securityType 安全性
     */
    public void setSecurityType(String securityType) {
        this.securityType = securityType;
    }

    /**
     * 获取视图定义
     *
     * @return 视图定义
     */
    public String getDefinitionProperty() {
        return definitionProperty.get();
    }

    /**
     * 获取视图定义属性
     *
     * @return 视图定义属性
     */
    public SimpleStringProperty definitionPropertyProperty() {
        return definitionProperty;
    }

    /**
     * 设置视图定义
     *
     * @param definitionProperty 视图定义
     */
    public void setDefinitionProperty(String definitionProperty) {
        this.definitionProperty.set(definitionProperty);
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String getSchema() {
        return schema;
    }

    /**
     * 设置模式名称
     *
     * @param schema 模式名称
     */
    public void setSchema(String schema) {
        schema = ShellDb2Helper.trimName(schema);
        this.schema = schema;
    }

    /**
     * 获取字段集合
     *
     * @return 字段集合
     */
    public Db2Columns getColumns() {
        return columns;
    }

    /**
     * 设置字段集合
     *
     * @param columns 字段集合
     */
    public void setColumns(Db2Columns columns) {
        this.columns = columns;
    }
}
