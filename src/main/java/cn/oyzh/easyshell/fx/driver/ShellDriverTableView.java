package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.AddSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.database.InstallSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.database.ListSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.database.VerifySVGGlyph;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 驱动列表。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverTableView extends FXTableView<JdbcDriver> {

    {
        this.setFixedCellSize(58);
        this.getStyleClass().add("driver-table");
        TableViewUtil.copyCellDataOnDoubleClicked(this);
    }

    private Runnable importAction;

    private Runnable installAction;

    private Runnable installedAction;

    private Runnable removeAction;

    private Runnable verifyAction;

    private Runnable refreshAction;

    private Runnable openDirAction;

    public Runnable getImportAction() {
        return importAction;
    }

    public void setImportAction(Runnable importAction) {
        this.importAction = importAction;
    }

    public Runnable getInstallAction() {
        return installAction;
    }

    public void setInstallAction(Runnable installAction) {
        this.installAction = installAction;
    }

    public Runnable getInstalledAction() {
        return installedAction;
    }

    public void setInstalledAction(Runnable installedAction) {
        this.installedAction = installedAction;
    }

    public Runnable getRemoveAction() {
        return removeAction;
    }

    public void setRemoveAction(Runnable removeAction) {
        this.removeAction = removeAction;
    }

    public Runnable getVerifyAction() {
        return verifyAction;
    }

    public void setVerifyAction(Runnable verifyAction) {
        this.verifyAction = verifyAction;
    }

    public Runnable getRefreshAction() {
        return refreshAction;
    }

    public void setRefreshAction(Runnable refreshAction) {
        this.refreshAction = refreshAction;
    }

    public Runnable getOpenDirAction() {
        return openDirAction;
    }

    public void setOpenDirAction(Runnable openDirAction) {
        this.openDirAction = openDirAction;
    }

    @Override
    protected void initEvenListener() {
        super.initEvenListener();
        this.setOnContextMenuRequested(event -> {
            List<? extends MenuItem> items = this.getMenuItems();
            if (CollectionUtil.isNotEmpty(items)) {
                this.showContextMenu(items, event.getScreenX(), event.getScreenY());
            } else {
                this.clearContextMenu();
            }
        });
    }

    @Override
    public List<? extends MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.menuItem(ShellI18nHelper.driverImport(),
                new AddSVGGlyph(), this.importAction));
        JdbcDriver selected = this.getSelectedItem();
        if (selected != null && !selected.isCustom()) {
            FXMenuItem install = new FXMenuItem(new InstallSVGGlyph(),
                    ShellI18nHelper.driverInstall(), this.installAction);
            install.setDisable(!selected.isAutoDownload());
            items.add(install);
        }
        items.add(new FXMenuItem(new ListSVGGlyph(),
                ShellI18nHelper.driverInstalled(), this.installedAction));
        FXMenuItem remove = MenuItemHelper.delete(this.removeAction);
        remove.setDisable(this.getSelectedItems().isEmpty());
        items.add(remove);
        MenuItem verify = MenuItemHelper.menuItem(ShellI18nHelper.driverTest(), new VerifySVGGlyph(), this.verifyAction);
        verify.setDisable(this.getSelectedItems().isEmpty());
        items.add(verify);
        items.add(MenuItemHelper.refresh(this.refreshAction));
        items.add(new FXMenuItem(new OpenSVGGlyph(), ShellI18nHelper.driverOpen(), this.openDirAction));
        return items;
    }
}
