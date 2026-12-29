package cn.oyzh.easyshell.tabs.db.query;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.editor.incubator.EditorUtil;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.HighlightTextField;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.flex.FlexUtil;
import cn.oyzh.fx.plus.controls.pane.FXSplitPane;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.scene.control.Tab;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 统一数据库查询主标签页控制器。
 * <p>
 * 各数据库共用此控制器，SQL执行、解释、查询保存由
 * {@link ShellQueryTarget} 委托。查询编辑器因方言而异，采用编程式创建。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBQueryMainTabController extends RichTabController {

    /**
     * 查询对象
     */
    private ShellQuery query;

    /**
     * 未保存标志位
     */
    private boolean unsaved;

    /**
     * 正在执行查询/解释，避免重复触发导致回调落到 FX 线程执行 SQL
     */
    private final AtomicBoolean running = new AtomicBoolean(false);

    /**
     * 查询页目标
     */
    private ShellQueryTarget target;

    /**
     * 查询编辑器，方言差异由目标提供，编程式创建
     */
    private ShellQueryEditor queryArea;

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
    private ShellDBQueryInfoTab infoTab;

    /**
     * 分割面板
     */
    @FXML
    private FXSplitPane splitPane;

    /**
     * 搜索关键词输入框
     */
    @FXML
    private HighlightTextField filter;

    /**
     * 获取查询对象
     *
     * @return 查询对象
     */
    public ShellQuery getQuery() {
        return query;
    }

    /**
     * 获取查询页目标
     *
     * @return 查询页目标
     */
    public ShellQueryTarget getTarget() {
        return this.target;
    }

    /**
     * 执行初始化
     *
     * @param query  查询对象
     * @param target 查询页目标
     */
    public void init(ShellQuery query, ShellQueryTarget target) {
        // 设置参数
        this.resultTabPane.setProp("query", query);
        this.query = query;
        this.target = target;
        // 绑定查询对象
        target.bindQuery(query);
        // 补全索引改为延迟初始化：首次补全时由编辑器激活作用域，打开查询页不再预加载
        // target.activateIndex();
        // 创建查询编辑器
        this.queryArea = target.newQueryEditor();
        this.queryArea.setDialect(target.getDialect());
        FlexUtil.flexWidth(this.queryArea, "100%");
        // 必须加入 SplitPane 的 items（addChild 只加到 children，不会成为分割项），
        // 否则编辑器不参与布局，Windows 上表现为「新查询」右侧空白。
        this.splitPane.getItems().addFirst(this.queryArea);
        // 编辑器是动态插入的，插入后重置分隔位置并允许随父容器伸缩；
        // FXML 里单节点时的 dividerPositions="1" 不会自动应用到新节点。
//        SplitPane.setResizableWithParent(this.queryArea, true);
//        this.splitPane.setDividerPositions(1);
        this.queryArea.setOnKeyPressed(this::queryKeyPressed);
        this.showNode(0);
        this.queryArea.text(query.getContent());
        this.queryArea.forgetHistory();
        this.queryArea.setRunCallback(this::run);
        // 查询内容搜索：与文件查看一致，由搜索框驱动编辑器高亮与下一个匹配定位
        EditorUtil.bindHighlight(this.queryArea, this.filter);
        this.queryArea.addTextChangeListener((observable, oldValue, newValue) -> {
            this.unsaved = true;
            this.flushTab();
        });
    }

    @Override
    protected void bindListeners() {
        this.resultTabPane.setupRefreshListener();
        this.resultTabPane.selectedItemChanged((observable, oldValue, newValue) -> {
            if (newValue != null) {
                if (StringUtil.equals(newValue.getId(), "infoTab")) {
                    this.showNode(1);
                } else if (StringUtil.equals(newValue.getId(), "resultTab")) {
                    this.showNode(2);
                }
            }
        });
        super.bindListeners();
    }

    /**
     * 清理tab组件
     * <p>
     * 必须同步移除旧结果tab：{@link FXTabPane#removeTab(List)} 通过
     * {@code Platform.runLater} 延迟移除，而随后的新结果tab会被立即添加，导致本次执行时
     * 旧结果tab仍占据索引 1。此时 {@code select(1)} 会选中即将被删除的旧tab，删除后选中项
     * 回落到信息tab，表现为第二次及以后执行都停留在信息页。
     */
    private void clearTabs() {
        List<Tab> removes = new ArrayList<>();
        for (Tab tab : this.resultTabPane.getTabs()) {
            if (!tab.equals(this.infoTab)) {
                removes.add(tab);
            }
        }
        if (!removes.isEmpty()) {
            FXUtil.runWait(() -> this.resultTabPane.getTabs().removeAll(removes));
        }
    }

    /**
     * 聚焦搜索框
     */
    private void focusSearch() {
        this.filter.requestFocus();
        this.filter.selectAll();
    }

    /**
     * 搜索下一个匹配项
     */
    @FXML
    private void searchNext() {
        EditorUtil.searchNextHighlight(this.queryArea, this.filter);
    }

    /**
     * 搜索框按键事件
     *
     * @param event 事件
     */
    @FXML
    private void onFilterKeyPressed(KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER) {
            this.searchNext();
            event.consume();
        }
    }

    /**
     * 美化
     */
    @FXML
    private void pretty() {
        try {
            this.queryArea.formatting();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 运行
     */
    @FXML
    private void run() {
        if (!this.running.compareAndSet(false, true)) {
            return;
        }
        String sql;
        if (this.queryArea.isSelectedText()) {
            sql = this.queryArea.getSelectedText();
        } else {
            sql = this.queryArea.getTextTrim();
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                this.doRun(sql);
            } finally {
                this.running.set(false);
            }
        });
    }

    /**
     * 判断执行结果是否包含可展示的结果集（查询结果列）。
     * <p>
     * 查询页只对返回结果集的语句（SELECT 等）开结果 tab。INSERT/UPDATE/DELETE/DDL
     * 等非查询语句虽然执行成功（{@code isSuccess=true}），但只有 updateCount、没有结果集列，
     * 不应弹出查询结果 tab——其执行信息（影响行数）已在信息 tab 展示。
     * 空结果集的 SELECT 同样有列，仍会正常展示。
     *
     * @param result 执行结果
     * @return 成功且有结果集列时返回 true
     */
    public static boolean hasQueryResult(DBQueryResult result) {
        return result != null && result.isSuccess() && !result.columnList().isEmpty();
    }

    /**
     * 执行运行
     *
     * @param sql sql
     */
    private void doRun(String sql) {
        try {
            FXUtil.runWait(this.resultTabPane::disable);
            DBQueryResults<? extends DBQueryResult> results = this.target.executeSql(sql);
            // SQL 方式建表等 DDL 不经过设计页事件，执行后主动刷新补全索引
            if (ShellDdlHelper.isDdl(sql)) {
                this.queryArea.activateIndex();
                this.target.refreshIndex();
            }
            DBQueryResults<? extends DBQueryResult> finalResults = results;
            FXUtil.runWait(() -> this.renderResults(finalResults, false));
        } catch (Exception ex) {
            FXUtil.runWait(() -> MessageBox.exception(ex, this.getWindow()));
        } finally {
            FXUtil.runWait(this.resultTabPane::enable);
        }
    }

    /**
     * 在 FX 线程渲染查询结果。
     *
     * @param results 查询结果
     * @param explain 是否为解释结果
     */
    private void renderResults(DBQueryResults<? extends DBQueryResult> results, boolean explain) {
        this.clearTabs();
        int showType = 1;
        this.infoTab.init(results, this.target.getDialect());
        if (results != null && !results.isEmpty()) {
            int index = 1;
            for (DBQueryResult result : results.getResults()) {
                // 只有真正返回结果集列（SELECT 等）的语句才开结果 tab。
                // 非查询语句（DML/DDL）执行成功但没有结果集列，不应弹出空的结果 tab；
                // 这类语句的执行信息（影响行数）已在信息 tab 展示。
                if (hasQueryResult(result)) {
                    FXTab fxTab = explain
                            ? this.initExplainTab(result, ShellI18nHelper.numberedLabel(I18nHelper.explain(), index++))
                            : this.initSelectTab(result, ShellI18nHelper.numberedLabel(I18nHelper.result(), index++));
                    this.resultTabPane.addTab(fxTab);
                    showType = 2;
                }
            }
        }
        if (showType == 2) {
            this.resultTabPane.select(1);
        } else {
            this.resultTabPane.selectFirst();
        }
        this.showNode(showType);
    }

    /**
     * 解释
     */
    @FXML
    private void explain() {
        if (!this.running.compareAndSet(false, true)) {
            return;
        }
        String sql = this.queryArea.getTextTrim();
        StageManager.showMask(this.getWindow(), () -> {
            try {
                FXUtil.runWait(this.resultTabPane::disable);
                DBQueryResults<? extends DBQueryResult> results = this.target.explainSql(sql);
                if (results == null) {
                    FXUtil.runWait(() -> MessageBox.warn(I18nHelper.operationNotSupport(), this.getWindow()));
                    return;
                }
                DBQueryResults<? extends DBQueryResult> finalResults = results;
                FXUtil.runWait(() -> this.renderResults(finalResults, true));
            } catch (Exception ex) {
                FXUtil.runWait(() -> MessageBox.exception(ex, this.getWindow()));
            } finally {
                FXUtil.runWait(this.resultTabPane::enable);
                this.running.set(false);
            }
        });
    }

    /**
     * 初始化查询tab组件
     *
     * @param result 结果
     * @param title  标题
     * @return tab组件
     */
    private ShellDBQuerySelectTab initSelectTab(DBQueryResult result, String title) {
        ShellDBQuerySelectTab selectTab = new ShellDBQuerySelectTab();
        selectTab.init(title, result, this.target);
        selectTab.setId("resultTab");
        selectTab.setProp("result", result);
        return selectTab;
    }

    /**
     * 初始化解释tab组件
     *
     * @param result 结果
     * @param title  标题
     * @return tab组件
     */
    private ShellDBQueryExplainTab initExplainTab(DBQueryResult result, String title) {
        ShellDBQueryExplainTab explainTab = new ShellDBQueryExplainTab();
        explainTab.init(title, result);
        explainTab.setId("explainTab");
        explainTab.setProp("result", result);
        return explainTab;
    }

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
            boolean result = this.target.saveQuery(this.query);
            if (!result) {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            } else {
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
    private void queryKeyPressed(KeyEvent e) {
        if (KeyboardUtil.isCtrlS(e)) {
            this.save();
        } else if (KeyboardUtil.isCtrlR(e)) {
            this.run();
        } else if (KeyboardUtil.search_keyCombination.match(e)) {
            this.focusSearch();
            e.consume();
        }
    }

    /**
     * 显示组件
     *
     * @param type 类型
     */
    private void showNode(int type) {
        // 信息
        if (type == 0) {
            this.resultTabPane.disappear();
            if (this.splitPane.isShowDivider()) {
                this.splitPane.setShowDivider(false);
                this.splitPane.setDividerPositions(1, 0);
            }
        } else if (type == 1 || type == 2) {
            this.resultTabPane.display();
            if (!this.splitPane.isShowDivider()) {
                this.splitPane.setShowDivider(true);
                this.splitPane.setDividerPositions(0.3, 0.7);
            }
        }
    }

    /**
     * 是否未保存
     *
     * @return 是否未保存
     */
    public boolean isUnsaved() {
        return unsaved;
    }
}
