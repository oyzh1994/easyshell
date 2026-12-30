package cn.oyzh.easyshell.controller.data;

import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellGroup;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.domain.ShellSSLConfig;
import cn.oyzh.easyshell.dto.ShellDataExport;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.store.ShellGroupStore;
import cn.oyzh.easyshell.sync.ShellSyncManager;
import cn.oyzh.easyshell.data.internal.ShellConfigImportException;
import cn.oyzh.easyshell.data.internal.ShellExternalConnectImporter;
import cn.oyzh.easyshell.data.internal.ShellExternalImportResult;
import cn.oyzh.easyshell.data.internal.ShellImportSource;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import cn.oyzh.fx.plus.chooser.FileExtensionFilter;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.text.FXText;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据导入业务
 *
 * @author oyzh
 * @since 2025-03-03
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "data/shellDataImport.fxml"
)
public class ShellDataImportController extends StageController {

    /**
     * 导入文件
     */
    private File importFile;

    /**
     * 文件名
     */
    @FXML
    private FXText fileName;

    /**
     * 选择文件
     */
    @FXML
    private FXButton selectFile;

    /**
     * 导入来源
     */
    @FXML
    private FXComboBox<ShellImportSource> sourceBox;

    /**
     * 顶部来源提示
     */
    @FXML
    private FXText tipText;

    /**
     * 解密密钥输入框
     */
    @FXML
    private PasswordTextField passphraseField;

    /**
     * 连接
     */
    @FXML
    private FXCheckBox connect;

    /**
     * 分组
     */
    @FXML
    private FXCheckBox group;

    /**
     * 密钥
     */
    @FXML
    private FXCheckBox key;

    /**
     * 片段
     */
    @FXML
    private FXCheckBox snippet;

    /**
     * 快捷键
     */
    @FXML
    private FXCheckBox shortcut;

    @FXML
    private void initialize() {
        this.sourceBox.addItems(ShellImportSource.values());
        this.sourceBox.select(0);
        this.sourceBox.selectedItemProperty().addListener((observable, oldValue, newValue) ->
                this.applySource(newValue));
        this.applySource(ShellImportSource.EASYSHELL);
    }

    /**
     * 执行导入
     */
    @FXML
    private void doImport() {
        if (this.importFile == null) {
            MessageBox.warn(I18nHelper.pleaseSelectFile(), this.getWindow());
            return;
        }
        ShellImportSource source = this.currentSource();
        if (source == ShellImportSource.EASYSHELL) {
            this.doEasyShellImport();
            return;
        }
        this.doExternalImport(source);
    }

