package cn.oyzh.easyshell.db;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * 视图定义解析测试。
 *
 * <p>样本取自 MySQL 8 / MariaDB 12 的 information_schema.VIEWS.VIEW_DEFINITION，
 * 覆盖单表、带条件、多表、子查询和表达式等写法。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellViewDefinitionUtilTest {

    /**
     * 单表视图：解析出库名和表名
     */
    @Test
    public void sourceTableOfSimpleView() {
        String definition = "select `demo2`.`complex_types`.`id` AS `id`,"
                + "`demo2`.`complex_types`.`c_int` AS `c_int` from `demo2`.`complex_types`";
        assertArrayEquals(new String[]{"demo2", "complex_types"},
                ShellViewDefinitionUtil.sourceTable(definition, "fallback"));
    }

    /**
     * 带条件与排序的单表视图：仍能解析
     */
    @Test
    public void sourceTableOfFilteredView() {
        String definition = "select `db`.`t`.`id` AS `id` from `db`.`t` "
                + "where (`db`.`t`.`c_int` > 0) order by `db`.`t`.`id`";
        assertArrayEquals(new String[]{"db", "t"},
                ShellViewDefinitionUtil.sourceTable(definition, "fallback"));
    }

    /**
     * 未写库名的视图：库名回落到默认库
     */
    @Test
    public void sourceTableFallsBackToDefaultDatabase() {
        String definition = "select `t`.`id` AS `id` from `t`";
        assertArrayEquals(new String[]{"fallback", "t"},
                ShellViewDefinitionUtil.sourceTable(definition, "fallback"));
    }

    /**
     * 关联视图：无法确定唯一基表
     */
    @Test
    public void sourceTableOfJoinViewIsNull() {
        String definition = "select `s`.`id` AS `id` from `db`.`t_simple` `s` "
                + "join `db`.`t_no_pk` `o` on `o`.`a` = `s`.`id`";
        assertNull(ShellViewDefinitionUtil.sourceTable(definition, "db"));
    }

    /**
     * 合并视图：无法确定唯一基表
     */
    @Test
    public void sourceTableOfUnionViewIsNull() {
        String definition = "select `db`.`a`.`id` AS `id` from `db`.`a` "
                + "union select `db`.`b`.`id` AS `id` from `db`.`b`";
        assertNull(ShellViewDefinitionUtil.sourceTable(definition, "db"));
    }

    /**
     * 去重视图：不可更新，也不参与主键识别
     */
    @Test
    public void sourceTableOfDistinctViewIsNull() {
        String definition = "select distinct `db`.`t`.`id` AS `id` from `db`.`t`";
        assertNull(ShellViewDefinitionUtil.sourceTable(definition, "db"));
    }

    /**
     * 子查询视图：第一个 FROM 不是基表，直接放弃
     */
    @Test
    public void sourceTableOfSubQueryViewIsNull() {
        String definition = "select `x`.`id` AS `id` from "
                + "(select `db`.`t`.`id` AS `id` from `db`.`t`) `x`";
        assertNull(ShellViewDefinitionUtil.sourceTable(definition, "db"));
    }

    /**
     * 简单字段投影：输出名与基表字段同名
     */
    @Test
    public void columnAliasOfSimpleProjection() {
        String definition = "select `demo2`.`complex_types`.`id` AS `id`,"
                + "`demo2`.`complex_types`.`name` AS `name` from `demo2`.`complex_types`";
        assertEquals("id", ShellViewDefinitionUtil.columnAlias(definition, "id"));
    }

    /**
     * 简单字段投影带别名：返回视图字段名
     */
    @Test
    public void columnAliasOfRenamedProjection() {
        String definition = "select `db`.`t`.`id` AS `vid` from `db`.`t`";
        assertEquals("vid", ShellViewDefinitionUtil.columnAlias(definition, "id"));
    }

    /**
     * 表达式投影：视图值不等于基表主键，不能当作主键
     */
    @Test
    public void columnAliasOfExpressionIsNull() {
        String definition = "select (`db`.`t`.`id` + 1) AS `id` from `db`.`t`";
        assertNull(ShellViewDefinitionUtil.columnAlias(definition, "id"));
    }

    /**
     * 直接投影且无 AS 别名（PolarDB-X 的 VIEW_DEFINITION 形式）
     */
    @Test
    public void columnAliasOfDirectProjection() {
        String definition = "select `db`.`t`.`id`,`db`.`t`.`name` from `db`.`t`";
        assertEquals("id", ShellViewDefinitionUtil.columnAlias(definition, "id"));
        assertEquals("name", ShellViewDefinitionUtil.columnAlias(definition, "name"));
    }

    /**
     * 表达式里的字符串常量带逗号：不能误判成简单投影
     */
    @Test
    public void columnAliasOfLiteralIsNull() {
        String definition = "select concat(`db`.`t`.`name`,',') AS `id` from `db`.`t`";
        assertNull(ShellViewDefinitionUtil.columnAlias(definition, "id"));
    }

    /**
     * 字段名带转义反引号：按真实字段名匹配
     */
    @Test
    public void columnAliasOfEscapedIdentifier() {
        String definition = "select `db`.`t`.`a``b` AS `a``b` from `db`.`t`";
        assertEquals("a`b", ShellViewDefinitionUtil.columnAlias(definition, "a`b"));
    }
}
