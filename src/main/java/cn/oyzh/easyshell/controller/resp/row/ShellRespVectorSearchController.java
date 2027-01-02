package cn.oyzh.easyshell.controller.resp.row;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.resp.ShellRespClient;
import cn.oyzh.easyshell.resp.key.ShellRespVectorSearchResult;
import cn.oyzh.easyshell.trees.resp.key.ShellRespVectorKeyTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.resp.ShellRespVectorUtil;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.List;

/**
 * 向量相似搜索
 *
 * @author oyzh
 * @since 2027-01-02
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "resp/row/shellRespVectorSearch.fxml"
)
public class ShellRespVectorSearchController extends StageController {

    /**
     * 成员
     */
    @FXML
    private ClearableTextField member;

    /**
     * 向量
     */
    @FXML
    private Editor vector;

    /**
     * 返回数量
     */
    @FXML
    private NumberTextField count;

    /**
     * 搜索结果
     */
    @FXML
    private FXTableView<ShellRespVectorSearchResult> resultTable;

    /**
     * redis键
     */
    private ShellRespVectorKeyTreeItem treeItem;

    /**
     * 按成员搜索
     */
    @FXML
    private void searchByElement() {
        try {
            String member = this.member.getTextTrim();
            if (StringUtil.isBlank(member)) {
                MessageBox.tipMsg(I18nHelper.contentCanNotEmpty(), this.member);
                return;
            }
            int count = this.searchCount();
            ShellRespClient client = this.treeItem.client();
            List<ShellRespVectorSearchResult> results = client.vsimByElement(this.treeItem.dbIndex(), this.treeItem.key(), member, count);
            this.showResults(results);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 按向量搜索
     */
    @FXML
    private void searchByVector() {
        try {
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
            int count = this.searchCount();
            ShellRespClient client = this.treeItem.client();
            List<ShellRespVectorSearchResult> results = client.vsimByVector(this.treeItem.dbIndex(), this.treeItem.key(), vector, count);
            this.showResults(results);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 获取搜索数量
     *
     * @return 数量
     */
    private int searchCount() {
        Number value = this.count.getValue();
        if (value == null || value.intValue() <= 0) {
            return 10;
        }
        return value.intValue();
    }

    /**
     * 显示搜索结果
     *
     * @param results 结果
     */
    private void showResults(List<ShellRespVectorSearchResult> results) {
        if (results == null || results.isEmpty()) {
            this.resultTable.setItem(List.of());
            MessageBox.info(ShellI18nHelper.vectorSearchEmpty(), this.getWindow());
            return;
        }
        this.resultTable.setItem(results);
        this.setProp("result", true);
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

    @Override
    public void onWindowShown(WindowEvent event) {
        this.treeItem = this.getProp("treeItem");
        this.count.setValue(10);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        super.onWindowShown(event);
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.shellRespTitleVectorSearch();
    }

    @Override
    public void destroy() {
        this.vector.destroy();
        super.destroy();
    }
}
