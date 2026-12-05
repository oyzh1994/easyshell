package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.gui.text.field.ChooseTextField;
import cn.oyzh.fx.plus.chooser.DirChooserHelper;
import cn.oyzh.fx.plus.chooser.FileChooserHelper;
import cn.oyzh.fx.plus.chooser.FileExtensionFilter;
import javafx.geometry.Bounds;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;

import java.io.File;

/**
 * 驱动文件选择输入框：可选单个 jar，也可选包含多个 jar 的目录。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverPathField extends ChooseTextField {

    @Override
    public void initNode() {
        super.initNode();
        this.setEditable(true);
        this.setAction(this::choose);
    }

    /**
     * 执行choose处理
     */
    private void choose() {
        ContextMenu menu = new ContextMenu();
        MenuItem fileItem = new MenuItem(ShellI18nHelper.driverChooseFile());
        fileItem.setOnAction(event -> {
            File file = FileChooserHelper.choose(ShellI18nHelper.driverChooseFile(),
                    new FileExtensionFilter("JAR", "*.jar"), this.getWindow());
            if (file != null) {
                this.setText(file.getAbsolutePath());
            }
        });
        MenuItem dirItem = new MenuItem(ShellI18nHelper.driverChooseDir());
        dirItem.setOnAction(event -> {
            File dir = DirChooserHelper.choose(ShellI18nHelper.driverChooseDir(), null, this.getWindow());
            if (dir != null) {
                this.setText(dir.getAbsolutePath());
            }
        });
        menu.getItems().addAll(fileItem, dirItem);
        Bounds bounds = this.localToScreen(this.getBoundsInLocal());
        if (bounds != null) {
            menu.show(this, bounds.getMaxX() - 40, bounds.getMaxY());
        } else {
            menu.show(this, this.getScene().getWindow().getX(), this.getScene().getWindow().getY());
        }
    }
}
