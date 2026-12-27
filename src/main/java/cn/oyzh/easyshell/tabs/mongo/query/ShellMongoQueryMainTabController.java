package cn.oyzh.easyshell.tabs.mongo.query;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.query.mongo.ShellMongoExecuteResult;
import cn.oyzh.easyshell.query.mongo.ShellMongoQueryEditor;
import cn.oyzh.easyshell.query.mongo.ShellMongoQueryUtil;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.trees.mongo.database.ShellMongoDatabaseTreeItem;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.pane.FXSplitPane;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.scene.control.Tab;
import javafx.scene.input.KeyEvent;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/**
 * mongodb查询内容组件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMongoQueryMainTabController extends RichTabController {

    /**
     * 查询对象
     */
    private ShellQuery query;

    /**
     * 未保存标志位
     */
    private boolean unsaved;

    /**
     * 获取查询对象
     *
     * @return 查询对象
     */
    public ShellQuery getQuery() {
        return query;
    }

    /**
     * mongodb数据库树节点
     */
    private ShellMongoDatabaseTreeItem dbItem;

    /**
     * 获取数据库树节点
     *
     * @return 数据库树节点
     */
    public ShellMongoDatabaseTreeItem getDbItem() {
        return dbItem;
    }

    /**
     * 查询文本域
     */
    @FXML
    private ShellMongoQueryEditor queryArea;

    /**
     * 结果文本域
     */
    @FXML
    private FXTabPane resultTabPane;

    /**
     * 根节点
     */
    @FXML
    private FXVBox root;

    /**
     * 结果信息tab
     */
    @FXML
    private ShellMongoQueryInfoTab infoTab;

    ///**
    // * tab组件
    // */
    // private ShellMongoQueryMainTab tab;

    /**
     * 执行初始化
     *
     * @param query  查询对象
     * @param dbItem db库树节点
     */
    public void init(ShellQuery query, ShellMongoDatabaseTreeItem dbItem) {
        // 设置参数
        this.resultTabPane.setProp("query", query);
        this.query = query;
        this.dbItem = dbItem;
        this.showNode(0);
        this.queryArea.text(query.getContent());
        this.queryArea.forgetHistory();
        this.queryArea.addTextChangeListener((observable, oldValue, newValue) -> {
            this.unsaved = true;
            this.flushTab();
        });
        ShellMongoQueryUtil.updateIndex(dbItem.client(), this.dbItem.dbName());
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        super.initialize(url, resourceBundle);
        this.resultTabPane.selectedItemChanged((observable, oldValue, newValue) -> {
            if (newValue != null) {
                if (StringUtil.equals(newValue.getId(), "infoTab")) {
                    this.showNode(1);
                } else if (StringUtil.equals(newValue.getId(), "resultTab")) {
                    this.showNode(2);
                }
            }
        });
        this.queryArea.setRunCallback(this::run);
    }
    //
    //    @Override
    //    public void onTabInit(FXTab tab) {
    //        super.onTabInit(tab);
    //        // 初始化拉伸事件
    //        NodeHeightResizer.of(this.resultTabPane, this::onResultTabPaneResize, 150f, 650f);
    //    }

    //    /**
    //     * 结果组件拉伸事件
    //     *
    //     * @param newHeight 新高度
    //     */
    //    private void onResultTabPaneResize(double newHeight) {
    //        this.resultTabPane.setFlexHeight("");
    //        this.resultTabPane.setRealHeight(newHeight);
    //        this.resultTabPane.setFlexY("100% - " + newHeight);
    //        double newSize = 35 + newHeight;
    //        this.queryArea.setFlexHeight("100% - " + newSize);
    //    }

    /**
     * 清理tab组件
     */
    private void clearTabs() {
        List<Tab> removes = new ArrayList<>();
        for (Tab tab : this.resultTabPane.getTabs()) {
            if (!tab.equals(this.infoTab)) {
                removes.add(tab);
            }
        }
        this.resultTabPane.removeTab(removes);
    }

    /**
     * 运行
     */
    @FXML
    private void run() {
        String sql;
        if (this.queryArea.isSelectedText()) {
            sql = this.queryArea.getSelectedText();
        } else {
            sql = this.queryArea.getTextTrim();
        }
        StageManager.showMask(this.getWindow(), () -> this.doRun(sql));
    }

    /**
     * 执行运行
     *
     * @param sql sql
     */
    private void doRun(String sql) {
        try {
            this.resultTabPane.disable();
            DBQueryResults<ShellMongoExecuteResult> results = this.dbItem.executeScript(sql);
            this.clearTabs();
            int showType = 1;
            this.initInfoTab(results);
            if (!results.isEmpty()) {
                int index = 1;
                for (ShellMongoExecuteResult result : results.getResults()) {
                    // 只有真正返回结果集列的语句（find/aggregate 等）才弹结果 tab。
                    // DDL/写入语句（createCollection/createIndex/insert 等）虽成功但无结果集列，
                    // 其执行信息已在信息 tab 展示，不应弹出空结果 tab（显示"表中无列"）。
                    if (ShellMongoQueryUtil.hasQueryResult(result)) {
                        FXTab fxTab = this.initSelectTab(result, ShellI18nHelper.numberedLabel(I18nHelper.result(), index++));
                        this.resultTabPane.addTab(fxTab);
                        showType = 2;
                    }
                }
            }
            if (showType == 2) {
                FXUtil.runLater(() -> this.resultTabPane.select(1));
            } else {
                FXUtil.runLater(() -> this.resultTabPane.selectFirst());
            }
            this.showNode(showType);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        } finally {
            this.resultTabPane.enable();
        }
    }

    //    /**
    //     * 解释
    //     */
    //    @FXML
    //    private void explain() {
    //        try {
    //            String sql = this.queryArea.getTextTrim();
    //            this.resultTabPane.disable();
    //            ShellMongoQueryResults<ShellMysqlExplainResult> results = this.dbItem.explainSql(sql);
    //            this.clearTabs();
    //            int showType = 1;
    //            this.initInfoTab(results);
    //            if (!results.isEmpty()) {
    //                int index = 1;
    //                this.initInfoTab(results);
    //                for (ShellMysqlExplainResult result : results.getResults()) {
    //                    if (result.isSuccess()) {
    //                        FXTab fxTab = this.initExplainTab(result, I18nHelper.explain() + index++);
    //                        showType = 2;
    //                        this.resultTabPane.addTab(fxTab);
    //                    }
    //                }
    //                if (showType == 2) {
    //                    this.resultTabPane.select(1);
    //                } else {
    //                    this.resultTabPane.selectFirst();
    //                }
    //            }
    //            this.showNode(showType);
    //        } catch (Exception ex) {
    //            MessageBox.exception(ex, this.getWindow());
    //        } finally {
    //            this.resultTabPane.enable();
    //        }
    //    }

    /**
     * 初始化信息tab组件
     *
     * @param results 结果
     */
    private void initInfoTab(DBQueryResults<?> results) {
        this.infoTab.init(results);
    }

    /**
     * 初始化查询tab组件
     *
     * @param result 结果
     * @param title  标题
     * @return tab组件
     */
    private ShellMongoQuerySelectTab initSelectTab(ShellMongoExecuteResult result, String title) {
        ShellMongoQuerySelectTab selectTab = new ShellMongoQuerySelectTab();
        selectTab.init(title, result, this.dbItem);
        selectTab.setId("resultTab");
        selectTab.setProp("result", result);
        return selectTab;
    }

    //    /**
    //     * 初始化解释tab组件
    //     *
    //     * @param result 结果
    //     * @param title  标题
    //     * @return tab组件
    //     */
    //    private MysqlQueryExplainTab initExplainTab(ShellMysqlExplainResult result, String title) {
    //        MysqlQueryExplainTab selectTab = new MysqlQueryExplainTab();
    //        selectTab.init(title, result);
    //        selectTab.setId("explainTab");
    //        selectTab.setProp("result", result);
    //        return selectTab;
    //    }

    /**
     * 保存查询
     */
    @FXML
    private void save() {
        try {
            String name = this.query.getName();
            if (name == null) {
                name = MessageBox.prompt(I18nHelper.pleaseInputName(), this.getWindow());
                if (name == null) {
                    return;
                }
                this.query.setName(name);
            }
            String sql = this.queryArea.getTextTrim();
            this.query.setContent(sql);
            this.query.setDbName(this.dbItem.dbName());
            this.query.setIid(this.dbItem.info().getId());
            boolean result;
            // 新增查询
            if (this.query.isNew()) {
                result = ShellQueryStore.INSTANCE.insert(this.query);
                if (result) {
                    this.dbItem.getQueryTypeChild().addQuery(this.query);
                }
            } else {// 修改查询
                result = ShellQueryStore.INSTANCE.update(this.query);
            }
            if (!result) {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            } else {
                // this.tab.setContentChanged(false);
                this.unsaved = false;
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        } finally {
            this.flushTab();
        }
    }

    /**
     * 查询组件按钮点击事件
     *
     * @param e 事件
     */
    @FXML
    private void queryKeyPressed(KeyEvent e) {
        if (KeyboardUtil.isCtrlS(e)) {
            this.save();
        } else if (KeyboardUtil.isCtrlR(e)) {
            this.run();
        }
    }

    /**
     * 分割面板
     */
    @FXML
    private FXSplitPane splitPane;

    /**
     * 显示组件
     *
     * @param type 类型
     */
    private void showNode(int type) {
        // 信息
        if (type == 0) {
            //            this.queryArea.setFlexHeight("100% - 30");
            this.resultTabPane.disappear();
            if (this.splitPane.isShowDivider()) {
                this.splitPane.setShowDivider(false);
                this.splitPane.setDividerPositions(1, 0);
            }
        } else if (type == 1 || type == 2) {
            //            this.queryArea.setFlexHeight("30% - 30");
            //            this.resultTabPane.setFlexHeight("70%");
            this.resultTabPane.display();
            if (!this.splitPane.isShowDivider()) {
                this.splitPane.setShowDivider(true);
                this.splitPane.setDividerPositions(0.3, 0.7);
            }
        }
        //        this.root.autosize();
    }

    /**
     * 是否未保存
     *
     * @return 是否未保存
     */
    public boolean isUnsaved() {
        return unsaved;
    }

    @Override
    public void destroy() {
        this.queryArea.destroy();
        super.destroy();
    }
}
