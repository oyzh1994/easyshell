package cn.oyzh.easyshell.tabs.db;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.type.ShellTypeHelper;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.event.db.type.ShellDBTypeEventUtil;
import cn.oyzh.easyshell.fx.db.ShellDBEditor;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.node.NodeUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;

import java.util.List;

/**
 * 类型设计标签内容组件
 * <p>
 * 类型直接以“定义”（DDL语句）的形式编辑，保存时执行编辑器中的SQL，各数据库共用此实现。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellDBTypeDesignTabController extends RichTabController {

    /**
     * 类型对象
     */
    private DBType type;

    /**
     * 类型设计目标
     */
    private ShellTypeTarget target;

    /**
     * 类型定义
     */
    @FXML
    private ShellDBEditor definition;

    /**
     * 未保存标志位
     */
    private boolean unsaved;

    /**
     * 新数据标志位
     */
    private boolean newData;

    /**
     * 初始化中标志位
     */
    private boolean initiating;

    /**
     * 组件监听是否已绑定
     */
    private boolean listenersBound;

    /**
     * 初始化
     *
     * @param type   类型对象
     * @param target 类型设计目标
     */
    public void init(DBType type, ShellTypeTarget target) {
        this.target = target;
        this.type = type;
        // 更新新数据标志位（名称为空视为新建类型）
        this.newData = type == null || StringUtil.isBlank(type.getName());
        StageManager.showMask(this.getWindow(), this::doInit);
    }

    /**
     * 重命名后原地重载：按新名称更新共享对象并重新加载信息。
     * <p>
     * 不走遮罩、不重复绑定监听，仅重新执行信息加载。树节点与本页共享同一对象，
     * 因此先按新名更新对象，定义查询才能命中重命名后的对象。
     *
     * @param newName 重命名后的新名称
     */
    public void reloadRenamed(String newName) {
        if (this.type == null) {
            return;
        }
        this.type.setName(newName);
        this.newData = false;
        this.initInfo();
    }

    /**
     * 执行初始化
     */
    private void doInit() {
        // 初始化组件监听
        this.initListeners();
        // 初始化信息
        FXUtil.runWait(this::initInfo);
    }

    /**
     * 初始化组件监听
     */
    private void initListeners() {
        // 监听只绑定一次，刷新时复用
        if (this.listenersBound) {
            return;
        }
        this.listenersBound = true;
        this.definition.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!this.initiating) {
                this.unsaved = true;
                this.flushTab();
            }
        });
    }

    /**
     * 初始化信息
     */
    protected void initInfo() {
        // 更新初始化标志位
        this.initiating = true;
        // 如果是新数据，则默认触发变更
        if (this.newData) {
            this.unsaved = true;
            this.definition.text(this.newDefinition());
            this.definition.forgetHistory();
            NodeGroupUtil.disappear(this.getTab(), "action3");
        } else {// 查询类型定义
            String definition = this.target.showCreateType(this.type.getName());
            // 查询不到定义时保留编辑器内容，避免用户编辑的内容丢失
            if (StringUtil.isNotBlank(definition)) {
                this.definition.text(definition);
            }
            this.definition.forgetHistory();
            NodeGroupUtil.display(this.getTab(), "action3");
        }
        this.definition.setDialect(this.getDialect());
        // 标记为结束
        FXUtil.runPulse(() -> this.initiating = false);
    }

    /**
     * 新建类型的默认定义
     *
     * @return 定义
     */
    private String newDefinition() {
        return "-- " + ShellI18nHelper.typeDefinitionTip() + "\n"
                + "-- CREATE TYPE TYPE_NAME AS OBJECT (COLUMN_NAME VARCHAR2(100));\n"
                + "-- CREATE TYPE TYPE_NAME AS ENUM ('A', 'B');\n"
                + "-- CREATE DOMAIN TYPE_NAME AS INTEGER;\n"
                + "-- CREATE CLASS TYPE_NAME AS OBJECT (COLUMN_NAME INT);";
    }

    /**
     * 刷新
     */
    @FXML
    private void refresh() {
        if (!MessageBox.confirm(ShellI18nHelper.confirmRefreshData(), this.getWindow())) {
            return;
        }
        try {
            this.init(this.type, this.target);
            this.flushTab();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 保存
     */
    @FXML
    private void save() {
        StageManager.showMask(this.getWindow(), this::doSave);
    }

    /**
     * 执行保存
     */
    private void doSave() {
        try {
            // 记录保存前是否为新建，保存后标志位会被重置
            boolean newData = this.newData;
            String definition = this.definition.getTextTrim();
            // 解析为多条语句，注释内容不参与执行
            List<String> sqlList = DBSqlParser.getParser(definition, this.getDialect()).parseSql()
                    .stream().filter(StringUtil::isNotBlank).toList();
            if (CollectionUtil.isEmpty(sqlList)) {
                MessageBox.warn(I18nHelper.pleaseInputContent(), this.getWindow());
                return;
            }
            // 修改类型且提交的是创建语句时，多数数据库不支持直接改定义，需重建。
            // 删建顺序、失败补偿/恢复统一由 DBClient 的对象级能力完成，设计页只传对象与新定义。
            boolean needDrop = !this.newData && this.needDropBeforeSave(sqlList);
            if (needDrop) {
                String newName = this.parseTypeName(sqlList);
                this.target.client().rebuildType(this.type, newName, definition);
            } else {
                // 新建或未提交创建语句：直接执行定义
                this.target.executeTypeSql(sqlList);
            }
            // 更新保存标志位
            this.unsaved = false;
            // 更新新数据标志位
            this.newData = false;
            // 更新类型名称与对象类型
            String typeName = this.parseTypeName(sqlList);
            if (StringUtil.isNotBlank(typeName)) {
                this.refreshTypeInfo(typeName);
            }
            // 旧实现：直接刷新树节点，已改为由新增/结构变更事件驱动（树视图统一订阅），原文注释保留待清理
//            this.target.reloadTypes();
            // 发布新增/结构变更事件，树节点由事件订阅方刷新
            if (newData) {
                ShellDBTypeEventUtil.typeAdded(this.target, this.type);
            } else {
                ShellDBTypeEventUtil.typeAlerted(this.target, this.type);
            }
            // 重新读取类型定义
            FXUtil.runWait(this::initInfo);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        } finally {
            this.flushTab();
        }
    }

    /**
     * 更新类型名称与对象类型
     *
     * @param typeName 类型名称
     */
    private void refreshTypeInfo(String typeName) {
        this.type.setName(typeName);
        try {
            for (DBType type : this.target.selectTypes()) {
                if (StringUtil.equalsIgnoreCase(type.getName(), typeName)) {
                    this.type.setObjectType(type.getObjectType());
                    break;
                }
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
    }

    /**
     * 解析类型名称
     *
     * @param sqlList SQL列表
     * @return 类型名称，未解析到返回null
     */
    private String parseTypeName(List<String> sqlList) {
        for (String sql : sqlList) {
            String typeName = ShellTypeHelper.parseTypeName(sql);
            if (StringUtil.isNotBlank(typeName)) {
                return typeName;
            }
        }
        return null;
    }

    /**
     * 保存前是否需要删除原类型
     *
     * @param sqlList SQL列表
     * @return 是否需要删除
     */
    private boolean needDropBeforeSave(List<String> sqlList) {
        // 类型名称不存在，或者未提交创建语句，无需删除
        if (StringUtil.isBlank(this.type.getName()) || sqlList.stream().noneMatch(ShellTypeHelper::isCreateTypeSql)) {
            return false;
        }
        // 已经包含删除语句，或者使用了 OR REPLACE / ALTER 等原地修改语句，无需删除
        if (sqlList.stream().anyMatch(ShellTypeHelper::isDropTypeSql)
                || sqlList.stream().anyMatch(ShellTypeHelper::isReplaceTypeSql)) {
            return false;
        }
        return this.target.existType(this.type.getName());
    }

    /**
     * 获取数据库方言
     *
     * @return 数据库方言
     */
    private DBDialect getDialect() {
        return this.target.getDialect();
    }

    /**
     * 获取类型设计目标
     *
     * @return 类型设计目标
     */
    public ShellTypeTarget getTarget() {
        return target;
    }

    /**
     * 获取类型对象
     *
     * @return 类型对象
     */
    public DBType getType() {
        return type;
    }

    /**
     * 是否未保存
     *
     * @return 是否未保存
     */
    public boolean isUnsaved() {
        return unsaved;
    }

    /**
     * 是否新类型
     *
     * @return 是否新类型
     */
    public boolean isNew() {
        return newData;
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        // 监听事件
        NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
        NodeUtil.nodeOnCtrlS(this.definition, this::save);
    }
}
