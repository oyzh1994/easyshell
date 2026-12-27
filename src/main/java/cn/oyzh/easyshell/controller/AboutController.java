package cn.oyzh.easyshell.controller;

import cn.oyzh.common.dto.Project;
import cn.oyzh.common.log.JulUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.ShellConst;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.button.FXViaFolder;
import cn.oyzh.fx.plus.controls.text.FXText;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.rich.RichMsgTextArea;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.Properties;

/**
 * 关于业务
 *
 * @author oyzh
 * @since 2023-08-16
 */
@StageAttribute(
        resizable = false,
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "about.fxml"
)
/**
 * 关于页面控制器。
 *
 * @author oyzh
 * @since 2023-08-16
 */
public class AboutController extends StageController {

    /**
     * 程序名称
     */
    @FXML
    private FXText name;

    /**
     * 程序类型
     */
    @FXML
    private FXText type;

    /**
     * 程序版本
     */
    @FXML
    private FXText version;

    /**
     * 更新日期
     */
    @FXML
    private FXText updateDate;

    /**
     * 版权信息
     */
    @FXML
    private FXText copyright;

    /**
     * jdk架构
     */
    @FXML
    private FXText jdkArch;

    /**
     * jdk名称
     */
    @FXML
    private FXText jdkName;

    /**
     * jdk厂商
     */
    @FXML
    private FXText jdkVendor;

    /**
     * jdk版本
     */
    @FXML
    private FXText jdkVersion;

    /**
     * 程序数据
     */
    @FXML
    private FXViaFolder developerData;

    /**
     * 程序日志
     */
    @FXML
    private FXViaFolder developerLogs;

    /**
     * 程序缓存
     */
    @FXML
    private FXViaFolder developerCache;

    /**
     * 属性
     */
    @FXML
    private RichMsgTextArea property;

    /**
     * 项目信息
     */
    private final Project project = Project.load();

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        // 项目信息
        this.name.setText(this.project.getName());
        this.copyright.setText(this.project.getCopyright());
        this.version.setText("v" + this.project.getVersion());
        this.updateDate.setText(this.project.getUpdateDate());
        this.type.setText(StringUtil.equals(this.project.getType(), "build") ? I18nHelper.buildType1() : I18nHelper.buildType2());

        // jdk信息
        this.jdkArch.setText(System.getProperty("os.arch"));
        this.jdkName.setText(System.getProperty("java.vm.name"));
        this.jdkVendor.setText(System.getProperty("java.vm.vendor"));
        this.jdkVersion.setText(System.getProperty("java.vm.version"));

        // 开发者信息
        this.developerLogs.setText(JulUtil.getLogsDir());
        this.developerData.setText(ShellConst.getStorePath());
        this.developerCache.setText(ShellConst.getCachePath());

        // 属性
        Properties properties = System.getProperties();
        this.property.setLineMaxLength(100 * 1024);
        for (Object object : properties.keySet()) {
            this.property.appendLine(object + "=" + properties.getProperty((String) object));
        }

        // 设置标题
        this.stage.appendTitle(" " + this.project.getName());
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.aboutTitle();
    }
}
