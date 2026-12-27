package cn.oyzh.easyshell.controller.llm;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.common.exception.ExceptionUtil;
import cn.oyzh.easyshell.llm.mcp.LLMMcpJsonConfigParser;
import cn.oyzh.easyshell.llm.mcp.LLMMcpServer;
import cn.oyzh.easyshell.llm.mcp.LLMMcpServerUtil;
import cn.oyzh.fx.editor.incubator.control.JsonEditor;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.List;
import java.util.Locale;

/**
 * 通过标准 MCP JSON 导入 Server。
 *
 * @author oyzh
 * @since 2026-11-20
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "llm/shellLLMMcpImport.fxml"
)
/**
 * LLM Mcp Import 控制器。
 *
 * @author oyzh
 * @since 2026-11-20
 */
public class ShellLLMMcpImportController extends StageController {

    @FXML
    private JsonEditor json;

    /**
     * 执行import配置处理
     */
    @FXML
    private void importConfig() {
        if (this.json.isEmpty()) {
            return;
        }
        try {
            List<LLMMcpServer> servers = LLMMcpJsonConfigParser.parse(this.json.getText());
            for (LLMMcpServer server : servers) {
                server.setEnabled(false);
            }
            LLMMcpServerUtil.ImportResult result = LLMMcpServerUtil.importServers(servers);
            if (result.failed() > 0) {
                MessageBox.warn(String.format(Locale.ROOT,
                        ShellI18nHelper.shellLlmMcpImportPartial(),
                        result.total(), result.failed()), this.getWindow());
            } else {
                MessageBox.okToast(String.format(Locale.ROOT,
                        ShellI18nHelper.shellLlmMcpImportSuccess(),
                        result.total(), result.inserted(), result.updated()), this.getWindow());
            }
            this.setProp("imported", result.total() > 0);
            this.setProp("result", result);
            this.closeWindow();
        } catch (Exception ex) {
            MessageBox.warn(String.format(Locale.ROOT,
                    ShellI18nHelper.shellLlmMcpImportInvalid(),
                    ExceptionUtil.getMessage(ex)), this.getWindow());
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.shellLlmMcpImportTitle();
    }
}
