// 该类已停用：控件入口已上提到模型基类 ShellDBIndexBase，方言差异由模型类覆写钩子实现，
// 按项目约定「旧代码先整段注释、测试稳定后统一清理」保留原文，勿再实现或引用。
//package cn.oyzh.easyshell.sqlite.index;
//
//import cn.oyzh.fx.db.DBDialect;
//import cn.oyzh.easyshell.fx.db.table.ShellDBIndexTypeComboBox;
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.fx.db.index.DBIndexColumn;
//import cn.oyzh.easyshell.db.ShellDBIndexControlHelper;
//import cn.oyzh.easyshell.fx.db.table.ShellDBIndexFieldTextFiled;
////import cn.oyzh.easyshell.fx.sqlite.table.ShellSqliteIndexMethodComboBox;
////
//import cn.oyzh.easyshell.sqlite.column.SQLiteColumn;
//import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
//import cn.oyzh.fx.editor.incubator.control.EditorEnlargeTextFiled;
//import cn.oyzh.fx.gui.text.field.ClearableTextField;
//import cn.oyzh.fx.db.util.DBUtil;
//import cn.oyzh.fx.plus.controls.button.FXCheckBox;
//import cn.oyzh.fx.plus.tableview.TableViewUtil;
//import cn.oyzh.i18n.I18nHelper;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * SQLite 索引设计组件。
// *
// * @author oyzh
// * @since 2026-11-03
// */
//public class SQLiteIndexControl extends SQLiteIndex {
//
//    private List<? extends SQLiteColumn> columnList;
//
//    /**
//     * 设置列列表
//     *
//     * @param columnList 列列表
//     */
//    public void setColumnList(List<? extends SQLiteColumn> columnList) {
//        this.columnList = columnList;
//    }
//
//    /**
//     * 获取名称控件
//     *
//     * @return 获取到的名称控件
//     */
//    public ClearableTextField getNameControl() {
//        ClearableTextField field = new ClearableTextField();
//        if (StringUtil.isEmpty(this.getName())) {
//            this.setName(DBUtil.genIndexName());
//        }
//        field.setPromptText(I18nHelper.pleaseInputName());
//        field.setText(this.getName());
//        field.addTextChangeListener((observable, oldValue, newValue) -> {
//            this.setName(newValue);
//            this.setDefinition(this.buildDefinition(this.getName(), this.getColumnDefinition(), this.getWhere()));
//            this.setChanged(true);
//        });
//        TableViewUtil.rowOnCtrlS(field);
//        TableViewUtil.selectRowOnMouseClicked(field);
//        return field;
//    }
//
//    /**
//     * 获取列控件
//     *
//     * @return 获取到的列控件
//     */
//    public ShellDBIndexFieldTextFiled getColumnControl() {
//        if (this.columnList == null) {
//            this.columnList = new ArrayList<>();
//        }
//        // 同步解析出的索引字段到索引数据，供弹窗初始化
//        this.setColumns(this.getIndexColumns());
//        ShellDBIndexFieldTextFiled field = new ShellDBIndexFieldTextFiled(
//                this, this.columnList, this.getIndexColumns());
//        field.setFlexWidth("100% - 12");
//        field.addTextChangeListener((observable, oldValue, newValue) -> {
//            this.setColumns(field.getColumns());
//            this.setDefinition(this.buildDefinition(this.getName(),
//                    this.buildColumnDefinition(this.getColumnNames(field.getColumns())), this.getWhere()));
//            this.setChanged(true);
//        });
//        TableViewUtil.rowOnCtrlS(field);
//        TableViewUtil.selectRowOnMouseClicked(field);
//        return field;
//    }
//
//    /**
//     * 创建唯一选择控件
//     *
//     * @return 唯一选择控件
//     */
//    public FXCheckBox getUniqueControl() {
//        return ShellDBIndexControlHelper.uniqueControl(this);
//    }
//
//    /**
//     * 从索引定义解析已选索引字段
//     *
//     * @return 已选索引字段列表
//     */
//    public List<DBIndexColumn> getIndexColumns() {
//        List<DBIndexColumn> columns = new ArrayList<>();
//        for (String name : this.getColumnNames()) {
//            columns.add(new DBIndexColumn(name, null));
//        }
//        return columns;
//    }
//
//    /**
//     * 提取索引字段名称列表
//     *
//     * @param columns 已选索引字段列表
//     * @return 字段名称列表
//     */
//    private List<String> getColumnNames(List<DBIndexColumn> columns) {
//        List<String> names = new ArrayList<>();
//        if (CollectionUtil.isNotEmpty(columns)) {
//            for (DBIndexColumn column : columns) {
//                if (StringUtil.isNotBlank(column.getColumnName())) {
//                    names.add(column.getColumnName());
//                }
//            }
//        }
//        return names;
//    }
//
//    /**
//     * 获取列Names
//     *
//     * @return 获取到的列Names
//     */
//    public List<String> getColumnNames() {
//        List<String> columns = new ArrayList<>();
//        for (String item : this.splitColumns(this.getColumnDefinition())) {
//            String column = this.parseColumnName(item);
//            if (StringUtil.isNotBlank(column)) {
//                columns.add(column);
//            }
//        }
//        return columns;
//    }
//
//    @Override
//    public boolean isInvalid() {
//        return super.isInvalid() || StringUtil.isBlank(this.getColumnDefinition());
//    }
//
//    /**
//     * 构建列Definition
//     *
//     * @param columns 参数
//     * @return 结果字符串
//     */
//    private String buildColumnDefinition(List<String> columns) {
//        List<String> definitions = new ArrayList<>();
//        for (String column : columns) {
//            if (StringUtil.isBlank(column)) {
//                continue;
//            }
//            if (this.columnList == null || this.columnList.stream()
//                    .anyMatch(item -> StringUtil.equals(item.getName(), column))) {
//                definitions.add(SQLiteGeneratorUtil.quote(column));
//            } else {
//                definitions.add(column);
//            }
//        }
//        return String.join(", ", definitions);
//    }
//
//    /**
//     * 拆分Columns
//     *
//     * @param columns 参数
//     * @return 结果字符串
//     */
//    private List<String> splitColumns(String columns) {
//        List<String> list = new ArrayList<>();
//        StringBuilder builder = new StringBuilder();
//        char quote = 0;
//        int depth = 0;
//        for (int index = 0; index < columns.length(); index++) {
//            char value = columns.charAt(index);
//            if (quote != 0) {
//                builder.append(value);
//                if (value == quote) {
//                    if (quote != ']' && index + 1 < columns.length() && columns.charAt(index + 1) == quote) {
//                        builder.append(columns.charAt(++index));
//                    } else {
//                        quote = 0;
//                    }
//                }
//                continue;
//            }
//            if (value == '\'' || value == '"' || value == '`') {
//                quote = value;
//                builder.append(value);
//            } else if (value == '[') {
//                quote = ']';
//                builder.append(value);
//            } else if (value == '(') {
//                depth++;
//                builder.append(value);
//            } else if (value == ')') {
//                depth--;
//                builder.append(value);
//            } else if (value == ',' && depth == 0) {
//                list.add(builder.toString().trim());
//                builder.setLength(0);
//            } else {
//                builder.append(value);
//            }
//        }
//        if (StringUtil.isNotBlank(builder.toString())) {
//            list.add(builder.toString().trim());
//        }
//        return list;
//    }
//
//    /**
//     * 解析列名称
//     *
//     * @param definition 参数
//     * @return 结果字符串
//     */
//    private String parseColumnName(String definition) {
//        String value = StringUtil.blankToDefault(definition, "").trim();
//        if (value.isEmpty()) {
//            return "";
//        }
//        char first = value.charAt(0);
//        if (first == '"' || first == '`') {
//            int close = value.indexOf(first, 1);
//            return close < 0 ? value : SQLiteGeneratorUtil.unquote(value.substring(0, close + 1));
//        }
//        if (first == '[') {
//            int close = value.indexOf(']', 1);
//            return close < 0 ? value : SQLiteGeneratorUtil.unquote(value.substring(0, close + 1));
//        }
//        int end = 0;
//        while (end < value.length()) {
//            char item = value.charAt(end);
//            if (!Character.isLetterOrDigit(item) && item != '_' && item != '$') {
//                break;
//            }
//            end++;
//        }
//        return end == 0 || (end < value.length() && value.charAt(end) == '(')
//                ? value : value.substring(0, end);
//    }
//
//    // SQLite 索引类型固定为 NORMAL，方法固定为 BTREE，均无需展示配置列。
//    // public ShellDBIndexTypeComboBox getTypeControl() {
//    //     ShellDBIndexTypeComboBox comboBox = new ShellDBIndexTypeComboBox(DBDialect.SQLITE);
//    //     comboBox.selectFirstIfNull(this.getIndexType());
//    //     comboBox.selectedItemChanged((observable, oldValue, newValue) -> {
//    //         this.setDefinition(this.buildDefinition(this.getName(), this.getColumnDefinition(), this.getWhere()));
//    //         this.setChanged(true);
//    //     });
//    //     TableViewUtil.rowOnCtrlS(comboBox);
//    //     TableViewUtil.selectRowOnMouseClicked(comboBox);
//    //     return comboBox;
//    // }
//    //
//    // public ShellSqliteIndexMethodComboBox getMethodControl() {
//    //     ShellSqliteIndexMethodComboBox comboBox = new ShellSqliteIndexMethodComboBox();
//    //     comboBox.selectFirstIfNull("BTREE");
//    //     TableViewUtil.rowOnCtrlS(comboBox);
//    //     TableViewUtil.selectRowOnMouseClicked(comboBox);
//    //     return comboBox;
//    // }
//
//    /**
//     * 获取Where控件
//     *
//     * @return 获取到的Where控件
//     */
//    public ClearableTextField getWhereControl() {
//        ClearableTextField field = new ClearableTextField();
//        field.setPromptText(I18nHelper.pleaseInputContent());
//        field.setFlexWidth("100% - 12");
//        field.setText(this.getWhere());
//        field.addTextChangeListener((observable, oldValue, newValue) -> {
//            this.setDefinition(this.buildDefinition(this.getName(), this.getColumnDefinition(), newValue));
//            this.setChanged(true);
//        });
//        TableViewUtil.rowOnCtrlS(field);
//        TableViewUtil.selectRowOnMouseClicked(field);
//        return field;
//    }
//
//    /**
//     * 创建定义编辑控件
//     *
//     * @return 定义编辑控件
//     */
//    public EditorEnlargeTextFiled getDefinitionControl() {
//        return ShellDBIndexControlHelper.definitionControl(this, true);
//    }
//
//    /**
//     * 获取列Definition
//     *
//     * @return 获取到的列Definition
//     */
//    public String getColumnDefinition() {
//        String sql = StringUtil.blankToDefault(this.getDefinition(), "");
//        int open = this.indexColumnStart(sql);
//        if (open < 0) {
//            return "";
//        }
//        int close = matchingParenthesis(sql, open);
//        return close < 0 ? sql.substring(open + 1).trim()
//                : sql.substring(open + 1, close).trim();
//    }
//
//    /**
//     * 获取Where
//     *
//     * @return 获取到的Where
//     */
//    public String getWhere() {
//        String sql = StringUtil.blankToDefault(this.getDefinition(), "");
//        int open = this.indexColumnStart(sql);
//        if (open < 0) {
//            return "";
//        }
//        int close = matchingParenthesis(sql, open);
//        if (close < 0) {
//            return "";
//        }
//        int where = SQLiteGeneratorUtil.keywordIndex(sql, "WHERE", close + 1);
//        return where < 0 ? ""
//                : SQLiteGeneratorUtil.stripSemicolon(sql.substring(where + 5));
//    }
//
//    /**
//     * 获取索引类型
//     *
//     * @return 获取到的索引类型
//     */
//    public String getIndexType() {
//        return "NORMAL";
//    }
//
//    /**
//     * 构建Definition
//     *
//     * @param name 名称
//     * @param columns 参数
//     * @param where 参数
//     * @return 结果字符串
//     */
//    private String buildDefinition(String name, String columns, String where) {
//        StringBuilder builder = new StringBuilder("CREATE ");
//        if (this.isUnique()) {
//            builder.append("UNIQUE ");
//        }
//        builder.append("INDEX ")
//                .append(SQLiteGeneratorUtil.quote(name))
//                .append(" ON ")
//                .append(SQLiteGeneratorUtil.quote(this.getTableName()))
//                .append(" (")
//                .append(StringUtil.blankToDefault(columns, "").trim())
//                .append(')');
//        if (StringUtil.isNotBlank(where)) {
//            builder.append(" WHERE ").append(where.trim());
//        }
//        return builder.append(';').toString();
//    }
//
//    /**
//     * 获取索引列Start
//     *
//     * @param sql SQL
//     * @return 处理结果
//     */
//    private int indexColumnStart(String sql) {
//        int index = SQLiteGeneratorUtil.keywordIndex(sql, "INDEX", 0);
//        if (index < 0) {
//            return -1;
//        }
//        int cursor = skipWhitespace(sql, index + "INDEX".length());
//        if (matchesKeyword(sql, cursor, "IF")) {
//            cursor = skipWhitespace(sql, cursor + "IF".length());
//            if (matchesKeyword(sql, cursor, "NOT")) {
//                cursor = skipWhitespace(sql, cursor + "NOT".length());
//                if (matchesKeyword(sql, cursor, "EXISTS")) {
//                    cursor = skipWhitespace(sql, cursor + "EXISTS".length());
//                }
//            }
//        }
//        cursor = skipIdentifier(sql, cursor);
//        cursor = skipWhitespace(sql, cursor);
//        if (cursor < sql.length() && sql.charAt(cursor) == '.') {
//            cursor = skipWhitespace(sql, cursor + 1);
//            cursor = skipIdentifier(sql, cursor);
//            cursor = skipWhitespace(sql, cursor);
//        }
//        int on = SQLiteGeneratorUtil.keywordIndex(sql, "ON", cursor);
//        if (on < 0) {
//            return -1;
//        }
//        cursor = skipIdentifier(sql, on + 2);
//        cursor = skipWhitespace(sql, cursor);
//        if (cursor < sql.length() && sql.charAt(cursor) == '.') {
//            cursor = skipWhitespace(sql, cursor + 1);
//            cursor = skipIdentifier(sql, cursor);
//            cursor = skipWhitespace(sql, cursor);
//        }
//        return sql.indexOf('(', cursor);
//    }
//
//    /**
//     * 获取skipIdentifier
//     *
//     * @param sql SQL
//     * @param start 参数
//     * @return 处理结果
//     */
//    private int skipIdentifier(String sql, int start) {
//        int cursor = skipWhitespace(sql, start);
//        if (cursor >= sql.length()) {
//            return cursor;
//        }
//        char quote = sql.charAt(cursor);
//        if (quote == '"' || quote == '`' || quote == '[') {
//            char close = quote == '[' ? ']' : quote;
//            for (cursor++; cursor < sql.length(); cursor++) {
//                if (sql.charAt(cursor) == close) {
//                    if (close != ']' && cursor + 1 < sql.length()
//                            && sql.charAt(cursor + 1) == close) {
//                        cursor++;
//                    } else {
//                        return cursor + 1;
//                    }
//                }
//            }
//            return sql.length();
//        }
//        while (cursor < sql.length()) {
//            char value = sql.charAt(cursor);
//            if (Character.isWhitespace(value) || value == '.' || value == '('
//                    || value == ')' || value == ';' || value == ',') {
//                break;
//            }
//            cursor++;
//        }
//        return cursor;
//    }
//
//    /**
//     * 获取skipWhitespace
//     *
//     * @param sql SQL
//     * @param start 参数
//     * @return 处理结果
//     */
//    private int skipWhitespace(String sql, int start) {
//        int cursor = start;
//        while (cursor < sql.length() && Character.isWhitespace(sql.charAt(cursor))) {
//            cursor++;
//        }
//        return cursor;
//    }
//
//    /**
//     * 判断是否matchesKeyword
//     *
//     * @param sql SQL
//     * @param start 参数
//     * @param keyword 参数
//     * @return 是否满足条件
//     */
//    private boolean matchesKeyword(String sql, int start, String keyword) {
//        return sql.regionMatches(true, start, keyword, 0, keyword.length())
//                && (start + keyword.length() == sql.length()
//                || (!Character.isLetterOrDigit(sql.charAt(start + keyword.length()))
//                && sql.charAt(start + keyword.length()) != '_'));
//    }
//
//    /**
//     * 获取matchingParenthesis
//     *
//     * @param sql SQL
//     * @param openIndex open索引
//     * @return 处理结果
//     */
//    private static int matchingParenthesis(String sql, int openIndex) {
//        int depth = 0;
//        char quote = 0;
//        for (int index = openIndex; index < sql.length(); index++) {
//            char value = sql.charAt(index);
//            if (quote != 0) {
//                if (value == quote) {
//                    quote = 0;
//                }
//                continue;
//            }
//            if (value == '\'' || value == '"' || value == '`') {
//                quote = value;
//            } else if (value == '(') {
//                depth++;
//            } else if (value == ')' && --depth == 0) {
//                return index;
//            }
//        }
//        return -1;
//    }
//
//    /**
//     * 将索引转换为索引编辑控件
//     *
//     * @param index 索引
//     * @return 索引编辑控件
//     */
//    public static SQLiteIndexControl of(SQLiteIndex index) {
//        return ShellDBIndexControlHelper.of(index, SQLiteIndexControl::new);
//    }
//
//    /**
//     * 将索引列表转换为索引编辑控件列表
//     *
//     * @param indices 索引列表
//     * @return 索引编辑控件列表
//     */
//    public static List<SQLiteIndexControl> of(List<SQLiteIndex> indices) {
//        return ShellDBIndexControlHelper.of(indices, SQLiteIndexControl::new);
//    }
//}
//