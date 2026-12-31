package cn.oyzh.easyshell.tabs.tdengine.table;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.fx.tdengine.table.ShellTdengineStableSelectTextField;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.plus.gui.label.AccentLabel;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.layout.HBox;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * TDengine 表选项面板。
 * <p>
 * 新建表时可选择普通表或超级表；普通表可从当前库已有超级表中选择所属超级表创建子表并填写标签值。
 * 已有表只读展示表类型与所属超级表，TDengine 不支持表重命名。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineTableOptionsController implements ShellDBTableOptions {

    /**
     * 表类型
     */
    @FXML
    private FXComboBox<String> tableType;

    /**
     * 所属超级表
     */
    @FXML
    private ShellTdengineStableSelectTextField stableName;

    /**
     * 标签值区域
     */
    @FXML
    private FXVBox tagValuesBox;

    /**
     * 标签值输入框（标签名 -> 输入框）
     */
    private final Map<String, FXTextField> tagFields = new LinkedHashMap<>();

    /**
     * 已加载的超级表标签列
     */
    private final List<TdengineColumn> tagColumns = new ArrayList<>();

    /**
     * 目标对象
     */
    private ShellTableTarget<?> target;

    /**
     * 当前连接
     */
    private ShellTdengineClient client;

    /**
     * 当前数据库
     */
    private String database;

    /**
     * 已加载标签的超级表
     */
    private String loadedStable;

    /**
     * 外部状态监听器
     */
    private DBStatusListener statusListener;

    /**
     * 普通表文案
     */
    private String normalText;

    /**
     * 超级表文案
     */
    private String stableText;

    /**
     * 是否新建表
     */
    private boolean newData;

    /**
     * 是否正在初始化
     */
    private boolean initiating;

    /**
     * 内部监听器是否已绑定
     */
    private boolean listenersBound;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        this.target = target;
        this.client = target != null && target.client() instanceof ShellTdengineClient shellClient ? shellClient : null;
        this.database = table != null && StringUtil.isNotBlank(table.getDbName()) ? table.getDbName()
                : (target == null ? null : target.dbName());
        this.newData = newData;
        boolean stableTable = table instanceof TdengineTable tdengine && tdengine.isStable();
        String selectedStable = newData && !stableTable && table instanceof TdengineTable tdengine
                ? StringUtil.blankToDefault(tdengine.getStableName(), "").trim() : "";
        List<String> stables = newData ? this.loadStableNames() : List.of();
        List<TdengineColumn> initialTags = newData && StringUtil.isNotBlank(selectedStable)
                ? this.loadStableTagColumns(selectedStable) : List.of();
        String normalLabel = I18nResourceBundle.i18nString("shell.tdengine.normalTable");
        String stableLabel = I18nResourceBundle.i18nString("shell.tdengine.stable");
        FXUtil.runWait(() -> {
            this.bindInternalListeners();
            this.normalText = normalLabel;
            this.stableText = stableLabel;
            this.initiating = true;
            try {
                this.tableType.setItem(List.of(this.normalText, this.stableText));
                this.tableType.setPromptText(null);
                this.stableName.clearItemList();
                this.clearTagValues();
                if (newData) {
                    this.stableName.setStables(stables);
                    this.tableType.setDisable(false);
                    this.tableType.value(stableTable ? this.stableText : this.normalText);
                    this.stableName.setDisable(stableTable);
                    this.stableName.text(selectedStable);
                    if (StringUtil.isNotBlank(selectedStable) && initialTags != null && !initialTags.isEmpty()) {
                        this.applyTagRows(selectedStable, initialTags);
                    }
                } else {
                    this.tableType.setDisable(true);
                    this.stableName.setDisable(true);
                    if (stableTable) {
                        this.tableType.value(this.stableText);
                        this.stableName.text("");
                    } else {
                        this.tableType.value(this.normalText);
                        this.stableName.text(table instanceof TdengineTable tdengine
                                ? StringUtil.blankToDefault(tdengine.getStableName(), "") : "");
                    }
                }
            } finally {
                this.initiating = false;
            }
        });
    }

    /**
     * 绑定内部交互监听器（动态加载面板不会触发 onTabInit）
     */
    private void bindInternalListeners() {
        if (this.listenersBound) {
            return;
        }
        this.listenersBound = true;
        this.tableType.selectedItemChanged((observable, oldValue, newValue) -> this.onTableTypeChanged());
        this.stableName.selectedItemChanged(this::onStableTextChanged);
        this.stableName.addTextChangeListener((observable, oldValue, newValue) -> this.onStableTextChanged(newValue));
    }

    /**
     * 加载当前数据库超级表名称列表
     */
    private List<String> loadStableNames() {
        if (this.client == null || StringUtil.isBlank(this.database)) {
            return List.of();
        }
        try {
            List<TdengineTable> stables = this.client.selectStables(new DBTableSelectParam(this.database, null));
            List<String> names = new ArrayList<>();
            for (TdengineTable stable : stables) {
                if (StringUtil.isNotBlank(stable.getName())) {
                    names.add(stable.getName());
                }
            }
            return names;
        } catch (Exception ex) {
            JulLog.warn("Load TDengine stable list failed: {}", ex.getMessage());
            return List.of();
        }
    }

    /**
     * 表类型变更
     */
    private void onTableTypeChanged() {
        if (this.initiating) {
            return;
        }
        boolean stable = this.isStableType();
        this.stableName.setDisable(stable);
        if (stable) {
            this.initiating = true;
            try {
                this.stableName.text("");
            } finally {
                this.initiating = false;
            }
        }
        this.clearTagValues();
    }

    /**
     * 超级表文本或选中项变更
     *
     * @param value 超级表文本
     */
    private void onStableTextChanged(String value) {
        if (this.initiating || !this.newData || this.isStableType()) {
            return;
        }
        String stable = this.resolveAvailableStable(value);
        if (stable == null) {
            if (StringUtil.isNotBlank(value) || StringUtil.isNotBlank(this.loadedStable)) {
                this.clearTagValues();
            }
            return;
        }
        if (!StringUtil.equalsIgnoreCase(stable, this.loadedStable)) {
            this.loadStableTags(stable);
        }
    }

    /**
     * 查询指定超级表的标签列
     *
     * @param stable 超级表名称
     * @return 标签列，查询失败返回 null
     */
    private List<TdengineColumn> loadStableTagColumns(String stable) {
        if (this.client == null || StringUtil.isBlank(stable) || StringUtil.isBlank(this.database)) {
            return List.of();
        }
        try {
            List<TdengineColumn> columns = this.client.selectColumns(
                    new DBColumnSelectParam(this.database, null, stable));
            List<TdengineColumn> tags = new ArrayList<>();
            for (DBColumn column : columns) {
                if (column instanceof TdengineColumn tag && tag.isTag()) {
                    tags.add(tag);
                }
            }
            return tags;
        } catch (Exception ex) {
            JulLog.warn("Load TDengine stable tags failed: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * 加载指定超级表的标签列并生成标签值输入框
     *
     * @param stable 超级表名称
     */
    private void loadStableTags(String stable) {
        List<TdengineColumn> tags = this.loadStableTagColumns(stable);
        FXUtil.runWait(() -> {
            if (tags == null) {
                this.clearTagValues();
            } else {
                this.applyTagRows(stable, tags);
            }
        });
    }

    /**
     * 在界面线程应用标签列与标签值输入框
     *
     * @param stable 超级表名称
     * @param tags   标签列
     */
    private void applyTagRows(String stable, List<TdengineColumn> tags) {
        this.clearTagValues();
        if (StringUtil.isBlank(stable) || tags == null || tags.isEmpty()) {
            return;
        }
        this.loadedStable = stable;
        this.tagColumns.addAll(tags);
        for (TdengineColumn tag : tags) {
            this.addTagRow(tag);
        }
        this.tagValuesBox.setVisible(true);
        this.tagValuesBox.setManaged(true);
    }

    /**
     * 生成单个标签值输入行
     *
     * @param tag 标签列
     */
    private void addTagRow(TdengineColumn tag) {
        FXHBox row = new FXHBox();
        row.setFlexWidth("100%");
        row.setRealHeight(36);
        AccentLabel label = new AccentLabel();
        label.setText(tag.getName());
        label.setRealWidth(110);
        label.setRealHeight(26);
        HBox.setMargin(label, new Insets(8, 0, 0, 20));
        FXTextField field = new FXTextField();
        field.setRealHeight(26);
        field.setFlexWidth("100% - 160");
        field.setPromptText("NULL");
        HBox.setMargin(field, new Insets(8, 0, 0, 10));
        if (this.statusListener != null) {
            DBStatusListenerManager.bindListener(field, this.statusListener);
        }
        row.getChildren().addAll(label, field);
        this.tagFields.put(tag.getName(), field);
        this.tagValuesBox.getChildren().add(row);
    }

    /**
     * 清空标签值区域
     */
    private void clearTagValues() {
        this.tagFields.clear();
        this.tagColumns.clear();
        this.loadedStable = null;
        this.tagValuesBox.getChildren().clear();
        this.tagValuesBox.setVisible(false);
        this.tagValuesBox.setManaged(false);
    }

    /**
     * 是否超级表类型
     */
    private boolean isStableType() {
        return Objects.equals(this.tableType.getValue(), this.stableText);
    }

    /**
     * 解析可用的超级表名称
     *
     * @param value 输入或选中的文本
     * @return 实际超级表名称，未匹配返回 null
     */
    private String resolveAvailableStable(String value) {
        String text = StringUtil.blankToDefault(value, "").trim();
        if (StringUtil.isBlank(text)) {
            return null;
        }
        for (String stable : this.stableName.getStables()) {
            if (StringUtil.equalsIgnoreCase(stable, text)) {
                return stable;
            }
        }
        if (StringUtil.isNotBlank(this.loadedStable) && StringUtil.equalsIgnoreCase(this.loadedStable, text)) {
            return this.loadedStable;
        }
        return null;
    }

    @Override
    public void apply(DBTable table) {
        if (!(table instanceof TdengineTable tdengine)) {
            return;
        }
        if (!this.newData) {
            if (tdengine.isChild()) {
                return;
            }
            String type = this.isStableType() ? TdengineTable.TYPE_STABLE : TdengineTable.TYPE_NORMAL;
            if (!Objects.equals(type, tdengine.getType())) {
                tdengine.setType(type);
                tdengine.setChanged(true);
            }
            return;
        }
        if (this.isStableType()) {
            if (!TdengineTable.TYPE_STABLE.equals(tdengine.getType())) {
                tdengine.setType(TdengineTable.TYPE_STABLE);
                tdengine.setChanged(true);
            }
            if (StringUtil.isNotBlank(tdengine.getStableName())) {
                tdengine.setStableName(null);
                tdengine.setChanged(true);
            }
            if (tdengine.getTagColumns() != null) {
                tdengine.setTagColumns(null);
                tdengine.setTagValues(null);
            }
            return;
        }
        String text = StringUtil.blankToDefault(this.stableName.getText(), "").trim();
        String stableName = this.resolveAvailableStable(text);
        if (stableName == null) {
            if (StringUtil.isNotBlank(text)) {
                throw new IllegalArgumentException("TDengine super table does not exist: " + text);
            }
            if (!TdengineTable.TYPE_NORMAL.equals(tdengine.getType())) {
                tdengine.setType(TdengineTable.TYPE_NORMAL);
                tdengine.setChanged(true);
            }
            if (StringUtil.isNotBlank(tdengine.getStableName())) {
                tdengine.setStableName(null);
                tdengine.setChanged(true);
            }
            if (tdengine.getTagColumns() != null) {
                tdengine.setTagColumns(null);
                tdengine.setTagValues(null);
            }
            return;
        }
        if (!TdengineTable.TYPE_CHILD.equals(tdengine.getType())) {
            tdengine.setType(TdengineTable.TYPE_CHILD);
            tdengine.setChanged(true);
        }
        if (!Objects.equals(stableName, tdengine.getStableName())) {
            tdengine.setStableName(stableName);
            tdengine.setChanged(true);
        }
        tdengine.setTagColumns(new ArrayList<>(this.tagColumns));
        Map<String, String> values = new LinkedHashMap<>();
        for (TdengineColumn tag : this.tagColumns) {
            FXTextField field = this.tagFields.get(tag.getName());
            String value = field == null ? null : field.getText();
            values.put(tag.getName(), StringUtil.isBlank(value) ? null : value);
        }
        tdengine.setTagValues(values);
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        this.statusListener = listener;
        if (listener == null) {
            return;
        }
        DBStatusListenerManager.bindListener(this.tableType, listener);
        DBStatusListenerManager.bindListener(this.stableName, listener);
        for (FXTextField field : this.tagFields.values()) {
            DBStatusListenerManager.bindListener(field, listener);
        }
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        if (listener == null) {
            return;
        }
        DBStatusListenerManager.unbindListener(this.tableType, listener);
        DBStatusListenerManager.unbindListener(this.stableName, listener);
        for (FXTextField field : this.tagFields.values()) {
            DBStatusListenerManager.unbindListener(field, listener);
        }
        if (this.statusListener == listener) {
            this.statusListener = null;
        }
    }
}
