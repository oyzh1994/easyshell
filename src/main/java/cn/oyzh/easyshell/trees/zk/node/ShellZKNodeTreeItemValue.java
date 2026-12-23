package cn.oyzh.easyshell.trees.zk.node;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.svg.glyph.zk.NodeSVGGlyph;
import cn.oyzh.easyshell.fx.svg.glyph.zk.TempSVGGlyph;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.fx.plus.gui.svg.glyph.LockSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.paint.Color;

/**
 * zk节点树节点值
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKNodeTreeItemValue extends RichTreeItemValue {

    //    /**
    //     * 当前设置
    //     */
    //    private final ShellSetting setting = ShellSettingStore.SETTING;

    /**
     * 构造zk节点树节点值
     *
     * @param item 节点
     */
    public ShellZKNodeTreeItemValue(ShellZKNodeTreeItem item) {
        super(item);
        // 数量对齐主页：富文本模式 + DARKGREY（间距由公共库统一控制）。
        super.setRichMode(true);
    }

    @Override
    public ShellZKNodeTreeItem item() {
        return (ShellZKNodeTreeItem) super.item();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() != null && super.graphic().isWaiting()) {
            //            this.graphic.enableTheme();
            return super.graphic();
        }
        boolean changed = false;
        if (super.graphic() == null) {
            changed = true;
        } else if (this.item().isNeedAuth() && StringUtil.notContains(super.graphic().getUrl(), "lock")) {
            changed = true;
        } else if (this.item().isEphemeralNode() && StringUtil.notContains(super.graphic().getUrl(), "temp")) {
            changed = true;
        } else if (StringUtil.notContains(super.graphic().getUrl(), "file-text")) {
            changed = true;
        }
        if (changed) {
            if (this.item().isNeedAuth()) {
                super.graphic(new LockSVGGlyph());
            } else if (this.item().isEphemeralNode()) {
                super.graphic(new TempSVGGlyph());
            } else {
                super.graphic(new NodeSVGGlyph());
            }
            super.graphic().disableTheme();
            if (!this.item().isParentNode()) {
                super.graphic().disableWaiting();
            }
            super.graphic().setColor(this.graphicColor());
        }
        return super.graphic();
    }

    //    /**
    //     * 旧实现：showNum/totalNum 会显示误导性的 0/6，且富文本模式下带绿色 trailing。
    //     * 已由下面的 extra() 取代（对齐主页的富文本 + DARKGREY），待清理。
    //     */
    //    @Override
    //    public String extra() {
    //        String extra;
    //        int totalNum = this.item().getNumChildren();
    //        int showNum = this.item().itemChildrenSize();
    //        if (totalNum == 0) {
    //            extra = null;
    //        } else if (showNum == totalNum) {
    //            extra = "(" + totalNum + ")";
    //        } else {
    //            extra = "(" + showNum + "/" + totalNum + ")";
    //        }
    //        return extra;
    //    }
    //
    //    @Override
    //    public Color extraColor() {
    //        return Color.FORESTGREEN;
    //    }

    //    /**
    //     * 曾改为把数量拼进 name()，与数据库分组节点的 UI 不一致，已撤回，待清理。
    //     */
    //    private String childCountText() {
    //        int totalNum = this.item().getNumChildren();
    //        return totalNum > 0 ? "(" + totalNum + ")" : "";
    //    }

    @Override
    public String extra() {
        int totalNum = this.item().getNumChildren();
        if (totalNum > 0) {
            return "(" + totalNum + ")";
        }
        return super.extra();
    }

    @Override
    public Color graphicColor() {
        Color color;
        //// 节点已删除
        //if (this.item().isBeDeleted()) {
        //    color = Color.RED;
        //}
        if (this.item().isDataUnsaved()) { // 节点数据未保存
            color = Color.ORANGE;
            //} else if (this.item().isBeChanged()) { // 节点已更新
            //    color = Color.PURPLE;
            //} else if (this.item().isBeChildChanged()) {// 子节点已更新
            //    color = Color.BROWN;
        } else {
            color = super.graphicColor();
        }
        return color;
    }

    /**
     * 是否显示节点路径
     */
    private final boolean showNodePath = ShellSettingStore.SETTING.isShowNodePath();

    @Override
    public String name() {
        if (this.showNodePath) {
            return this.item().decodeNodePath();
        }
        return this.item().decodeNodeName();
    }

    @Override
    public Color extraColor() {
        return Color.DARKGREY;
    }

}
