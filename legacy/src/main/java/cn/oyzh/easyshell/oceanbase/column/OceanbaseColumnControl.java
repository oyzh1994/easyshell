// 该类已停用：控件入口已上提到模型基类 ShellDBColumnBase，方言差异由模型类覆写钩子实现，
// 按项目约定「旧代码先整段注释、测试稳定后统一清理」保留原文，勿再实现或引用。
//package cn.oyzh.easyshell.oceanbase.column;
//
//import cn.oyzh.easyshell.db.ShellDBColumnControlHelper;
//import cn.oyzh.fx.db.DBDialect;
//import cn.oyzh.fx.db.ui.DBFiledTypeComboBox;
//import cn.oyzh.fx.plus.field.text.gui.ClearableTextField;
//import cn.oyzh.fx.plus.field.text.gui.NumberTextField;
//import cn.oyzh.fx.plus.controls.button.FXCheckBox;
//import cn.oyzh.i18n.I18nHelper;
//
//import java.util.List;
//
///**
// * OceanBase字段组件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class OceanbaseColumnControl extends OceanbaseColumn {
//
//    /**
//     * 创建名称编辑控件
//     *
//     * @return 名称编辑控件
//     */
//    public ClearableTextField getNameControl() {
//        return ShellDBColumnControlHelper.nameControl(this);
//    }
//
//    /**
//     * 创建注释编辑控件
//     *
//     * @return 注释编辑控件
//     */
//    public ClearableTextField getCommentControl() {
//        return ShellDBColumnControlHelper.commentControl(this);
//    }
//
//    /**
//     * 创建长度编辑控件
//     *
//     * @return 长度编辑控件
//     */
//    public NumberTextField getSizeControl() {
//        return ShellDBColumnControlHelper.sizeControl(this, I18nHelper.pleaseInputContent());
//    }
//
//    /**
//     * 创建小数位编辑控件
//     *
//     * @return 小数位编辑控件
//     */
//    public NumberTextField getDigitsControl() {
//        return ShellDBColumnControlHelper.digitsControl(this, I18nHelper.pleaseInputContent());
//    }
//
//    /**
//     * 创建类型选择控件
//     *
//     * @return 类型选择控件
//     */
//    public DBFiledTypeComboBox getTypeControl() {
//        return ShellDBColumnControlHelper.typeControl(this, DBDialect.OCEANBASE);
//    }
//
//    /**
//     * 创建是否可为空选择控件
//     *
//     * @return 是否可为空选择控件
//     */
//    public FXCheckBox getNullableControl() {
//        return ShellDBColumnControlHelper.nullableControl(this);
//    }
//
//    /**
//     * 创建主键选择控件
//     *
//     * @return 主键选择控件
//     */
//    public FXCheckBox getPrimaryKeyControl() {
//        return ShellDBColumnControlHelper.primaryKeyControl(this);
//    }
//
//    // public ConfigurationSVGGlyph getConfigControl() {
//    //     ConfigurationSVGGlyph glyph = new ConfigurationSVGGlyph();
//    //     glyph.setOnMousePrimaryClicked(event -> {
//    //         PopupAdapter popup = PopupManager.parsePopup(DBColumnConfigPopupController.class);
//    //         popup.setProp("dbColumn", this);
//    //         popup.setProp("dbClient", CacheHelper.get("dbClient"));
//    //         popup.showPopup(glyph);
//    //     });
//    //     TableViewUtil.selectRowOnMouseClicked(glyph);
//    //     return glyph;
//    // }
//
//    /**
//     * 将字段转换为字段编辑控件
//     *
//     * @param column 字段
//     * @return 字段编辑控件
//     */
//    public static OceanbaseColumnControl of(OceanbaseColumn column) {
//        return ShellDBColumnControlHelper.of(column, OceanbaseColumnControl::new);
//    }
//
//    /**
//     * 将字段列表转换为字段编辑控件列表
//     *
//     * @param columns 字段列表
//     * @return 字段编辑控件列表
//     */
//    public static List<OceanbaseColumnControl> of(List<OceanbaseColumn> columns) {
//        return ShellDBColumnControlHelper.of(columns, OceanbaseColumnControl::new);
//    }
//}
//
