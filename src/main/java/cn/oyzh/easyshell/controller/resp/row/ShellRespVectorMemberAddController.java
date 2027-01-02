package cn.oyzh.easyshell.controller.resp.row;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.resp.ShellRespClient;
import cn.oyzh.easyshell.resp.key.ShellRespVectorSetValue;
import cn.oyzh.easyshell.trees.resp.key.ShellRespVectorKeyTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.resp.ShellRespVectorUtil;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.List;
import java.util.Objects;

/**
 * redis添加向量成员
 *
 * @author oyzh
 * @since 2027-01-02
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "resp/row/shellRespVectorMemberAdd.fxml"
)
public class ShellRespVectorMemberAddController extends StageController {

    /**
     * 成员
     */
    @FXML
    private Editor member;

    /**
     * 向量
     */
    @FXML
    private Editor vector;

    /**
     * 属性
     */
    @FXML
    private Editor attributes;

    /**
     * redis键
     */
    private ShellRespVectorKeyTreeItem treeItem;

    /**
     * 添加成员
     */
    @FXML
    private void addRow() {
        try {
            String member = this.member.getTextTrim();
            if (StringUtil.isBlank(member)) {
                MessageBox.tipMsg(I18nHelper.contentCanNotEmpty(), this.member);
                return;
            }
            float[] vector = ShellRespVectorUtil.parseVector(this.vector.getText());
            if (vector == null) {
                MessageBox.warn(ShellI18nHelper.vectorInvalid(), this.getWindow());
                return;
            }
            Integer dimension = this.treeItem.dimension();
            if (dimension != null && dimension > 0 && vector.length != dimension) {
                MessageBox.warn(ShellI18nHelper.vectorDimMismatch(dimension, vector.length), this.getWindow());
                return;
            }
            String key = this.treeItem.key();
            int dbIndex = this.treeItem.dbIndex();
            ShellRespClient client = this.treeItem.client();
            if (this.exists(client, dbIndex, key, member)) {
                MessageBox.warn(ShellI18nHelper.memberAlreadyExists(member), this.getWindow());
                return;
            }
            client.vadd(dbIndex, key, vector, member, this.attributes.getText());
            this.setProp("result", true);
            this.closeWindow();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 判断成员是否存在
     *
     * @param client  客户端
     * @param dbIndex db索引
     * @param key     键
     * @param member  成员
     * @return 结果
     */
    private boolean exists(ShellRespClient client, int dbIndex, String key, String member) {
        if (client.supportsVismember()) {
            return client.vismember(dbIndex, key, member);
        }
        List<ShellRespVectorSetValue.RespVectorRow> rows = this.treeItem.vectorValue().getValue();
        if (rows != null) {
            for (ShellRespVectorSetValue.RespVectorRow row : rows) {
                if (Objects.equals(row.getValue(), member)) {
                    return true;
                }
            }
        }
        return false;
    }

    @FXML
    private void pasteVector() {
        this.vector.paste();
        this.vector.requestFocus();
    }

    @FXML
    private void clearVector() {
        this.vector.clear();
        this.vector.requestFocus();
    }

    @FXML
    private void pasteAttributes() {
        this.attributes.paste();
        this.attributes.requestFocus();
    }

    @FXML
    private void clearAttributes() {
        this.attributes.clear();
        this.attributes.requestFocus();
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.treeItem = this.getProp("treeItem");
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        super.onWindowShown(event);
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.shellRespTitleVectorMemberAdd();
    }

    @Override
    public void destroy() {
        this.member.destroy();
        this.vector.destroy();
        this.attributes.destroy();
        super.destroy();
    }
}
