package cn.oyzh.easyshell.db2.type;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.fx.db.DBTypeDefinition;
import cn.oyzh.fx.db.object.DBObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Db2用户自定义类型定义
 *
 * @author oyzh
 * @since 2026-11-20
 */
public class Db2TypeDefinition extends DBObject implements DBTypeDefinition {

    /**
     * 类型名称
     */
    private String name;

    /**
     * 类型类型，OBJECT/COLLECTION
     */
    private String objectType;

    /**
     * 创建语句
     */
    private String createDefinition;

    /**
     * 类型体创建语句
     */
    private String bodyDefinition;

    /**
     * 依赖的同模式类型
     */
    private List<String> dependencies = new ArrayList<>();

    @Override
    public String getName() {
        return name;
    }

    @Override
    public void setName(String name) {
        name = StringUtil.trim(name);
        this.name = name;
        super.putOriginalData("name", name);
    }

    @Override
    public String getObjectType() {
        return objectType;
    }

    @Override
    public void setObjectType(String objectType) {
        this.objectType = objectType;
        super.putOriginalData("objectType", objectType);
    }

    @Override
    public String getCreateDefinition() {
        return createDefinition;
    }

    @Override
    public void setCreateDefinition(String createDefinition) {
        this.createDefinition = createDefinition;
        super.putOriginalData("createDefinition", createDefinition);
    }

    public String getBodyDefinition() {
        return bodyDefinition;
    }

    public void setBodyDefinition(String bodyDefinition) {
        this.bodyDefinition = bodyDefinition;
        super.putOriginalData("bodyDefinition", bodyDefinition);
    }

    @Override
    public List<String> getDependencies() {
        return dependencies;
    }

    @Override
    public void setDependencies(List<String> dependencies) {
        this.dependencies = dependencies == null ? new ArrayList<>() : dependencies;
        super.putOriginalData("dependencies", dependencies);
    }
}
