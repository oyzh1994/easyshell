package cn.oyzh.easyshell.controller.llm;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.llm.LLMFileContentUtil;
import cn.oyzh.easyshell.llm.LLMFileContentType;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.gui.media.MediaControlBox;
import cn.oyzh.fx.gui.svg.glyph.MusicSVGGlyph;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.hex.HexStatusLabel;
import cn.oyzh.fx.plus.controls.hex.HexView;
import cn.oyzh.fx.plus.controls.image.FXImageView;
import cn.oyzh.fx.plus.controls.media.FXMediaView;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.font.FontSizeComboBox;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.Group;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;
import javafx.stage.WindowEvent;

import java.io.File;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LLM 聊天附件的本地文件查看器。
 *
 * <p>与远程文件查看器 {@code ShellFileViewController} 不同，本查看器直接读取本地文件，
 * 不依赖任何远程文件客户端；按文件类型分别以文本/代码、位图、SVG、音频、视频或十六进制
 * 视图展示，从而不依赖操作系统对文件扩展名的关联程序（例如 SVG 在系统里通常无法打开）。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@StageAttribute(
        multipliable = true,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "llm/shellLLMFileView.fxml"
)
public class ShellLLMFileViewController extends StageController {

    /** 根节点 */
    @FXML
    private FXVBox root;

    /** 顶部工具条 */
    @FXML
    private FXHBox toolBar;

    /** 标题 */
    @FXML
    private Label titleLabel;

    /** 字体大小（文本视图可见） */
    @FXML
    private FontSizeComboBox fontSize;

    /** 文本编辑器 */
    @FXML
    private ShellDataEditor txt;

    /** 图片视图 */
    @FXML
    private FXImageView img;

    /** SVG 容器 */
    @FXML
    private FXVBox svgBox;

    /** SVG 画布 */
    @FXML
    private StackPane svgPane;

    /** 视频视图 */
    @FXML
    private FXMediaView video;

    /** 音频容器 */
    @FXML
    private FXVBox audioBox;

    /** 音乐图标 */
    @FXML
    private MusicSVGGlyph music;

    /** 媒体控制条 */
    @FXML
    private MediaControlBox mediaControl;

    /** HEX tab */
    @FXML
    private FXTab hexTab;

    /** HEX 视图 */
    @FXML
    private HexView hexView;

    /** HEX 状态 */
    @FXML
    private HexStatusLabel statusLabel;

    /** 当前文件 */
    private File file;

    /** 查看类型：text/image/svg/audio/video/hex */
    private String type;

