package cn.oyzh.easyshell.tabs.db.event;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.event.ShellEventTarget;
import cn.oyzh.easyshell.fx.db.ShellDBEditor;
import cn.oyzh.easyshell.fx.db.event.ShellDBEventIntervalTypeCombobox;
import cn.oyzh.easyshell.fx.db.event.ShellDBEventOnCompletionCombobox;
import cn.oyzh.easyshell.fx.db.event.ShellDBEventStatusCombobox;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.DateTimeTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.button.FXRadioButton;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.plus.controls.toggle.FXToggleGroup;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.node.NodeUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.beans.value.ObservableValue;
import javafx.fxml.FXML;

/**
 * 统一事件设计页控制器。
 * <p>
 * 由 MySQL/MariaDB 两份逐行重复的实现合并而来。作用域、事件对象创建、定义编辑器、
 * CRUD 与 SQL 预览全部通过 {@link ShellEventTarget} 按方言分派；公共区只有调度计划、
 * 注释、定义者与预览的通用控件逻辑。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellDBEventDesignTabController extends RichTabController {

    /**
     * 事件对象
     */
    private DBEvent event;

    /**
     * 获取事件对象
     *
     * @return 事件对象
     */
    public DBEvent getEvent() {
        return event;
    }

    /**
     * 设计目标（库作用域节点）
     */
    private ShellEventTarget<?> target;

    /**
     * 获取设计目标
     *
     * @return 设计目标
     */
    public ShellEventTarget<?> getTarget() {
        return target;
    }

    /**
     * 定义编辑器所在页签（运行时填充方言编辑器）
     */
    @FXML
    private FixedTab definitionTab;

    /**
     * 定义编辑器
     */
    private ShellQueryEditor definition;

    /**
     * 预览
     */
    @FXML
    private ShellDBEditor preview;

    /**
     * 计划类型
     */
    @FXML
    private FXToggleGroup planType;

    /**
     * 单次类型
     */
    @FXML
    private FXRadioButton onetimeType;

    /**
     * 单次执行时间
     */
    @FXML
    private DateTimeTextField onetime;

    /**
     * 单次循环组件
     */
    @FXML
    private FXCheckBox onetimeInterval;

    /**
     * 单次循环值
     */
    @FXML
    private NumberTextField onetimeIntervalValue;

    /**
     * 单次循环类型
     */
    @FXML
    private ShellDBEventIntervalTypeCombobox onetimeIntervalType;

    /**
     * 周期类型
     */
    @FXML
    private FXRadioButton loopType;

    /**
     * 周期循环值
     */
    @FXML
    private NumberTextField loopIntervalValue;

    /**
     * 周期循环类型
     */
    @FXML
    private ShellDBEventIntervalTypeCombobox loopIntervalType;

    /**
     * 周期循环开始
     */
    @FXML
    private FXCheckBox loopStart;

    /**
     * 周期循环开始时间
     */
    @FXML
    private DateTimeTextField loopStartTime;

    /**
     * 周期循环开始组件
     */
    @FXML
    private FXCheckBox loopStartInterval;

    /**
     * 周期循环开始值
     */
    @FXML
    private NumberTextField loopStartIntervalValue;

    /**
     * 周期循环开始类型
     */
    @FXML
    private ShellDBEventIntervalTypeCombobox loopStartIntervalType;

    /**
     * 周期循环结束
     */
    @FXML
    private FXCheckBox loopEnd;

    /**
     * 周期循环结束时间
     */
    @FXML
    private DateTimeTextField loopEndTime;

    /**
     * 周期循环结束组件
     */
    @FXML
    private FXCheckBox loopEndInterval;

    /**
     * 周期循环结束值
     */
    @FXML
    private NumberTextField loopEndIntervalValue;

    /**
     * 周期循环结束类型
     */
    @FXML
    private ShellDBEventIntervalTypeCombobox loopEndIntervalType;

    /**
     * 切换面板
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * 注释
     */
    @FXML
    private FXTextArea comment;

    /**
     * 定义者
     */
    @FXML
    private FXTextField definer;

    /**
     * 状态
     */
    @FXML
    private ShellDBEventStatusCombobox status;

    /**
     * 完成时
     */
    @FXML
    private ShellDBEventOnCompletionCombobox onCompletion;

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
     * 执行初始化
     *
     * @param event  事件对象
     * @param target 设计目标
     */
    public void init(DBEvent event, ShellEventTarget<?> target) {
        this.target = target;
        this.event = event == null ? target.newEvent() : event;
        this.newData = this.event.isNew();
        StageManager.showMask(this.getWindow(), () -> FXUtil.runWait(this::doInit));
    }

    /** 重命名后按新名称原地重载（不走遮罩、不重复绑定监听）。 */
    public void reloadRenamed(String newName) {
        if (this.event == null) {
            return;
        }
        this.event.setName(newName);
        this.newData = false;
        this.initInfo();
    }

    /**
     * 执行初始化
     */
    private void doInit() {
        // 运行时按方言填充定义编辑器（兼容测试直接注入 dbItem/event 后调用 doInit）
        this.initDefinitionEditor();
        // 预览编辑器绑定方言（高亮/补全）
        if (this.preview != null) {
            this.preview.setDialect(this.target.getDialect());
        }
        // 初始化监听器
        this.initDBListener();
        // 初始化信息
        this.initInfo();
    }

    /**
     * 初始化定义编辑器（方言由 Target 提供）
     */
    private void initDefinitionEditor() {
        if (this.definition != null) {
            DBStatusListenerManager.unbindListener(this.definition, this.listener);
            this.definitionTab.content(this.definition);
        }
        this.definition = this.target.newEventEditor();
        if (this.definition == null) {
            return;
        }
        this.definition.initNode();
        this.definition.setFlexWidth("100%");
        this.definition.setFlexHeight("100%");
        this.definition.setLineNumbersEnabled(false);
        this.definitionTab.content(this.definition);
        this.target.bindEventCompletion(this.definition);
    }

    /**
     * 初始化数据监听器
     */
    private void initDBListener() {
        // 销毁监听器
        if (this.listener != null) {
            this.listener.destroy();
            // 基础
            DBStatusListenerManager.unbindListener(this.status, this.listener);
            DBStatusListenerManager.unbindListener(this.definer, this.listener);
            DBStatusListenerManager.unbindListener(this.comment, this.listener);
            DBStatusListenerManager.unbindListener(this.definition, this.listener);
            DBStatusListenerManager.unbindListener(this.onCompletion, this.listener);

            // 单次类型
            DBStatusListenerManager.unbindListener(this.onetime, this.listener);
            DBStatusListenerManager.unbindListener(this.onetimeType, this.listener);
            DBStatusListenerManager.unbindListener(this.onetimeInterval, this.listener);
            DBStatusListenerManager.unbindListener(this.onetimeIntervalValue, this.listener);
            DBStatusListenerManager.unbindListener(this.onetimeIntervalType, this.listener);

            // 周期类型
            DBStatusListenerManager.unbindListener(this.loopType, this.listener);
            DBStatusListenerManager.unbindListener(this.loopStart, this.listener);
            DBStatusListenerManager.unbindListener(this.loopStartTime, this.listener);
            DBStatusListenerManager.unbindListener(this.loopStartInterval, this.listener);
            DBStatusListenerManager.unbindListener(this.loopStartIntervalValue, this.listener);
            DBStatusListenerManager.unbindListener(this.loopStartIntervalType, this.listener);
            DBStatusListenerManager.unbindListener(this.loopEnd, this.listener);
            DBStatusListenerManager.unbindListener(this.loopEndTime, this.listener);
            DBStatusListenerManager.unbindListener(this.loopEndInterval, this.listener);
            DBStatusListenerManager.unbindListener(this.loopEndIntervalValue, this.listener);
            DBStatusListenerManager.unbindListener(this.loopEndIntervalType, this.listener);
        }
        // 初始化监听器
        this.listener = new DBStatusListener(this.event.getDbName() + ":" + this.event.getName()) {
            @Override
            public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
                initChangedFlag();
            }
        };

        // 基础
        DBStatusListenerManager.bindListener(this.status, this.listener);
        DBStatusListenerManager.bindListener(this.definer, this.listener);
        DBStatusListenerManager.bindListener(this.comment, this.listener);
        DBStatusListenerManager.bindListener(this.definition, this.listener);
        DBStatusListenerManager.bindListener(this.onCompletion, this.listener);

        // 单次类型
        DBStatusListenerManager.bindListener(this.onetime, this.listener);
        DBStatusListenerManager.bindListener(this.onetimeType, this.listener);
        DBStatusListenerManager.bindListener(this.onetimeInterval, this.listener);
        DBStatusListenerManager.bindListener(this.onetimeIntervalValue, this.listener);
        DBStatusListenerManager.bindListener(this.onetimeIntervalType, this.listener);

        // 周期类型
        DBStatusListenerManager.bindListener(this.loopType, this.listener);
        DBStatusListenerManager.bindListener(this.loopStart, this.listener);
        DBStatusListenerManager.bindListener(this.loopStartTime, this.listener);
        DBStatusListenerManager.bindListener(this.loopStartInterval, this.listener);
        DBStatusListenerManager.bindListener(this.loopStartIntervalValue, this.listener);
        DBStatusListenerManager.bindListener(this.loopStartIntervalType, this.listener);
        DBStatusListenerManager.bindListener(this.loopEnd, this.listener);
        DBStatusListenerManager.bindListener(this.loopEndTime, this.listener);
        DBStatusListenerManager.bindListener(this.loopEndInterval, this.listener);
        DBStatusListenerManager.bindListener(this.loopEndIntervalValue, this.listener);
        DBStatusListenerManager.bindListener(this.loopEndIntervalType, this.listener);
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
        // 更新初始化标志位
        this.initiating = true;

        // 清理旧设置
        this.onetime.clear();
        this.onetimeInterval.setSelected(false);
        this.onetimeIntervalValue.clear();
        this.onetimeIntervalType.selectFirst();
        this.loopStart.setSelected(false);
        this.loopStartTime.clear();
        this.loopStartInterval.setSelected(false);
        this.loopStartIntervalValue.clear();
        this.loopStartIntervalType.selectFirst();
        this.loopEnd.setSelected(false);
        this.loopEndTime.clear();
        this.loopEndInterval.setSelected(false);
        this.loopEndIntervalValue.clear();
        this.loopEndIntervalType.selectFirst();

        // 如果是新数据，则默认触发变更
        if (this.newData) {
            this.unsaved = true;
            this.definer.text(this.target.defaultDefiner());
            NodeGroupUtil.disappear(this.getTab(), "action3");
        } else {
            // 查询事件信息
            this.event = this.target.designSelectEvent(this.event.getName());
            // 初始化数据
            this.status.select(this.event.getEventStatus());
            this.definer.text(this.event.getDefiner());
            this.comment.text(this.event.getComment());
            this.definition.text(this.event.getDefinition());
            this.definition.forgetHistory();
            this.onCompletion.select(this.event.getOnCompletion());
            NodeGroupUtil.display(this.getTab(), "action3");
        }

        // 处理时间
        if (this.event.isRecurringType()) {
            this.loopType.setSelected(true);
            this.loopIntervalType.select(this.event.getIntervalField());
            this.loopIntervalValue.setValue(this.event.getIntervalValue());
            if (this.event.getStarts() != null) {
                this.loopStart.setSelected(true);
                this.loopStartTime.setValue(this.event.getStarts());
            }
            if (this.event.getEnds() != null) {
                this.loopEnd.setSelected(true);
                this.loopEndTime.setValue(this.event.getEnds());
            }
        } else {
            this.onetimeType.setSelected(true);
            if (this.event.getExecuteAt() != null) {
                this.onetime.setValue(this.event.getExecuteAt());
            } else {
                this.onetime.text("CURRENT_TIMESTAMP");
            }
        }

        // 标记为结束
        FXUtil.runPulse(() -> this.initiating = false);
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
            this.init(this.event, this.target);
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
     * 事件名称
     */
    private String eventName;

    /**
     * 执行保存
     */
    private void doSave() {
        try {
            // 创建临时对象
            DBEvent tempEvent = this.tempData();

            if (this.newData) {
                eventName = MessageBox.prompt(I18nHelper.pleaseInputEventName(), eventName, this.getWindow());
                if (eventName == null) {
                    return;
                }
                tempEvent.setName(eventName);
            } else {
                eventName = tempEvent.getName();
            }

            // 创建事件
            if (this.newData) {
                this.target.designCreateEvent(tempEvent);
                DBEvent event = this.target.designSelectEvent(eventName);
                this.target.getEventTypeChild().addEvent(event);
                this.initDBListener();
            } else {// 修改事件
                this.target.designAlertEvent(tempEvent);
            }
            // 更新保存标志位
            this.unsaved = false;
            // 更新新数据标志位
            this.newData = false;
            this.event = tempEvent;
            // 刷新tab
            this.initInfo();
            // 初始化预览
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
    private DBEvent tempData() {
        // 创建临时对象
        DBEvent temp = this.target.newEvent();

        // 基本信息处理
        temp.setName(this.event.getName());
        temp.setDbName(this.event.getDbName());

        // 定义者
        if (!StringUtil.equalsIgnoreCase(this.event.getDefiner(), this.definer.getTextTrim())) {
            temp.setDefiner(this.definer.getTextTrim());
        }

        // 注释
        if (!StringUtil.equalsIgnoreCase(this.event.getComment(), this.comment.getTextTrim())) {
            temp.setComment(this.comment.getTextTrim());
        }

        // 定义
        if (!StringUtil.equalsIgnoreCase(this.event.getDefinition(), this.definition.getTextTrim())) {
            temp.setDefinition(this.definition.getTextTrim());
        }

        // 状态
        if (!this.status.isSameStatus(this.event.getEventStatus())) {
            temp.setEventStatus(this.status.getSelectedItem());
        }

        // 完成时
        if (!StringUtil.equalsIgnoreCase(this.event.getOnCompletion(), this.onCompletion.getSelectedItem())) {
            temp.setOnCompletion(this.onCompletion.getSelectedItem());
        }

        // 类型
        temp.setType(this.planType.selectedUserData());
        // 时间
        if (temp.isOnTimeType()) {
            temp.setExecuteAt(this.onetime.getValue());
            if (this.onetimeInterval.isSelected()) {
                temp.setIntervalValue(this.onetimeIntervalValue.getIntValue());
                temp.setIntervalField(this.onetimeIntervalType.getSelectedItem());
            }
        } else {
            temp.setIntervalValue(this.loopIntervalValue.getIntValue());
            temp.setIntervalField(this.loopIntervalType.getSelectedItem());
            if (this.loopStart.isSelected()) {
                temp.setStarts(this.loopStartTime.getValue());
                if (this.loopStartInterval.isSelected()) {
                    temp.setStartIntervalValue(this.loopStartIntervalValue.getIntValue());
                    temp.setStartIntervalField(this.loopStartIntervalType.getSelectedItem());
                }
            }
            if (this.loopEnd.isSelected()) {
                temp.setEnds(this.loopEndTime.getValue());
                if (this.loopEndInterval.isSelected()) {
                    temp.setEndIntervalValue(this.loopEndIntervalValue.getIntValue());
                    temp.setEndIntervalField(this.loopEndIntervalType.getSelectedItem());
                }
            }
        }
        return temp;
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.onetimeType.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.onetime.setDisable(false);
                this.onetimeInterval.setDisable(false);
            } else {
                this.onetime.setDisable(true);
                this.onetimeInterval.setDisable(true);
            }
        });
        this.onetimeInterval.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.onetimeIntervalType.setDisable(false);
                this.onetimeIntervalValue.setDisable(false);
            } else {
                this.onetimeIntervalType.setDisable(true);
                this.onetimeIntervalValue.setDisable(true);
            }
        });
        this.loopType.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.loopIntervalType.setDisable(false);
                this.loopIntervalValue.setDisable(false);

                this.loopStart.setDisable(false);
                if (this.loopStart.isSelected()) {
                    this.loopStartInterval.setDisable(false);
                    if (this.loopStartInterval.isSelected()) {
                        this.loopStartIntervalType.setDisable(false);
                        this.loopStartIntervalValue.setDisable(false);
                    }
                }

                this.loopEnd.setDisable(false);
                if (this.loopEnd.isSelected()) {
                    this.loopEndInterval.setDisable(false);
                    if (this.loopEndInterval.isSelected()) {
                        this.loopEndIntervalType.setDisable(false);
                        this.loopEndIntervalValue.setDisable(false);
                    }
                }
            } else {
                this.loopIntervalType.setDisable(true);
                this.loopIntervalValue.setDisable(true);
                this.loopStart.setDisable(true);
                this.loopStartInterval.setDisable(true);
                this.loopEnd.setDisable(true);
                this.loopEndInterval.setDisable(true);
            }
        });
        this.loopStart.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.loopStartTime.setDisable(false);
                this.loopStartInterval.setDisable(false);
                if (this.loopStartInterval.isSelected()) {
                    this.loopStartIntervalType.setDisable(false);
                    this.loopStartIntervalValue.setDisable(false);
                }
            } else {
                this.loopStartTime.setDisable(true);
                this.loopStartInterval.setDisable(true);
            }
        });
        this.loopEnd.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.loopEndTime.setDisable(false);
                this.loopEndInterval.setDisable(false);
                if (this.loopEndInterval.isSelected()) {
                    this.loopEndIntervalType.setDisable(false);
                    this.loopEndIntervalValue.setDisable(false);
                }
            } else {
                this.loopEndTime.setDisable(true);
                this.loopEndInterval.setDisable(true);
            }
        });
        this.loopStartInterval.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.loopStartIntervalValue.setDisable(false);
                this.loopStartIntervalType.setDisable(false);
            } else {
                this.loopStartIntervalValue.setDisable(true);
                this.loopStartIntervalType.setDisable(true);
            }
        });
        this.loopEndInterval.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.loopEndIntervalValue.setDisable(false);
                this.loopEndIntervalType.setDisable(false);
            } else {
                this.loopEndIntervalValue.setDisable(true);
                this.loopEndIntervalType.setDisable(true);
            }
        });
        this.loopStartInterval.disableProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.loopStartIntervalValue.setDisable(newValue);
                this.loopStartIntervalType.setDisable(newValue);
            }
        });
        this.loopEndInterval.disableProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.loopEndIntervalValue.setDisable(newValue);
                this.loopEndIntervalType.setDisable(newValue);
            }
        });

        // 监听事件
        NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
        NodeUtil.nodeOnCtrlS(this.definer, this::save);
        NodeUtil.nodeOnCtrlS(this.comment, this::save);
        NodeUtil.nodeOnCtrlS(this.status, this::save);
        NodeUtil.nodeOnCtrlS(this.onetime, this::save);
        NodeUtil.nodeOnCtrlS(this.onetimeIntervalValue, this::save);
        NodeUtil.nodeOnCtrlS(this.loopStartTime, this::save);
        NodeUtil.nodeOnCtrlS(this.loopStartIntervalValue, this::save);
        NodeUtil.nodeOnCtrlS(this.loopEndTime, this::save);
        NodeUtil.nodeOnCtrlS(this.loopEndIntervalValue, this::save);
        NodeUtil.nodeOnCtrlS(this.preview, this::save);
        // 切换面板监听
        this.tabPane.selectedIndexChanged((observable, oldValue, newValue) -> {
            if (newValue.intValue() == 3) {
                this.initPreview();
            }
        });
    }

    /**
     * 初始化预览
     */
    private void initPreview() {
        String sql;
        DBEvent tempEvent = this.tempData();
        if (this.newData) {
            if (StringUtil.isBlank(tempEvent.getName())) {
                tempEvent.setName("Unnamed_Event");
            }
            DBEventCreateParam<DBEvent> param = new DBEventCreateParam<>(this.target.dbName(), this.target.schema());
            param.setEvent(tempEvent);
            sql = this.target.createEventSql(param);
        } else {
            DBEventAlertParam<DBEvent> param = new DBEventAlertParam<>(this.target.dbName(), this.target.schema());
            param.setEvent(tempEvent);
            sql = this.target.alertEventSql(param);
        }
        this.preview.text(sql);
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
     * 设置未保存标志
     *
     * @param unsaved 未保存标志
     */
    public void setUnsaved(boolean unsaved) {
        this.unsaved = unsaved;
    }
}
