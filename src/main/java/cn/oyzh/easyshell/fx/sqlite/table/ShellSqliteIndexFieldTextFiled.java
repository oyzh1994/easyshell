package cn.oyzh.easyshell.fx.sqlite.table;

import cn.oyzh.easyshell.fx.db.ShellDBIndexColumnListView;
import cn.oyzh.easyshell.popups.db.ShellDBIndexFieldPopupController;
import cn.oyzh.easyshell.sqlite.column.SQLiteColumn;
import cn.oyzh.fx.db.DBIndexColumn;
import cn.oyzh.fx.gui.text.field.ChooseTextField;
import cn.oyzh.fx.plus.window.PopupAdapter;
import cn.oyzh.fx.plus.window.PopupManager;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * SQLite索引字段选择框。
 * <p>
 * SQLite 索引字段仅为名称、无前缀长度等扩展属性，复用统一索引字段弹窗的名称模式。
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class ShellSqliteIndexFieldTextFiled extends ChooseTextField {

    private List<? extends SQLiteColumn> columnList;

    private List<String> columns;

    private PopupAdapter popup;

    public ShellSqliteIndexFieldTextFiled() {
    }

    /**
     * 构造索引字段选择框。
     *
     * @param columnList 可选字段列表
     * @param columns    已选字段列表
     */
    public ShellSqliteIndexFieldTextFiled(List<? extends SQLiteColumn> columnList, Collection<String> columns) {
        this.columnList = columnList;
        this.setColumns(new ArrayList<>(columns));
    }

    /**
     * 设置可选字段列表。
     *
     * @param columnList 可选字段列表
     */
    public void setColumnList(List<? extends SQLiteColumn> columnList) {
        this.columnList = columnList;
    }

    protected void initPopup() {
        this.disable();
        this.popup = PopupManager.parsePopup(ShellDBIndexFieldPopupController.class);
        this.popup.setProp("columns", this.columns);
        this.popup.setProp("columnList", this.columnList);
        this.popup.setProp("onSubmit", (Runnable) () -> {
            this.enable();
            this.skin().resetButtonColor();
            ShellDBIndexColumnListView listView = this.listView();
            if (listView != null) {
                List<String> list = new ArrayList<>();
                for (DBIndexColumn column : listView.getColumns()) {
                    if (column.getColumnName() != null) {
                        list.add(column.getColumnName());
                    }
                }
                this.columns = list;
            }
            this.initText();
        });
        this.popup.popup().setOnHiding(event -> {
            this.enable();
            this.skin().resetButtonColor();
        });
        this.popup.showPopup(this);
    }

    /**
     * 设置已选字段列表。
     *
     * @param columns 字段列表
     */
    public void setColumns(List<String> columns) {
        this.columns = columns == null ? new ArrayList<>() : columns;
        this.initText();
    }

    protected void initText() {
        String text = String.join(", ", this.columns);
        this.setText(text);
        this.setTipText(text);
    }

    protected ShellDBIndexColumnListView listView() {
        if (this.popup != null && this.popup.content() != null) {
            return (ShellDBIndexColumnListView) this.popup.content().lookup("#listView");
        }
        return null;
    }

    public List<String> getColumns() {
        return this.columns;
    }

    @Override
    public void initNode() {
        super.setAction(this::initPopup);
        this.setPromptText(I18nHelper.pleaseSelectField());
        super.initNode();
    }
}