    /** 需要清理的媒体播放器资源 */
    private FXMediaView activeMedia;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.stage.hideOnEscape();
        this.file = this.getProp("file");
        if (this.file == null || !this.file.isFile()) {
            MessageBox.warn(ShellI18nHelper.fileNotExists(this.file == null ? "" : this.file.getName()),
                    this.getWindow());
            return;
        }
        this.setTitle(this.file.getName());
        this.titleLabel.setText(this.file.getName());
        this.type = this.resolveType(this.file);
        this.initView();
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        if (this.hexTab != null) {
            this.hexTab.selectedProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue) {
                    this.initHex();
                }
            });
        }
    }

    /**
     * 根据文件内容与扩展名决定查看方式。
     */
    private String resolveType(File file) {
        String name = file.getName().toLowerCase(Locale.ROOT);
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1) : "";
        // SVG 优先：本质是 XML 文本，但用矢量渲染视图查看
        if ("svg".equals(ext)) {
            return "svg";
        }
        LLMFileContentType contentType = LLMFileContentUtil.contentType(file);
        return switch (contentType) {
            case IMAGE -> "image";
            case AUDIO -> "audio";
            case VIDEO -> "video";
            case PDF -> "hex";
            case TEXT -> isBinary(file) ? "hex" : "text";
        };
    }

    /**
     * 判断文件是否为二进制（含空字节或大量控制字符）。
     */
    private boolean isBinary(File file) {
        try {
            long size = file.length();
            int len = (int) Math.min(size, 8192);
            if (len <= 0) {
                return false;
            }
            byte[] head = new byte[len];
            try (java.io.InputStream in = Files.newInputStream(file.toPath())) {
                int read = in.read(head);
                if (read <= 0) {
                    return false;
                }
                int controls = 0;
                for (int i = 0; i < read; i++) {
                    int v = head[i] & 0xFF;
                    if (v == 0) {
                        return true;
                    }
                    if (v < 0x20 && v != '\t' && v != '\n' && v != '\r'
                            && v != '\b' && v != '\f') {
                        controls++;
                    }
                }
                return controls > read * 0.3;
            }
        } catch (Exception ex) {
            return true;
        }
    }

    /**
     * 按类型初始化视图。
     */
    private void initView() {
        switch (this.type) {
            case "text" -> this.initText();
            case "image" -> this.initImage();
            case "svg" -> this.initSvg();
            case "audio" -> this.initAudio();
            case "video" -> this.initVideo();
            default -> this.initHex();
        }
    }

    /**
     * 文本/代码视图。
     */
    private void initText() {
        this.txt.setVisible(true);
        this.fontSize.setVisible(true);
        this.fontSize.selectSize((byte) 14);
        this.fontSize.selectedItemChanged((observable, old, value) -> {
            if (value != null) {
                this.txt.setFontSize(value);
            }
        });
        String content = this.readText();
        EditorFormatType formatType = EditorFormatType.ofExtension(this.extName(this.file));
        if (formatType != null) {
            this.txt.showData(content, formatType);
        } else {
            this.txt.showDetectData(content);
        }
        this.txt.showLineNum();
        this.txt.scrollToTop();
        this.txt.display();
    }

    /**
     * 读取文本文件（带 BOM/编码探测，复用与 LLM 附件一致的策略）。
     */
    private String readText() {
        try {
            byte[] bytes = Files.readAllBytes(this.file.toPath());
            String text = new String(bytes, StandardCharsets.UTF_8);
            // UTF-8 解码出现替换字符时，退化为系统默认编码
            if (text.indexOf('\uFFFD') >= 0) {
                text = new String(bytes, Charset.defaultCharset());
            }
            return text;
        } catch (Exception ex) {
            JulLog.warn("read llm attachment text failed: " + this.file, ex);
            return "";
        }
    }

    /**
     * 位图视图。
     */
    private void initImage() {
        this.img.setVisible(true);
        this.img.setFitWidth(this.root.getPrefWidth() - 40);
        this.img.setFitHeight(this.root.getPrefHeight() - 80);
        this.img.setUrl(this.file.toURI().toString());
        this.img.display();
    }

    /**
     * SVG 矢量视图：解析常见形状（path/rect/circle/ellipse/line/polygon/polyline），
     * 按 viewBox 等比缩放显示。无法解析出任何形状时退化为文本源码视图，保证文件总能打开查看。
     */
    private void initSvg() {
        String content = this.readText();
        List<Node> shapes = this.parseSvgShapes(content);
        if (shapes.isEmpty()) {
            // 复杂 SVG（如含 use/transform/渐变）无法用简单形状还原时，展示源码
            this.initSvgAsText(content);
            return;
        }
        this.svgBox.setVisible(true);
        double[] bounds = this.parseViewBox(content);
        double minX = bounds[0];
        double minY = bounds[1];
        double boxW = bounds[2] > 0 ? bounds[2] : this.svgExtent(shapes, true);
        double boxH = bounds[3] > 0 ? bounds[3] : this.svgExtent(shapes, false);
        double maxW = Math.max(200, this.root.getPrefWidth() - 60);
        double maxH = Math.max(200, this.root.getPrefHeight() - 100);
        double scale = Math.min(maxW / Math.max(1, boxW), maxH / Math.max(1, boxH));

        Group group = new Group();
        group.getChildren().addAll(shapes);
        // 变换按加入顺序生效：先按 viewBox 原点平移，再整体缩放。
        // 若用 setTranslateX（节点属性），其应用顺序在 transforms 列表之后，会导致偏移被二次缩放。
        group.getTransforms().add(new Translate(-minX, -minY));
        group.getTransforms().add(new Scale(scale, scale));
        Pane canvas = new Pane(group);
        canvas.setPrefSize(boxW * scale, boxH * scale);
        canvas.setMaxSize(boxW * scale, boxH * scale);
        canvas.setMinSize(boxW * scale, boxH * scale);
        this.svgPane.getChildren().add(canvas);
    }

    /**
     * SVG 源码视图（降级）。
     */
    private void initSvgAsText(String content) {
        this.txt.setVisible(true);
        this.fontSize.setVisible(true);
        this.fontSize.selectSize((byte) 14);
        this.fontSize.selectedItemChanged((observable, old, value) -> {
            if (value != null) {
                this.txt.setFontSize(value);
            }
        });
        this.txt.showData(content == null ? "" : content, EditorFormatType.XML);
        this.txt.showLineNum();
        this.txt.scrollToTop();
        this.txt.display();
    }

    /**
     * 估算形状最大范围（用于无 viewBox 时的缩放）。
     */
    private double svgExtent(List<Node> shapes, boolean x) {
        double max = 0;
        for (Node node : shapes) {
            double v = x ? node.getLayoutBounds().getMaxX() : node.getLayoutBounds().getMaxY();
            if (v > max) {
                max = v;
            }
        }
        return max;
    }

    /**
     * 解析 SVG 中的常见形状元素为 JavaFX 节点（忽略 transform/样式等高级特性）。
     */
    private List<Node> parseSvgShapes(String svg) {
        List<Node> result = new ArrayList<>();
        if (StringUtil.isBlank(svg)) {
            return result;
        }
        Color fill = Color.web("#4A90D9");
        int flags = Pattern.CASE_INSENSITIVE | Pattern.DOTALL;
        // path
        Matcher pathMatcher = Pattern.compile("<path\\b([^>]*)>", flags).matcher(svg);
        while (pathMatcher.find()) {
            String d = this.attr(pathMatcher.group(1), "d");
            if (StringUtil.isNotBlank(d)) {
                SVGPath path = new SVGPath();
                path.setContent(d);
                path.setFill(fill);
                result.add(path);
            }
        }
        // rect
        Matcher rectMatcher = Pattern.compile("<rect\\b([^>]*)>", flags).matcher(svg);
        while (rectMatcher.find()) {
            String attrs = rectMatcher.group(1);
            try {
                Rectangle rect = new Rectangle(this.attrDouble(attrs, "x", 0),
                        this.attrDouble(attrs, "y", 0),
                        this.attrDouble(attrs, "width", 0),
                        this.attrDouble(attrs, "height", 0));
                rect.setFill(fill);
                result.add(rect);
            } catch (Exception ignored) {
            }
        }
        // circle
        Matcher circleMatcher = Pattern.compile("<circle\\b([^>]*)>", flags).matcher(svg);
        while (circleMatcher.find()) {
            String attrs = circleMatcher.group(1);
            double r = this.attrDouble(attrs, "r", 0);
            if (r > 0) {
                Circle circle = new Circle(this.attrDouble(attrs, "cx", 0),
                        this.attrDouble(attrs, "cy", 0), r, fill);
                result.add(circle);
            }
        }
        // ellipse
        Matcher ellipseMatcher = Pattern.compile("<ellipse\\b([^>]*)>", flags).matcher(svg);
        while (ellipseMatcher.find()) {
            String attrs = ellipseMatcher.group(1);
            double rx = this.attrDouble(attrs, "rx", 0);
            double ry = this.attrDouble(attrs, "ry", 0);
            if (rx > 0 && ry > 0) {
                Ellipse ellipse = new Ellipse(this.attrDouble(attrs, "cx", 0),
                        this.attrDouble(attrs, "cy", 0), rx, ry);
                ellipse.setFill(fill);
                result.add(ellipse);
            }
        }
        // line
        Matcher lineMatcher = Pattern.compile("<line\\b([^>]*)>", flags).matcher(svg);
        while (lineMatcher.find()) {
            String attrs = lineMatcher.group(1);
            Line line = new Line(this.attrDouble(attrs, "x1", 0), this.attrDouble(attrs, "y1", 0),
                    this.attrDouble(attrs, "x2", 0), this.attrDouble(attrs, "y2", 0));
            line.setStroke(fill);
            result.add(line);
        }
        // polygon / polyline
        result.addAll(this.parseSvgPoints(svg, "polygon", flags, true, fill));
        result.addAll(this.parseSvgPoints(svg, "polyline", flags, false, fill));
        return result;
    }

    /**
     * 解析 polygon/polyline 的 points。
     */
    private List<Node> parseSvgPoints(String svg, String tag, int flags, boolean closed, Color fill) {
        List<Node> result = new ArrayList<>();
        Matcher matcher = Pattern.compile("<" + tag + "\\b([^>]*)>", flags).matcher(svg);
        while (matcher.find()) {
            String points = this.attr(matcher.group(1), "points");
            if (StringUtil.isBlank(points)) {
                continue;
            }
            String[] pairs = points.trim().split("[\\s,]+");
            Double[] values = new Double[pairs.length];
            try {
                for (int i = 0; i < pairs.length; i++) {
                    values[i] = Double.parseDouble(pairs[i]);
                }
                if (values.length >= 4) {
                    if (closed) {
                        Polygon polygon = new Polygon();
                        polygon.getPoints().addAll(values);
                        polygon.setFill(fill);
                        result.add(polygon);
                    } else {
                        Polyline polyline = new Polyline();
                        polyline.getPoints().addAll(values);
                        polyline.setStroke(fill);
                        result.add(polyline);
                    }
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return result;
    }

    /**
     * 读取 XML 属性（单双引号均可）。
     */
    private String attr(String attrs, String name) {
        Matcher matcher = Pattern.compile(name + "\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')",
                Pattern.CASE_INSENSITIVE).matcher(attrs);
        if (!matcher.find()) {
            return null;
        }
        return matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
    }

    /**
     * 读取数值属性。
     */
    private double attrDouble(String attrs, String name, double defaultValue) {
        String value = this.attr(attrs, name);
        if (StringUtil.isBlank(value)) {
            return defaultValue;
        }
        try {
            // 兼容 "10px" 形式
            return Double.parseDouble(value.replaceAll("px$", "").trim());
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    /**
     * 解析 SVG viewBox，返回 {minX, minY, width, height}。
     */
    private double[] parseViewBox(String svg) {
        double[] fallback = new double[]{0, 0, 0, 0};
        if (StringUtil.isBlank(svg)) {
            return fallback;
        }
        Matcher matcher = Pattern.compile("viewBox\\s*=\\s*\"([^\"]+)\"",
                Pattern.CASE_INSENSITIVE).matcher(svg);
        if (!matcher.find()) {
            return fallback;
        }
        String[] parts = matcher.group(1).trim().split("[\\s,]+");
        if (parts.length < 4) {
            return fallback;
        }
        try {
            return new double[]{
                    Double.parseDouble(parts[0]), Double.parseDouble(parts[1]),
                    Double.parseDouble(parts[2]), Double.parseDouble(parts[3])};
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    /**
     * 音频视图。
     */
    private void initAudio() {
        this.audioBox.setVisible(true);
        this.mediaControl.setVisible(true);
        this.audioBox.widthProperty().addListener((observable, old, value) -> this.layoutMusic());
        this.audioBox.heightProperty().addListener((observable, old, value) -> this.layoutMusic());
        FXMediaView audio = new FXMediaView();
        audio.setUrl(this.file.toURI().toString());
        this.mediaControl.setup(audio.getMediaPlayer());
        audio.play();
        this.activeMedia = audio;
        this.music.setVisible(true);
        this.layoutMusic();
        this.mediaControl.display();
    }

    /**
     * 视频视图。
     */
    private void initVideo() {
        this.video.setVisible(true);
        this.video.setFitWidth(this.root.getPrefWidth() - 40);
        this.video.setFitHeight(this.root.getPrefHeight() - 120);
        this.mediaControl.setVisible(true);
        this.video.setUrl(this.file.toURI().toString());
        this.mediaControl.setup(this.video.getMediaPlayer());
        this.video.play();
        this.video.display();
        this.mediaControl.display();
        this.activeMedia = this.video;
    }

    /**
     * 音频图标居中。
     */
    private void layoutMusic() {
        double width = this.audioBox.getWidth();
        double height = this.audioBox.getHeight();
        double size = Math.max(80, Math.min(200, height - 160));
        this.music.setSize(size);
        StackPane.setMargin(this.music, new Insets(0, 0, 0, Math.max(0, (width - size) / 2)));
    }

    /**
     * HEX 视图（二进制、PDF、未知类型兜底）。
     */
    private void initHex() {
        try {
            this.hexView.enable();
            this.hexView.openFile(this.file);
            this.statusLabel.init(this.hexView);
        } catch (Exception ex) {
            JulLog.warn("open llm attachment hex failed: " + this.file, ex);
            MessageBox.warn(ex.getMessage(), this.getWindow());
        }
    }

    /**
     * 控件事件：Ctrl+S 无实际编辑意义，仅阻止默认行为。
     */
    @FXML
    private void onDataKeyPressed(KeyEvent event) {
        if (KeyboardUtil.isCtrlS(event)) {
            event.consume();
        }
    }

    /**
     * 获取文件扩展名。
     */
    private String extName(File file) {
        String name = file.getName();
        int index = name.lastIndexOf('.');
        return index < 0 || index == name.length() - 1 ? "" : name.substring(index + 1);
    }

    @Override
    public void onWindowHiding(WindowEvent event) {
        super.onWindowHiding(event);
        if (this.activeMedia != null) {
            try {
                this.activeMedia.getMediaPlayer().stop();
                this.activeMedia.getMediaPlayer().dispose();
            } catch (Exception ignored) {
            }
        }
        if (this.txt != null) {
            this.txt.setText("");
        }
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.view1File();
    }
}
