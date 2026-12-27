package cn.oyzh.easyshell.fx.docker;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.ssh.docker.ShellDockerExec;
import cn.oyzh.easyshell.ssh.docker.ShellDockerImage;
import cn.oyzh.easyshell.ssh.docker.ShellDockerImageHistory;
import cn.oyzh.easyshell.ssh.docker.ShellDockerParser;
import cn.oyzh.easyshell.ssh.docker.ShellDockerRmi;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.input.KeyEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Docker 镜像表格视图
 *
 * @author oyzh
 * @since 2025-03-13
 */
public class ShellDockerImageTableView extends FXTableView<ShellDockerImage> {

    {
        TableViewUtil.copyCellDataOnDoubleClicked(this);
    }

    @Override
    protected void initEvenListener() {
        super.initEvenListener();
        // 右键菜单事件
        this.setOnContextMenuRequested(e -> {
            List<? extends MenuItem> items = this.getMenuItems();
            if (CollectionUtil.isNotEmpty(items)) {
                this.showContextMenu(items, e.getScreenX() , e.getScreenY());
            } else {
                this.clearContextMenu();
            }
        });
        // 快捷键
        this.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            //if (KeyboardUtil.info_keyCombination.match(event)) {// 镜像信息
            //    this.imageInspect(this.getSelectedItem());
            //    event.consume();
            //}
            if (KeyboardUtil.delete_keyCombination.match(event)) {// 删除镜像
                this.deleteImage(this.getSelectedItem(), false);
                event.consume();
            }
        });
    }

    /**
     * docker 执行器
     */
    private ShellDockerExec exec;

    /**
     * 设置 docker 执行器
     *
     * @param exec docker 执行器
     */
    public void setExec(ShellDockerExec exec) {
        this.exec = exec;
    }

    /**
     * 获取 docker 执行器
     *
     * @return docker 执行器
     */
    public ShellDockerExec getExec() {
        return exec;
    }

    /**
     * 镜像列表
     */
    private List<ShellDockerImage> images;

    /**
     * 加载镜像列表
     */
    public void loadImage() {
        String output = this.exec.docker_images();
        this.images = ShellDockerParser.images(output);
        this.setItem(this.doFilter(this.images));
    }

    /**
     * 过滤文本
     */
    private String filterText;

    /**
     * 设置过滤文本
     *
     * @param filterText 过滤文本
     */
    public void setFilterText(String filterText) {
        if (!StringUtil.equals(this.filterText, filterText)) {
            this.filterText = filterText;
            this.refreshImage();
        }
    }

    /**
     * 刷新镜像列表
     */
    public void refreshImage() {
        if (this.images == null) {
            this.loadImage();
        } else {
            this.setItem(this.doFilter(this.images));
        }
    }

    /**
     * 按过滤文本筛选镜像
     *
     * @param files 镜像列表
     * @return 筛选后的镜像列表
     */
    private List<ShellDockerImage> doFilter(List<ShellDockerImage> files) {
        if (CollectionUtil.isNotEmpty(files)) {
            return files.stream()
                    .filter(f -> {
                        if (StringUtil.isEmpty(this.filterText)) {
                            return true;
                        }
                        return StringUtil.containsIgnoreCase(f.getImageId(), this.filterText)
                                || StringUtil.containsIgnoreCase(f.getRepository(), this.filterText)
                                || StringUtil.containsIgnoreCase(f.getTag(), this.filterText);
                    })
                    .collect(Collectors.toList());
        }
        return files;
    }

    /**
     * 删除镜像
     *
     * @param image 镜像
     * @param force 是否强制
     */
    public void deleteImage(ShellDockerImage image, boolean force) {
        if (image == null) {
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.confirmDeleteImage(image.getRepository()), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                ShellDockerRmi rmi = new ShellDockerRmi();
                rmi.setForce(force);
                rmi.setImageName(image.getImageName());
                String output = this.exec.docker_rmi(rmi);
//                if (force) {
//                    output = this.exec.docker_rmi_f(image.getImageId());
//                } else {
//                    output = this.exec.docker_rmi(image.getImageId());
//                }
                if (StringUtil.isNotBlank(output)) {
                    this.images.remove(image);
                    this.refreshImage();
                } else {
                    MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                }
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 运行镜像
     *
     * @param image 镜像
     */
    public void runImage(ShellDockerImage image) {
        if (image == null) {
            return;
        }
        ShellViewFactory.runImage(this.exec, image);
    }

    /**
     * 保存镜像
     *
     * @param image 镜像
     */
    public void saveImage(ShellDockerImage image) {
        if (image == null) {
            return;
        }
        ShellViewFactory.saveImage(this.exec, image);
    }

    /**
     * 镜像标签
     *
     * @param image 镜像
     */
    public void tagImage(ShellDockerImage image) {
        if (image == null) {
            return;
        }
        ShellViewFactory.tagImage(this.exec, image);
    }

    /**
     * 镜像审查
     *
     * @param image 镜像
     */
    public void imageInspect(ShellDockerImage image) {
        if (image == null) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                String output = this.exec.docker_inspect(image.getImageId());
                if (StringUtil.isBlank(output)) {
                    MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                } else {
                    ShellViewFactory.dockerInspect(output, true);
                }
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 查看镜像历史
     */
    public void imageHistory() {
        ShellDockerImage image = this.getSelectedItem();
        StageManager.showMask(this.getWindow(), () -> {
            try {
                String output = this.exec.docker_history(image.getImageId());
                List<ShellDockerImageHistory> histories = ShellDockerParser.history(output);
//                FXUtil.runLater(() -> {
//                    StageAdapter adapter = StageManager.parseStage(ShellDockerImageHistoryController.class);
//                    adapter.setProp("histories", histories);
//                    adapter.display();
//                });
                ShellViewFactory.dockerHistory(histories);
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    @Override
    public List<? extends MenuItem> getMenuItems() {
        ShellDockerImage image = this.getSelectedItem();
        if (image == null) {
            return Collections.emptyList();
        }
        List<FXMenuItem> menuItems = new ArrayList<>();
        FXMenuItem runImage = MenuItemHelper.runImage( () -> this.runImage(image));
        FXMenuItem imageInfo = MenuItemHelper.imageInspect( () -> this.imageInspect(image));
        FXMenuItem saveImage = MenuItemHelper.saveImage( () -> this.saveImage(image));
        FXMenuItem updateTag = MenuItemHelper.updateTag( () -> this.tagImage(image));
        //imageInfo.setAccelerator(KeyboardUtil.info_keyCombination);
        FXMenuItem imageHistory = MenuItemHelper.imageHistory( this::imageHistory);
        FXMenuItem deleteImage = MenuItemHelper.deleteImage( () -> this.deleteImage(image, false));
        deleteImage.setAccelerator(KeyboardUtil.delete_keyCombination);
        FXMenuItem forceDeleteImage = MenuItemHelper.forceDeleteImage( () -> this.deleteImage(image, true));
        menuItems.add(runImage);
        menuItems.add(imageInfo);
        menuItems.add(saveImage);
        menuItems.add(updateTag);
        menuItems.add(imageHistory);
        menuItems.add(deleteImage);
        menuItems.add(forceDeleteImage);
        return menuItems;
    }

}
