package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.fx.db.index.DBIndexTypeComboBox;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.editor.incubator.control.EditorEnlargeTextFiled;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.easyshell.fx.db.table.ShellDBIndexFieldTextFiled;
import cn.oyzh.easyshell.db.ShellDBIndexControlHelper;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Hsqldb 索引。
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBIndex}，
 * 此类仅保留 Hsqldb 特有的唯一性 SQL 解析与定义语句归一化能力。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbIndex extends ShellDBIndexBase implements DBIndex, ObjectCopier<HsqldbIndex> {

    private static final Pattern SPATIAL_INDEX = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(?:UNIQUE\\s+)?SPATIAL\\s+INDEX\\b");

    private static final Pattern HASH_INDEX = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(?:UNIQUE\\s+)?HASH\\s+INDEX\\b|\\bUSING\\s+HASH\\b");

    private static final Pattern UNIQUE_INDEX = Pattern.compile(
            "(?is)^\\s*CREATE\\s+UNIQUE\\s+(?:(?:HASH|SPATIAL)\\s+)?INDEX\\b");

    /**
     * 构造HsqldbIndex实例
     */
    public HsqldbIndex() {
        super(DBDialect.HSQLDB);
    }

    /**
     * 构造HsqldbIndex实例
     *
     * @param name 名称
     */
    public HsqldbIndex(String name) {
        this();
        this.setName(name);
    }

    @Override
    public boolean isUnique() {
        return UNIQUE_INDEX.matcher(
                StringUtil.blankToDefault(this.getDefinition(), "")).find();
    }

    @Override
    public void setUnique(boolean unique) {
        String sql = StringUtil.blankToDefault(this.getDefinition(), "").trim();
        if (sql.isEmpty()) {
            return;
        }
        if (unique) {
            if (!this.isUnique()) {
                int index = sql.toUpperCase(Locale.ROOT).indexOf("INDEX");
                if (index >= 0) {
                    sql = sql.substring(0, index) + "UNIQUE " + sql.substring(index);
                }
            }
        } else {
            sql = sql.replaceFirst("(?is)^(\\s*CREATE\\s+)UNIQUE\\s+(INDEX\\b)", "$1$2");
        }
        this.setDefinition(sql);
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || StringUtil.isBlank(this.getDefinition());
    }

    /**
     * 归一化索引定义语句中的对象名和所属表引用。
     *
     * @param previousTable 原表名称
     * @param targetTable   目标表名称
     * @return 归一化后的定义语句
     */
    public String normalizedDefinition(String previousTable, String targetTable) {
        String sql = HsqldbGeneratorUtil.replaceCreateObjectName(
                StringUtil.blankToDefault(this.getDefinition(), "").trim(), this.getName());
        String oldTable = StringUtil.blankToDefault(this.getTableName(), previousTable);
        if (StringUtil.isNotBlank(oldTable) && StringUtil.isNotBlank(targetTable)) {
            sql = HsqldbGeneratorUtil.replaceTableReference(sql, oldTable, targetTable);
        }
        return sql;
    }

    @Override
    public void copy(HsqldbIndex index) {
        if (index == null) {
            return;
        }
        this.copyIndex(index);
        this.setOriginalName(index.originalName());
        this.setOriginalDefinition(index.getOriginalDefinition());
        // Hsqldb 索引字段由 definition 解析而来，源对象通常不带独立的 columns 快照。
        // 设计页渲染列控件时会把解析出的字段回填，此处先把原始快照同步为解析结果，
        // 避免加载后未做任何编辑就被误标为「已变更」。
        List<DBIndexColumn> originalColumns = this.getIndexColumns();
        this.setOriginalColumns(originalColumns);
        this.setColumns(originalColumns);
    }

    /**
     * 创建索引
     *
     * @param tableName 表名称
     * @param columnName 列名称
     * @return 处理结果
     */
    public static HsqldbIndex newIndex(String tableName, String columnName) {
        HsqldbIndex index = new HsqldbIndex();
        index.setName(DBUtil.genIndexName());
        index.setDefinition("CREATE INDEX " + HsqldbGeneratorUtil.quote(index.getName())
                + " ON " + HsqldbGeneratorUtil.quote(tableName) + " ("
                + (StringUtil.isBlank(columnName) ? "" : HsqldbGeneratorUtil.quote(columnName)) + ");");
        index.setTableName(tableName);
        index.setCreated(true);
        return index;
    }

    @Override
    public ClearableTextField getNameControl() {
        ClearableTextField field = new ClearableTextField();
        if (StringUtil.isEmpty(this.getName())) {
            this.setName(DBUtil.genIndexName());
        }
        field.setPromptText(I18nHelper.pleaseInputName());
        field.setText(this.getName());
        field.addTextChangeListener((observable, oldValue, newValue) -> {
            this.setName(newValue);
            this.setDefinition(this.buildDefinition(
                    this.getName(), this.getColumnDefinition(), this.getIndexType(), this.isUnique()));
            this.setChanged(true);
        });
        TableViewUtil.rowOnCtrlS(field);
        TableViewUtil.selectRowOnMouseClicked(field);
        return field;
    }

    /**
     * 获取列控件
     *
     * @return 获取到的列控件
     */
    public ShellDBIndexFieldTextFiled getColumnControl() {
        if (this.columnList == null) {
            this.columnList = new ArrayList<>();
        }
        // 同步解析出的索引字段到索引数据，供弹窗初始化
        this.setColumns(this.getIndexColumns());
        ShellDBIndexFieldTextFiled field = new ShellDBIndexFieldTextFiled(
                this, this.columnList, this.getIndexColumns());
        field.setFlexWidth("100% - 12");
        field.addTextChangeListener((observable, oldValue, newValue) -> {
            this.setColumns(field.getColumns());
            this.setDefinition(this.buildDefinition(this.getName(),
                    this.buildColumnDefinition(this.getColumnNames(field.getColumns())), this.getIndexType(), this.isUnique()));
            this.setChanged(true);
        });
        TableViewUtil.rowOnCtrlS(field);
        TableViewUtil.selectRowOnMouseClicked(field);
        return field;
    }

    /**
     * 从索引定义解析已选索引字段
     *
     * @return 已选索引字段列表
     */
    public List<DBIndexColumn> getIndexColumns() {
        List<DBIndexColumn> columns = new ArrayList<>();
        for (String name : this.getColumnNames()) {
            columns.add(new DBIndexColumn(name, null));
        }
        return columns;
    }

    /**
     * 提取索引字段名称列表
     *
     * @param columns 已选索引字段列表
     * @return 字段名称列表
     */
    private List<String> getColumnNames(List<DBIndexColumn> columns) {
        List<String> names = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(columns)) {
            for (DBIndexColumn column : columns) {
                if (StringUtil.isNotBlank(column.getColumnName())) {
                    names.add(column.getColumnName());
                }
            }
        }
        return names;
    }

    /**
     * 获取列Names
     *
     * @return 获取到的列Names
     */
    public List<String> getColumnNames() {
        List<String> columns = new ArrayList<>();
        for (String item : this.splitColumns(this.getColumnDefinition())) {
            String column = this.parseColumnName(item);
            if (StringUtil.isNotBlank(column)) {
                columns.add(column);
            }
        }
        return columns;
    }

    /**
     * 构建列Definition
     *
     * @param columns 参数
     * @return 结果字符串
     */
    private String buildColumnDefinition(List<String> columns) {
        List<String> definitions = new ArrayList<>();
        for (String column : columns) {
            if (StringUtil.isBlank(column)) {
                continue;
            }
            if (this.columnList == null || this.columnList.stream()
                    .anyMatch(item -> StringUtil.equals(item.getName(), column))) {
                definitions.add(HsqldbGeneratorUtil.quote(column));
            } else {
                definitions.add(column);
            }
        }
        return String.join(", ", definitions);
    }

    /**
     * 拆分Columns
     *
     * @param columns 参数
     * @return 结果字符串
     */
    private List<String> splitColumns(String columns) {
        List<String> list = new ArrayList<>();
        StringBuilder builder = new StringBuilder();
        char quote = 0;
        int depth = 0;
        for (int index = 0; index < columns.length(); index++) {
            char value = columns.charAt(index);
            if (quote != 0) {
                builder.append(value);
                if (value == quote) {
                    if (quote != ']' && index + 1 < columns.length() && columns.charAt(index + 1) == quote) {
                        builder.append(columns.charAt(++index));
                    } else {
                        quote = 0;
                    }
                }
                continue;
            }
            if (value == '\'' || value == '"' || value == '`') {
                quote = value;
                builder.append(value);
            } else if (value == '[') {
                quote = ']';
                builder.append(value);
            } else if (value == '(') {
                depth++;
                builder.append(value);
            } else if (value == ')') {
                depth--;
                builder.append(value);
            } else if (value == ',' && depth == 0) {
                list.add(builder.toString().trim());
                builder.setLength(0);
            } else {
                builder.append(value);
            }
        }
        if (StringUtil.isNotBlank(builder.toString())) {
            list.add(builder.toString().trim());
        }
        return list;
    }

    /**
     * 解析列名称
     *
     * @param definition 参数
     * @return 结果字符串
     */
    private String parseColumnName(String definition) {
        String value = StringUtil.blankToDefault(definition, "").trim();
        if (value.isEmpty()) {
            return "";
        }
        char first = value.charAt(0);
        if (first == '"' || first == '`') {
            int close = value.indexOf(first, 1);
            return close < 0 ? value : HsqldbGeneratorUtil.unquote(value.substring(0, close + 1));
        }
        if (first == '[') {
            int close = value.indexOf(']', 1);
            return close < 0 ? value : HsqldbGeneratorUtil.unquote(value.substring(0, close + 1));
        }
        int end = 0;
        while (end < value.length()) {
            char item = value.charAt(end);
            if (!Character.isLetterOrDigit(item) && item != '_' && item != '$') {
                break;
            }
            end++;
        }
        return end == 0 || (end < value.length() && value.charAt(end) == '(')
                ? value : value.substring(0, end);
    }

    /**
     * 创建唯一选择控件
     *
     * @return 唯一选择控件
     */
    public FXCheckBox getUniqueControl() {
        return ShellDBIndexControlHelper.uniqueControl(this, true);
    }

    /**
     * 获取类型控件
     *
     * @return 获取到的类型控件
     */
    public DBIndexTypeComboBox getTypeControl() {
        DBIndexTypeComboBox comboBox = new DBIndexTypeComboBox(DBDialect.HSQLDB);
        comboBox.selectFirstIfNull(this.getIndexType());
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> {
            this.setIndexType(newValue);
            this.setChanged(true);
        });
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    @Override
    public EditorEnlargeTextFiled getDefinitionControl() {
        return ShellDBIndexControlHelper.definitionControl(this, true);
    }

    /**
     * 获取列Definition
     *
     * @return 获取到的列Definition
     */
    public String getColumnDefinition() {
        String sql = StringUtil.blankToDefault(this.getDefinition(), "");
        int open = this.indexColumnStart(sql);
        if (open < 0) {
            return "";
        }
        int close = matchingParenthesis(sql, open);
        return close < 0 ? sql.substring(open + 1).trim()
                : sql.substring(open + 1, close).trim();
    }

    /**
     * 获取 Hsqldb 索引类型。
     *
     * @return NORMAL、HASH 或 SPATIAL
     */
    public String getIndexType() {
        if (this.isSpatial()) {
            return "SPATIAL";
        }
        if (HASH_INDEX.matcher(StringUtil.blankToDefault(this.getDefinition(), "")).find()) {
            return "HASH";
        }
        return "NORMAL";
    }

    /**
     * 设置 Hsqldb 索引类型。
     *
     * @param type 索引类型
     */
    public void setIndexType(String type) {
        String normalized = StringUtil.blankToDefault(type, "NORMAL").toUpperCase(Locale.ROOT);
        this.setDefinition(this.buildDefinition(
                this.getName(), this.getColumnDefinition(), normalized, this.isUnique()));
    }

    /**
     * 判断是否为Spatial
     *
     * @return 是否满足条件
     */
    private boolean isSpatial() {
        return SPATIAL_INDEX.matcher(
                StringUtil.blankToDefault(this.getDefinition(), "")).find();
    }

    /**
     * 构建Definition
     *
     * @param name 名称
     * @param columns 参数
     * @param type 类型
     * @param unique 参数
     * @return 结果字符串
     */
    private String buildDefinition(String name, String columns, String type, boolean unique) {
        StringBuilder builder = new StringBuilder("CREATE ");
        if (unique) {
            builder.append("UNIQUE ");
        }
        if ("HASH".equalsIgnoreCase(type)) {
            builder.append("HASH ");
        } else if ("SPATIAL".equalsIgnoreCase(type)) {
            builder.append("SPATIAL ");
        }
        builder.append("INDEX ")
                .append(HsqldbGeneratorUtil.quote(name))
                .append(" ON ")
                .append(HsqldbGeneratorUtil.quote(this.getTableName()))
                .append(" (")
                .append(StringUtil.blankToDefault(columns, "").trim())
                .append(')');
        return builder.append(';').toString();
    }

    /**
     * 获取索引列Start
     *
     * @param sql SQL
     * @return 处理结果
     */
    private int indexColumnStart(String sql) {
        int index = HsqldbGeneratorUtil.keywordIndex(sql, "INDEX", 0);
        if (index < 0) {
            return -1;
        }
        int cursor = skipWhitespace(sql, index + "INDEX".length());
        if (matchesKeyword(sql, cursor, "IF")) {
            cursor = skipWhitespace(sql, cursor + "IF".length());
            if (matchesKeyword(sql, cursor, "NOT")) {
                cursor = skipWhitespace(sql, cursor + "NOT".length());
                if (matchesKeyword(sql, cursor, "EXISTS")) {
                    cursor = skipWhitespace(sql, cursor + "EXISTS".length());
                }
            }
        }
        cursor = skipIdentifier(sql, cursor);
        cursor = skipWhitespace(sql, cursor);
        if (cursor < sql.length() && sql.charAt(cursor) == '.') {
            cursor = skipWhitespace(sql, cursor + 1);
            cursor = skipIdentifier(sql, cursor);
            cursor = skipWhitespace(sql, cursor);
        }
        int on = HsqldbGeneratorUtil.keywordIndex(sql, "ON", cursor);
        if (on < 0) {
            return -1;
        }
        cursor = skipIdentifier(sql, on + 2);
        cursor = skipWhitespace(sql, cursor);
        if (cursor < sql.length() && sql.charAt(cursor) == '.') {
            cursor = skipWhitespace(sql, cursor + 1);
            cursor = skipIdentifier(sql, cursor);
            cursor = skipWhitespace(sql, cursor);
        }
        return sql.indexOf('(', cursor);
    }

    /**
     * 获取skipIdentifier
     *
     * @param sql SQL
     * @param start 参数
     * @return 处理结果
     */
    private int skipIdentifier(String sql, int start) {
        int cursor = skipWhitespace(sql, start);
        if (cursor >= sql.length()) {
            return cursor;
        }
        char quote = sql.charAt(cursor);
        if (quote == '"' || quote == '`' || quote == '[') {
            char close = quote == '[' ? ']' : quote;
            for (cursor++; cursor < sql.length(); cursor++) {
                if (sql.charAt(cursor) == close) {
                    if (close != ']' && cursor + 1 < sql.length()
                            && sql.charAt(cursor + 1) == close) {
                        cursor++;
                    } else {
                        return cursor + 1;
                    }
                }
            }
            return sql.length();
        }
        while (cursor < sql.length()) {
            char value = sql.charAt(cursor);
            if (Character.isWhitespace(value) || value == '.' || value == '('
                    || value == ')' || value == ';' || value == ',') {
                break;
            }
            cursor++;
        }
        return cursor;
    }

    /**
     * 获取skipWhitespace
     *
     * @param sql SQL
     * @param start 参数
     * @return 处理结果
     */
    private int skipWhitespace(String sql, int start) {
        int cursor = start;
        while (cursor < sql.length() && Character.isWhitespace(sql.charAt(cursor))) {
            cursor++;
        }
        return cursor;
    }

    /**
     * 判断是否matchesKeyword
     *
     * @param sql SQL
     * @param start 参数
     * @param keyword 参数
     * @return 是否满足条件
     */
    private boolean matchesKeyword(String sql, int start, String keyword) {
        return sql.regionMatches(true, start, keyword, 0, keyword.length())
                && (start + keyword.length() == sql.length()
                || (!Character.isLetterOrDigit(sql.charAt(start + keyword.length()))
                && sql.charAt(start + keyword.length()) != '_'));
    }

    /**
     * 获取matchingParenthesis
     *
     * @param sql SQL
     * @param openIndex open索引
     * @return 处理结果
     */
    private static int matchingParenthesis(String sql, int openIndex) {
        int depth = 0;
        char quote = 0;
        for (int index = openIndex; index < sql.length(); index++) {
            char value = sql.charAt(index);
            if (quote != 0) {
                if (value == quote) {
                    quote = 0;
                }
                continue;
            }
            if (value == '\'' || value == '"' || value == '`') {
                quote = value;
            } else if (value == '(') {
                depth++;
            } else if (value == ')' && --depth == 0) {
                return index;
            }
        }
        return -1;
    }
}
