package cn.oyzh.easyshell.tabs.db;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.sequence.ShellSequenceTarget;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.easyshell.fx.db.ShellDBEditor;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.node.NodeUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.beans.value.ObservableValue;
import javafx.fxml.FXML;
import javafx.scene.layout.HBox;

/**
 * 序列设计标签内容组件
 * <p>
 * 各数据库共用此组件。序列的查询、创建、修改由 {@link ShellSequenceTarget} 走已统一的
 * DBClient 入口；SQL 预览由目标方言调用自己的生成器，不引入统一工厂。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class ShellDBSequenceDesignTabController extends RichTabController {

    /**
     * 序列
     */
    private DBSequence sequence;

    /**
     * 序列设计目标
     */
    private ShellSequenceTarget<?> target;

    /**
     * 定义
     */
    @FXML
    private ShellDBEditor definition;

    /**
     * 预览
     */
    @FXML
    private ShellDBEditor preview;

    /**
     * 切换面板
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * 最小值
     */
    @FXML
    private NumberTextField minVal;

    /**
     * 当前值
     */
    @FXML
    private NumberTextField currentVal;

    /**
     * 最大值
     */
    @FXML
    private NumberTextField maxVal;

    /**
     * 递增
     */
    @FXML
    private NumberTextField incrementBy;

    /**
     * 缓存
     */
    @FXML
    private NumberTextField cacheSize;

    /**
     * 最大值行。
     */
    @FXML
    private HBox maxRow;

    /**
     * 最小值行。
     */
    @FXML
    private HBox minRow;

    /**
     * 当前值行。
     */
    @FXML
    private HBox currentRow;

    /**
     * 递增行。
     */
    @FXML
    private HBox incrementRow;

    /**
     * 缓存行。
     */
    @FXML
    private HBox cacheRow;

    /**
     * 循环
     */
    @FXML
    private FXCheckBox cycle;

    /**
     * 顺序
     */
    @FXML
    private FXCheckBox order;

    /**
     * 数据监听器
     */
    private DBStatusListener listener;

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
     * 序列名称（新建时由用户输入）
     */
    private String sequenceName;

    /**
     * 当前表单对应的序列模型，用于按序列类型控制字段能力。
     */
    private DBSequence fieldSequence;

    /**
     * 初始化
     *
     * @param sequence 查询对象
     * @param target   序列设计目标
     */
    public void init(DBSequence sequence, ShellSequenceTarget<?> target) {
        this.target = target;
        this.sequence = sequence;
        this.newData = sequence == null || sequence.isNew();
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
        if (this.sequence == null) {
            return;
        }
        this.sequence.setName(newName);
        this.newData = false;
        this.initInfo();
    }

    /**
     * 执行初始化
     */
    private void doInit() {
        this.initDBListener();
        this.initInfo();
    }

    /**
     * 初始化数据监听器
     */
    private void initDBListener() {
        if (this.listener != null) {
            this.listener.destroy();
            DBStatusListenerManager.unbindListener(this.cycle, this.listener);
            DBStatusListenerManager.unbindListener(this.order, this.listener);
            DBStatusListenerManager.unbindListener(this.maxVal, this.listener);
            DBStatusListenerManager.unbindListener(this.minVal, this.listener);
            DBStatusListenerManager.unbindListener(this.cacheSize, this.listener);
            DBStatusListenerManager.unbindListener(this.currentVal, this.listener);
            DBStatusListenerManager.unbindListener(this.incrementBy, this.listener);
        }
        String name = this.sequence == null ? "" : this.sequence.getSchema() + ":" + this.sequence.getName();
        this.listener = new DBStatusListener(name) {
            @Override
            public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
                initChangedFlag();
            }
        };
        DBStatusListenerManager.bindListener(this.cycle, this.listener);
        DBStatusListenerManager.bindListener(this.order, this.listener);
        DBStatusListenerManager.bindListener(this.maxVal, this.listener);
        DBStatusListenerManager.bindListener(this.minVal, this.listener);
        DBStatusListenerManager.bindListener(this.cacheSize, this.listener);
        DBStatusListenerManager.bindListener(this.currentVal, this.listener);
        DBStatusListenerManager.bindListener(this.incrementBy, this.listener);
    }

    /**
     * 初始化变更标志
     */
    private void initChangedFlag() {
        if (!this.initiating) {
            this.unsaved = true;
            this.flushTab();
        }
    }

    /**
     * 初始化信息
     */
    protected void initInfo() {
        this.initiating = true;
        this.definition.setDialect(this.getDialect());
        this.preview.setDialect(this.getDialect());
        if (this.newData) {
            this.unsaved = true;
            DBSequence defaults = this.target.newSequence();
            this.target.applySequenceDefaults(defaults);
            this.fillFields(defaults);
            NodeGroupUtil.disappear(this.getTab(), "action3");
        } else {
            this.sequence = this.target.selectSequence(this.sequence.getName());
            this.definition.text(this.sequence == null ? null : this.sequence.getCreateDefinition());
            this.fillFields(this.sequence);
            NodeGroupUtil.display(this.getTab(), "action3");
        }
        FXUtil.runPulse(() -> this.initiating = false);
    }

    /**
     * 把序列属性回填到表单
     *
     * @param sequence 序列
     */
    private void fillFields(DBSequence sequence) {
        this.minVal.clear();
        this.maxVal.clear();
        this.currentVal.clear();
        this.cacheSize.clear();
        this.incrementBy.clear();
        this.fieldSequence = sequence;
        if (sequence != null) {
            if (sequence.getMinVal() != null) {
                this.minVal.setValue(sequence.getMinVal());
            }
            if (sequence.getMaxVal() != null) {
                this.maxVal.setValue(sequence.getMaxVal());
            }
            if (sequence.getCurrentVal() != null) {
                this.currentVal.setValue(sequence.getCurrentVal());
            }
            if (sequence.getCacheSize() != null) {
                this.cacheSize.setValue(sequence.getCacheSize());
            }
            if (sequence.getIncrementBy() != null) {
                this.incrementBy.setValue(sequence.getIncrementBy());
            }
            this.order.setSelected(sequence.isOrder());
            this.cycle.setSelected(sequence.isCycle());
        } else {
            this.order.setSelected(false);
            this.cycle.setSelected(false);
        }
        this.applyFieldSupport();
    }

    /**
     * 按当前数据库和序列类型禁用不支持的字段。
     * <p>
     * 保留表单项位置，避免界面结构随序列类型跳动；禁用字段也不会在保存时组装成 DDL。
     */
    private void applyFieldSupport() {
        this.configureRow(this.maxRow, this.supportsField(ShellSequenceTarget.SequenceField.MAX));
        this.configureRow(this.minRow, this.supportsField(ShellSequenceTarget.SequenceField.MIN));
        this.configureRow(this.currentRow, this.supportsField(ShellSequenceTarget.SequenceField.CURRENT));
        this.configureRow(this.incrementRow, this.supportsField(ShellSequenceTarget.SequenceField.INCREMENT));
        this.configureRow(this.cacheRow, this.supportsField(ShellSequenceTarget.SequenceField.CACHE));
        this.cycle.setDisable(!this.supportsField(ShellSequenceTarget.SequenceField.CYCLE));
        this.order.setDisable(!(this.target != null && this.target.supportsSequenceOrder()));
    }

    /**
     * 禁用或启用整行表单。
     *
     * @param row       表单行
     * @param supported 是否支持
     */
    private void configureRow(HBox row, boolean supported) {
        if (row != null) {
            row.setDisable(!supported);
        }
    }

    /**
     * 当前表单模型是否支持指定字段。
     *
     * @param field 字段
     * @return 是否支持
     */
    private boolean supportsField(ShellSequenceTarget.SequenceField field) {
        return this.target != null && this.target.supportsSequenceField(this.fieldSequence, field);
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
            this.init(this.sequence, this.target);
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
            DBSequence temp = this.tempData();
            if (this.newData) {
                this.sequenceName = MessageBox.prompt(I18nHelper.pleaseInputSequenceName(), this.sequenceName, this.getWindow());
                if (this.sequenceName == null) {
                    return;
                }
                temp.setName(this.sequenceName);
                this.target.createSequence(temp);
                DBSequence created = this.target.selectSequence(this.sequenceName);
                this.target.getSequenceTypeChild().addSequence(created);
                this.initDBListener();
            } else {
                this.target.alertSequence(temp, this.sequence);
            }
            this.unsaved = false;
            this.newData = false;
            this.sequence = temp;
            this.initInfo();
            this.initPreview();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        } finally {
            this.flushTab();
        }
    }

    /**
     * 获取临时数据
     *
     * @return 临时数据
     */
    private DBSequence tempData() {
        DBSequence temp = this.target.newSequence();
        if (this.newData) {
            this.target.applySequenceDefaults(temp);
        }
        temp.setName(this.sequence == null ? null : this.sequence.getName());
        temp.setSchema(this.sequence == null ? null : this.sequence.getSchema());
        if (this.supportsField(ShellSequenceTarget.SequenceField.MIN) && !this.minVal.isBlank()) {
            temp.setMinVal(this.minVal.getValue());
        }
        if (this.supportsField(ShellSequenceTarget.SequenceField.MAX) && !this.maxVal.isBlank()) {
            temp.setMaxVal(this.maxVal.getValue());
        }
        if (this.supportsField(ShellSequenceTarget.SequenceField.CACHE) && !this.cacheSize.isBlank()) {
            temp.setCacheSize(this.cacheSize.getValue());
        }
        if (this.supportsField(ShellSequenceTarget.SequenceField.CURRENT) && !this.currentVal.isBlank()) {
            temp.setCurrentVal(this.currentVal.getValue());
        }
        if (this.supportsField(ShellSequenceTarget.SequenceField.INCREMENT) && !this.incrementBy.isBlank()) {
            temp.setIncrementBy(this.incrementBy.getValue());
        }
        temp.setOrder(this.target.supportsSequenceOrder() && this.order.isSelected());
        temp.setCycle(this.supportsField(ShellSequenceTarget.SequenceField.CYCLE) && this.cycle.isSelected());
        return temp;
    }

    /**
     * 初始化预览
     */
    private void initPreview() {
        DBSequence temp = this.tempData();
        String sql;
        if (this.newData) {
            DBSequenceCreateParam<DBSequence> param = new DBSequenceCreateParam<>(this.target.dbName(), this.target.schema());
            param.setSequence(temp);
            if (StringUtil.isBlank(param.getSequenceName())) {
                param.setSequenceName("Unnamed_Sequence");
            }
            sql = this.target.createSequenceSql(param);
        } else {
            DBSequenceAlertParam<DBSequence> param = new DBSequenceAlertParam<>(this.target.dbName(), this.target.schema());
            param.setSequence(temp);
            param.setOriginalSequence(this.sequence);
            param.setSchema(this.target.schema());
            param.setRestartSupported(this.target.supportsSequenceRestart());
            sql = this.target.alertSequenceSql(param);
        }
        this.preview.text(sql);
    }

    /**
     * 获取序列对象
     *
     * @return 序列对象
     */
    public DBSequence getSequence() {
        return this.sequence;
    }

    /**
     * 获取序列设计目标
     *
     * @return 设计目标
     */
    public ShellSequenceTarget<?> getTarget() {
        return this.target;
    }

    /**
     * 获取数据库方言
     *
     * @return 方言
     */
    private DBDialect getDialect() {
        return this.target == null ? null : this.target.getDialect();
    }

    /**
     * 是否未保存
     *
     * @return 是否未保存
     */
    public boolean isUnsaved() {
        return this.unsaved;
    }

    /**
     * 设置未保存标志
     *
     * @param unsaved 未保存标志
     */
    public void setUnsaved(boolean unsaved) {
        this.unsaved = unsaved;
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
        NodeUtil.nodeOnCtrlS(this.definition, this::save);
        NodeUtil.nodeOnCtrlS(this.preview, this::save);
        this.tabPane.selectedIndexChanged((observable, oldValue, newValue) -> {
            if (newValue.intValue() == 2) {
                this.initPreview();
            }
        });
    }
}
