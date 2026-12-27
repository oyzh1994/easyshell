package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.tool.LLMAskUserBridge;
import cn.oyzh.easyshell.llm.tool.LLMAskUserRequest;
import cn.oyzh.easyshell.llm.tool.LLMAskUserStep;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.i18n.I18nHelper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * “询问用户”内联卡片：支持一题或多阶段（步骤 1、步骤 2……）的引导式选择。
 *
 * <p>每张卡片对应一次工具调用。多阶段时一次只展示当前步骤，已作答的答案暂存在
 * {@link LLMAskUserRequest} 中，可返回上一步修改；全部完成后一次性提交，解除后台工具线程
 * 的等待。历史状态以紧凑的问答摘要只读展示。</p>
 *
 * @author oyzh
 * @since 1.2.7
 */
public final class LLMAskUserCard extends FXVBox {

    private final LLMAskUserRequest request;

    /** 单选组，保证每一步候选项互斥 */
    private final ToggleGroup toggleGroup = new ToggleGroup();

    /** 当前步骤的选项按钮（保存原始选项文本，便于提取答案） */
    private final List<ToggleButton> optionButtons = new ArrayList<>();

    private TextField customInput;

    private int currentStep;

    /** 重建步骤/恢复草稿期间抑制互斥监听器，避免把暂存状态误判为用户新输入。 */
    private boolean updatingUi;

    private final FXVBox content = new FXVBox(8);

    /** 头部步骤指示 */
    private Label stepBadgeLabel;

    /** 步骤进度条 */
    private HBox progressBar;

    /** 底部操作区 */
    private HBox actions;

    /** 轻提示（未选择时显示） */
    private Label hintLabel;

    private FXButton backButton;

    private FXButton nextButton;

    /** 内容高度变化后的回调（由消息单元格注入，用于刷新列表行高） */
    private Runnable layoutChangeHandler;

    /** 询问完成后的回调（提交、跳过或外部结束时由视图移除浮层） */
    private Runnable doneHandler;

    public LLMAskUserCard(LLMAskUserRequest request) {
        this.request = request;
        this.getStyleClass().add("llm-ask-card");
        this.setAlignment(Pos.CENTER_LEFT);
        this.setFillWidth(true);
        this.setMinWidth(0);
        this.setSpacing(0);
        this.setPadding(Insets.EMPTY);

        // 选项与自定义输入互斥：选中选项时清空输入。
        this.toggleGroup.selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> {
            if (this.updatingUi || newToggle == null) {
                return;
            }
            if (this.customInput != null && !this.customInput.getText().isBlank()) {
                this.updatingUi = true;
                try {
                    this.customInput.clear();
                } finally {
                    this.updatingUi = false;
                }
            }
        });

        this.getChildren().add(this.buildHeader());
        if (this.isMultiStep()) {
            this.getChildren().add(this.buildProgress());
        }

        this.content.getStyleClass().add("llm-ask-body");
        this.content.setFillWidth(true);
        this.content.setMinWidth(0);
        this.getChildren().add(this.content);

        this.getChildren().add(this.buildActions());