    private void doEasyShellImport() {
        try {
            String text = FileUtil.readUtf8String(this.importFile);
            ShellDataExport export = ShellDataExport.fromJSON(text);
            // 保存同步数据
            ShellSyncManager.saveSyncData(export,
                    this.key.isSelected(),
                    this.group.isSelected(),
                    this.snippet.isSelected(),
                    this.connect.isSelected(),
                    this.shortcut.isSelected());

            ShellEventUtil.dataImported();
            this.closeWindow();
            MessageBox.okToast(I18nHelper.importDataSuccess(), this.getWindow());
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, I18nHelper.importDataFail(), this.getWindow());
        }
    }

    private void doExternalImport(ShellImportSource source) {
        try {
            ShellExternalImportResult result = ShellExternalConnectImporter.parse(
                    this.importFile, source, this.passphraseField.getPassword());
            if (!this.group.isSelected()) {
                for (ShellConnect item : result.getConnects()) {
                    item.setGroupId(null);
                }
            }
            int importedCount = this.saveExternalConnects(result);
            if (importedCount <= 0) {
                MessageBox.warn(I18nHelper.importDataFail(), this.getWindow());
                return;
            }
            ShellEventUtil.dataImported();
            this.closeWindow();
            MessageBox.okToast(I18nHelper.importDataSuccess(), this.getWindow());
        } catch (ShellConfigImportException ex) {
            JulLog.error("Failed to import external connection file", ex);
            MessageBox.warn(this.errorMessage(ex), this.getWindow());
        } catch (Exception ex) {
            MessageBox.exception(ex, I18nHelper.importDataFail(), this.getWindow());
        }
    }

    /**
     * 外部来源导入只新增连接与可选分组，统一分配新 ID，绝不覆盖本地已有连接。
     *
     * @return 实际导入的连接数量
     */
    private int saveExternalConnects(ShellExternalImportResult result) {
        ShellGroupStore groupStore = ShellGroupStore.INSTANCE;
        ShellConnectStore connectStore = ShellConnectStore.INSTANCE;
        List<ShellGroup> existingGroups = groupStore.load();
        Map<String, String> targetGroupIds = new HashMap<>();
        for (ShellGroup groupItem : result.getGroups()) {
            String sourceGid = groupItem.getGid();
            String targetGid = null;
            if (existingGroups != null) {
                for (ShellGroup existing : existingGroups) {
                    if (StringUtil.equals(existing.getName(), groupItem.getName())) {
                        targetGid = existing.getGid();
                        break;
                    }
                }
            }
            if (targetGid == null) {
                targetGid = UUIDUtil.uuidSimple();
                groupItem.setGid(targetGid);
                groupItem.setPid(null);
                groupStore.replace(groupItem);
            }
            targetGroupIds.put(sourceGid, targetGid);
        }

        int imported = 0;
        for (ShellConnect item : result.getConnects()) {
            item.setId(UUIDUtil.uuidSimple());
            item.setGroupId(targetGroupIds.get(item.getGroupId()));
            if (item.getJumpConfigs() != null) {
                for (ShellJumpConfig jump : item.getJumpConfigs()) {
                    jump.setId(UUIDUtil.uuidSimple());
                    jump.setIid(item.getId());
                }
            }
            ShellProxyConfig proxy = item.getProxyConfig();
            if (proxy != null) {
                proxy.setId(UUIDUtil.uuidSimple());
                proxy.setIid(item.getId());
            }
            ShellSSLConfig ssl = item.getSslConfig();
            if (ssl != null) {
                ssl.setId(UUIDUtil.uuidSimple());
                ssl.setIid(item.getId());
            }
            if (connectStore.sync(item)) {
                imported++;
            }
        }
        return imported;
    }

    private String errorMessage(ShellConfigImportException ex) {
        return switch (ex.getReason()) {
            case PASSPHRASE_REQUIRED -> ShellI18nHelper.importPassphraseRequired();
            case WRONG_PASSPHRASE -> ShellI18nHelper.importPassphraseWrong();
            case NO_SUPPORTED_CONNECT -> ShellI18nHelper.importNoSupportedConnect();
            default -> ShellI18nHelper.importInvalidSourceFile();
        };
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.importData();
    }

    /**
     * 选择文件
     */
    @FXML
    private void selectFile() {
        ShellImportSource source = this.currentSource();
        File chosen;
        if (source.supportsFolder()) {
            List<File> chosenFiles = FXChooserHelper.chooseMixed(this.getWindow(), I18nHelper.pleaseSelectFile(),
                    false, false, List.of(this.fileFilter(source)));
            chosen = chosenFiles == null || chosenFiles.isEmpty() ? null : chosenFiles.get(0);
        } else {
            chosen = FXChooserHelper.choose(I18nHelper.pleaseSelectFile(), this.fileFilter(source), this.getWindow());
        }
        if (chosen != null) {
            this.importFile = chosen;
            this.passphraseField.clear();
            this.parseFile();
        }
    }

    /**
     * 检查导入文件基础状态
     */
    private void parseFile() {
        if (this.importFile == null) {
            this.fileName.clear();
            return;
        }
        this.fileName.setText(this.importFile.getPath());
        if (!this.importFile.exists()) {
            MessageBox.warn(I18nHelper.fileNotExists(), this.getStage());
            return;
        }
        if (this.importFile.isDirectory()) {
            if (!this.currentSource().supportsFolder()) {
                MessageBox.warn(I18nHelper.notSupportFolder(), this.getStage());
            }
            return;
        }
        if (!this.currentSource().accept(this.importFile)) {
            MessageBox.warn(I18nHelper.invalidFormat(), this.getStage());
            return;
        }
        if (this.importFile.length() == 0) {
            MessageBox.warn(I18nHelper.contentCanNotEmpty(), this.getStage());
        }
    }

    void applySource(ShellImportSource source) {
        if (source == null) {
            return;
        }
        this.tipText.setText(switch (source) {
            case EASYSHELL -> I18nResourceBundle.i18nString("shell.import.tip3");
            case DBX -> ShellI18nHelper.importTipDbx();
            case NAVICAT -> ShellI18nHelper.importTipNavicat();
            case FINALSHELL -> ShellI18nHelper.importTipFinalShell();
            case MOBAXTERM -> ShellI18nHelper.importTipMobaXterm();
            case DBEAVER -> ShellI18nHelper.importTipDbeaver();
            case DATAGRIP -> ShellI18nHelper.importTipDataGrip();
        });
    }

    private ShellImportSource currentSource() {
        ShellImportSource source = this.sourceBox.getSelectedItem();
        return source == null ? ShellImportSource.EASYSHELL : source;
    }

    private FileExtensionFilter fileFilter(ShellImportSource source) {
        return switch (source) {
            case EASYSHELL -> FXChooserHelper.jsonExtensionFilter();
            case DBX -> new FileExtensionFilter("DBX", "*.dbx", "*.json");
            case NAVICAT -> new FileExtensionFilter("Navicat NCX", "*.ncx");
            case FINALSHELL -> new FileExtensionFilter("FinalShell", "*.json");
            case MOBAXTERM -> new FileExtensionFilter("MobaXterm", "*.ini", "*.mxtsessions", "*.moba");
            case DBEAVER -> new FileExtensionFilter("DBeaver", "*.json", "*.xml");
            case DATAGRIP -> new FileExtensionFilter("DataGrip", "*.xml");
        };
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.stage.hideOnEscape();
        this.importFile = this.getProp("file");
        if (this.importFile != null) {
            this.selectFile.disable();
            this.parseFile();
        }
    }
}