        boolean closed = request == null || request.isDone();
        if (closed) {
            this.renderClosed();
        } else {
            // 重建卡片时定位到第一个未作答步骤，避免丢失答题进度。
            int start = 0;
            for (int i = 0; i < this.request.stepCount(); i++) {
                if (!this.request.hasStepAnswer(i)) {
                    start = i;
                    break;
                }
            }
            this.renderStep(start);
            this.updateProgress();
        }
        this.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE && !this.isClosed()) {
                this.skip();
                event.consume();
            }
        });
    }

    /**
     * 获取Request。
     *
     * @return 处理结果。
     */
    public LLMAskUserRequest getRequest() {
        return this.request;
    }

    /** 设置内容高度变化回调。 */
    public void setLayoutChangeHandler(Runnable handler) {
        this.layoutChangeHandler = handler;
    }

    /** 设置询问完成回调。 */
    public void setDoneHandler(Runnable handler) {
        this.doneHandler = handler;
    }

    private void notifyDone() {
        if (this.doneHandler != null) {
            this.doneHandler.run();
        }
    }

    private void notifyLayoutChanged() {
        if (this.layoutChangeHandler != null) {
            this.layoutChangeHandler.run();
        }
    }

    private boolean isMultiStep() {
        return this.request != null && this.request.isMultiStep();
    }

    private boolean isClosed() {
        return this.request == null || this.request.isDone();
    }

    /** 构造卡片头部：图标、标题、副标题、步骤指示。 */
    private HBox buildHeader() {
        Label icon = new FXLabel("?");
        icon.getStyleClass().add("llm-ask-icon");

        VBox titles = new VBox(2);
        Label title = new FXLabel(ShellI18nHelper.askUserTitle());
        title.getStyleClass().add("llm-ask-title");
        Label subtitle = new FXLabel(this.isMultiStep()
                ? (this.isClosed()
                    ? ShellI18nHelper.askUserCompletedSteps(this.request.stepCount())
                    : ShellI18nHelper.askUserProgressSteps(this.request.stepCount()))
                : ShellI18nHelper.askUserSubtitle());
        subtitle.getStyleClass().add("llm-ask-subtitle");
        titles.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        this.stepBadgeLabel = new FXLabel(this.isMultiStep()
                ? "1 / " + this.request.stepCount() : ShellI18nHelper.askUserSingleQuestion());
        this.stepBadgeLabel.getStyleClass().add("llm-ask-step-badge");

        Button close = new FXButton("×");
        close.getStyleClass().add("llm-ask-close");
        close.setTooltip(new Tooltip(I18nHelper.close()));
        close.setVisible(!this.isClosed());
        close.setManaged(!this.isClosed());
        close.setOnAction(event -> this.skip());

        HBox header = new HBox(10, icon, titles, spacer, this.stepBadgeLabel, close);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("llm-ask-header");
        return header;
    }

    /** 构造步骤进度条：已完成步骤显示对勾，当前步骤高亮。 */
    private HBox buildProgress() {
        this.progressBar = new HBox(0);
        this.progressBar.getStyleClass().add("llm-ask-progress");
        int count = this.request.stepCount();
        for (int i = 0; i < count; i++) {
            StackPane dot = new StackPane();
            dot.getStyleClass().add("llm-ask-progress-dot");
            dot.setPrefSize(22, 22);
            dot.setMinSize(22, 22);
            Label number = new FXLabel(String.valueOf(i + 1));
            number.getStyleClass().add("llm-ask-progress-number");
            dot.getChildren().add(number);
            this.progressBar.getChildren().add(dot);
            if (i < count - 1) {
                Region line = new Region();
                line.getStyleClass().add("llm-ask-progress-line");
                HBox.setHgrow(line, Priority.ALWAYS);
                this.progressBar.getChildren().add(line);
            }
        }
        return this.progressBar;
    }

    /** 构造底部操作区：提示、跳过、上一步、下一步/提交。 */
    private HBox buildActions() {
        this.hintLabel = new FXLabel("");
        this.hintLabel.getStyleClass().add("llm-ask-hint");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button skip = new FXButton(I18nHelper.skip());
        skip.getStyleClass().add("llm-ask-skip");
        skip.setOnAction(event -> this.skip());

        this.backButton = new FXButton(I18nHelper.prevStep());
        this.backButton.getStyleClass().add("llm-ask-back");
        this.backButton.setOnAction(event -> this.back());

        this.nextButton = new FXButton(I18nHelper.submit());
        this.nextButton.getStyleClass().addAll("llm-ask-submit", "button-primary");
        this.nextButton.setDefaultButton(true);
        this.nextButton.setOnAction(event -> this.advance());

        this.actions = new HBox(8, this.hintLabel, spacer, skip, this.backButton, this.nextButton);
        this.actions.setAlignment(Pos.CENTER_LEFT);
        this.actions.getStyleClass().add("llm-ask-actions");
        return this.actions;
    }

    /** 渲染当前步骤。 */
    private void renderStep(int index) {
        this.updatingUi = true;
        try {
            // 同一个 ToggleGroup 跨步骤复用，先清掉上一步遗留的 Toggle，避免读到旧选择。
            for (Toggle toggle : new ArrayList<>(this.toggleGroup.getToggles())) {
                toggle.setToggleGroup(null);
            }
            this.currentStep = index;
            this.content.getChildren().clear();
            this.optionButtons.clear();
            this.customInput = null;
            this.setHint("");

            LLMAskUserStep step = this.request.getSteps().get(index);

            if (this.isMultiStep()) {
                String eyebrow = ShellI18nHelper.askUserStepProgress(index + 1, this.request.stepCount());
                if (!step.getTitle().isEmpty()) {
                    eyebrow += "  ·  " + step.getTitle();
                }
                Label badge = new FXLabel(eyebrow);
                badge.getStyleClass().add("llm-ask-eyebrow");
                this.content.getChildren().add(badge);
            }

            Label question = new FXLabel(step.getQuestion());
            question.getStyleClass().add("llm-ask-question");
            question.setWrapText(true);
            question.setMinWidth(0);
            this.content.getChildren().add(question);

            VBox options = new VBox(6);
            options.getStyleClass().add("llm-ask-options");
            List<String> texts = step.getOptions();
            for (int i = 0; i < texts.size(); i++) {
                ToggleButton button = this.createOption(i, texts.get(i));
                this.optionButtons.add(button);
                options.getChildren().add(button);
            }
            if (!options.getChildren().isEmpty()) {
                this.content.getChildren().add(options);
            }

            if (step.isAllowCustomInput()) {
                TextField input = new TextField();
                input.setPromptText(ShellI18nHelper.askUserInputPrompt());
                input.getStyleClass().add("llm-ask-input");
                input.setMinWidth(0);
                input.setMaxWidth(Double.MAX_VALUE);
                // 输入内容即取消选项选中；选中选项时由 ToggleGroup 监听器清空输入。
                input.textProperty().addListener((observable, oldText, newText) -> {
                    if (this.updatingUi || newText == null || newText.isBlank()) {
                        return;
                    }
                    if (this.toggleGroup.getSelectedToggle() != null) {
                        this.toggleGroup.selectToggle(null);
                    }
                });
                input.setOnAction(event -> this.advance());
                this.customInput = input;
                this.content.getChildren().add(input);
            }

            // 恢复用户在此步骤已暂存的答案；选项与输入互斥，选项优先。
            LLMAskUserRequest.StepAnswer saved = this.request.getStepAnswer(index);
            if (saved != null) {
                if (saved.selected() != null) {
                    for (ToggleButton button : this.optionButtons) {
                        if (saved.selected().equals(button.getUserData())) {
                            button.setSelected(true);
                            break;
                        }
                    }
                    if (this.customInput != null) {
                        this.customInput.clear();
                    }
                } else if (this.customInput != null && saved.customInput() != null) {
                    this.customInput.setText(saved.customInput());
                }
            }

            this.stepBadgeLabel.setText(this.isMultiStep()
                    ? (index + 1) + " / " + this.request.stepCount() : ShellI18nHelper.askUserSingleQuestion());
            this.backButton.setVisible(this.isMultiStep() && index > 0);
            this.backButton.setManaged(this.backButton.isVisible());
            this.nextButton.setText(index == this.request.stepCount() - 1
                    ? I18nHelper.submit() : I18nHelper.nextStep());
            this.actions.setVisible(true);
            this.actions.setManaged(true);
        } finally {
            this.updatingUi = false;
        }
        this.notifyLayoutChanged();
    }

    /** 创建卡片式单选项：字母标记 + 文本 + 选中对勾。 */
    private ToggleButton createOption(int index, String text) {
        Label key = new FXLabel(String.valueOf((char) ('A' + index)));
        key.getStyleClass().add("llm-ask-option-key");

        Label label = new FXLabel(text);
        label.setWrapText(true);
        label.setMinWidth(0);
        HBox.setHgrow(label, Priority.ALWAYS);

        Label check = new FXLabel("✓");
        check.getStyleClass().add("llm-ask-option-check");

        HBox graphic = new HBox(10, key, label, check);
        graphic.setAlignment(Pos.CENTER_LEFT);
        graphic.setFillHeight(true);
        graphic.getStyleClass().add("llm-ask-option-content");

        ToggleButton button = new ToggleButton();
        button.setUserData(text);
        button.setGraphic(graphic);
        button.setToggleGroup(this.toggleGroup);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMinHeight(38);
        button.getStyleClass().add("llm-ask-option");
        return button;
    }

    /** 下一步；最后一步则提交全部答案。 */
    private void advance() {
        if (this.isClosed()) {
            return;
        }
        Toggle selected = this.toggleGroup.getSelectedToggle();
        String selectedText = selected == null ? null : (String) selected.getUserData();
        String custom = this.customInput == null ? null : this.customInput.getText();
        if (selectedText != null && !selectedText.isBlank()) {
            // 选项优先：选中选项时，输入框内容一律不作为答案。
            custom = null;
        } else {
            selectedText = null;
            custom = custom == null || custom.isBlank() ? null : custom;
        }
        if (selectedText == null && custom == null) {
            this.setHint(ShellI18nHelper.askUserHint());
            return;
        }
        LLMAskUserBridge.get().answerStep(this.request, this.currentStep, selectedText, custom);
        this.updateProgress();
        if (this.currentStep < this.request.stepCount() - 1) {
            this.renderStep(this.currentStep + 1);
            this.updateProgress();
            return;
        }
        LLMAskUserBridge.get().complete(this.request);
        this.renderClosed();
        this.notifyDone();
    }

    /** 返回上一步（保留已暂存答案）。 */
    private void back() {
        if (this.isClosed() || this.currentStep <= 0) {
            return;
        }
        this.renderStep(this.currentStep - 1);
        this.updateProgress();
    }

    /** 跳过/取消整个询问。 */
    private void skip() {
        if (this.isClosed()) {
            return;
        }
        LLMAskUserBridge.get().cancel(this.request);
        this.renderClosed();
        this.notifyDone();
    }

    private void updateProgress() {
        if (this.progressBar == null) {
            return;
        }
        int index = 0;
        for (Node node : this.progressBar.getChildren()) {
            if (!(node instanceof StackPane dot)) {
                continue;
            }
            dot.getStyleClass().removeAll("llm-ask-progress-current", "llm-ask-progress-done");
            Label number = (Label) dot.getChildren().get(0);
            if (index < this.currentStep
                    || (this.isClosed() && index < this.request.stepCount())) {
                dot.getStyleClass().add("llm-ask-progress-done");
                number.setText("✓");
            } else if (index == this.currentStep && !this.isClosed()) {
                dot.getStyleClass().add("llm-ask-progress-current");
                number.setText(String.valueOf(index + 1));
            } else {
                number.setText(String.valueOf(index + 1));
            }
            index++;
        }
    }

    private void setHint(String text) {
        String value = text == null ? "" : text;
        this.hintLabel.setText(value);
        this.hintLabel.getStyleClass().remove("llm-ask-hint-warn");
        if (!value.isBlank()) {
            this.hintLabel.getStyleClass().add("llm-ask-hint-warn");
        }
    }

    /** 渲染已结束（已答/取消/超时）的只读摘要。 */
    private void renderClosed() {
        this.updatingUi = true;
        try {
            for (Toggle toggle : new ArrayList<>(this.toggleGroup.getToggles())) {
                toggle.setToggleGroup(null);
            }
            this.content.getChildren().clear();
            this.optionButtons.clear();
            this.customInput = null;

            if (this.isMultiStep()) {
                for (int i = 0; i < this.request.stepCount(); i++) {
                    LLMAskUserStep step = this.request.getSteps().get(i);
                    String label = step.getQuestion().isEmpty() ? step.getTitle() : step.getQuestion();
                    String question = (i + 1) + ".  " + label;
                    LLMAskUserRequest.StepAnswer saved = this.request.result().answerAt(i);
                    String answerLine = saved == null
                            ? ShellI18nHelper.askUserUnanswered() : saved.displayText();

                    VBox item = new VBox(3);
                    item.getStyleClass().add("llm-ask-summary-item");
                    Label q = new FXLabel(question);
                    q.getStyleClass().add("llm-ask-summary-question");
                    q.setWrapText(true);
                    q.setMinWidth(0);
                    Label a = new FXLabel(answerLine);
                    a.getStyleClass().add("llm-ask-summary-answer");
                    a.setWrapText(true);
                    a.setMinWidth(0);
                    item.getChildren().addAll(q, a);
                    this.content.getChildren().add(item);
                }
            } else {
                Label question = new FXLabel(this.request == null ? "" : this.request.getQuestion());
                question.getStyleClass().add("llm-ask-question");
                question.setWrapText(true);
                question.setMinWidth(0);
                this.content.getChildren().add(question);

                String answerText = this.request == null
                        ? "" : this.request.formatAnswer(this.request.result());
                Label answer = new FXLabel("→ " + answerText);
                answer.getStyleClass().add("llm-ask-answer");
                answer.setWrapText(true);
                answer.setMinWidth(0);
                this.content.getChildren().add(answer);
            }

            this.stepBadgeLabel.setText(this.isMultiStep()
                    ? this.request.stepCount() + " / " + this.request.stepCount()
                    : ShellI18nHelper.askUserDone());
            this.actions.setVisible(false);
            this.actions.setManaged(false);
            this.updateProgress();
        } finally {
            this.updatingUi = false;
        }
        this.notifyLayoutChanged();
    }

    /** 仅供测试：模拟点击当前步骤的某个候选项。 */
    void selectOptionForTest(int index) {
        if (index >= 0 && index < this.optionButtons.size()) {
            this.optionButtons.get(index).setSelected(true);
        }
    }

    /** 仅供测试：模拟填入当前步骤的自定义输入。 */
    void setCustomInputForTest(String text) {
        if (this.customInput != null) {
            this.customInput.setText(text);
        }
    }

    /** 仅供测试：当前是否有选项处于选中状态。 */
    boolean hasSelectedOptionForTest() {
        return this.toggleGroup.getSelectedToggle() != null;
    }

    /** 仅供测试：当前自定义输入框内容。 */
    String getCustomInputForTest() {
        return this.customInput == null ? null : this.customInput.getText();
    }

    /** 仅供测试：跳到指定步骤（不记录答案）。 */
    void goToStepForTest(int index) {
        if (!this.isClosed() && index >= 0 && index < this.request.stepCount()) {
            this.renderStep(index);
        }
    }

    /** 仅供测试：触发下一步/提交。 */
    void submitForTest() {
        this.advance();
    }

    /** 仅供测试：触发上一步。 */
    void backForTest() {
        this.back();
    }

    /** 仅供测试：触发跳过。 */
    void skipForTest() {
        this.skip();
    }
}
