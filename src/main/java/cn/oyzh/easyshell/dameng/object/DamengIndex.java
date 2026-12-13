package cn.oyzh.easyshell.dameng.object;
import java.util.Locale;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexMethodComboBox;
import cn.oyzh.easyshell.db.ShellDBIndexControlHelper;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.fx.db.DBDialect;

/**
 * 达梦索引
 *
 * <p>公共字段、字段列表与状态维护逻辑已提升至 {@link DBIndex}，
 * 此类仅保留达梦特有的类型/方式解析规则与方法前缀。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class DamengIndex extends ShellDBIndexBase implements DBIndex, ObjectCopier<DamengIndex> {

    /**
     * 构造DamengIndex实例
     */
    public DamengIndex() {
        super(DBDialect.DAMENG);
    }

    // 旧实现：type() 把 HASH/FULLTEXT/FUNCTION/BTREE 都当作可达的“方式”写入 method，
    // methodPrefix() 又把其中多数直接拼成 CREATE xxx INDEX 前缀。达梦官方语法仅支持
    // CREATE [UNIQUE] [BITMAP|CLUSTER|SPATIAL] INDEX，HASH 是分区/表空间概念、
    // 全文索引用 CONTEXT INDEX、函数索引用表达式列，均不能写成 CREATE xxx INDEX 前缀，
    // 否则报“第 N 列[HASH]附近出现错误”。现按方言能力统一收敛到 ShellIndexHelper。
    //    public void type(String type, int noneUnique) {
    //        ... 旧映射（含 HASH/FULLTEXT/FUNCTION/BTREE）整段废弃 ...
    //    }
    //    public String methodPrefix() {
    //        String method = this.getMethod();
    //        if (StringUtil.equalsAnyIgnoreCase(method,
    //                "HASH", "BITMAP", "CLUSTER", "FULLTEXT", "SPATIAL")) {
    //            return method.toUpperCase(Locale.ROOT);
    //        }
    //        return "";
    //    }

    /**
     * 根据索引类型与唯一性设置类型和方式。
     * <p>
     * 这里只负责“真实回显”：数据字典返回 HASH/FULLTEXT/FUNCTION 时就保留原值，避免用户
     * 在界面上看到错误的 BTREE。是否能写成 {@code CREATE <METHOD> INDEX} 前缀由
     * {@link #methodPrefix()} 按方言能力另行裁剪，显示与 DDL 生成互不污染。
     *
     * @param type       索引类型
     * @param noneUnique 非唯一标识
     */
    public void type(String type, int noneUnique) {
        this.setUnique(noneUnique == 0);
        this.setType("NORMAL");
        String method;
        if (StringUtil.containsIgnoreCase(type, "BITMAP")) {
            method = "BITMAP";
        } else if (StringUtil.containsIgnoreCase(type, "FUNCTION")) {
            method = "FUNCTION";
        } else if (StringUtil.containsIgnoreCase(type, "FULLTEXT")
                || StringUtil.containsIgnoreCase(type, "CONTEXT")) {
            method = "FULLTEXT";
        } else if (StringUtil.containsIgnoreCase(type, "CLUSTER")) {
            method = "CLUSTER";
        } else if (StringUtil.containsIgnoreCase(type, "SPATIAL")) {
            method = "SPATIAL";
        } else if (StringUtil.equalsAnyIgnoreCase(type, "HASH", "BTREE")) {
            method = type.toUpperCase(Locale.ROOT);
        } else {
            // NORMAL 及其它未识别类型走默认 B+ 树索引
            method = "BTREE";
        }
        this.setMethod(method);
    }

    /**
     * 获取 CREATE INDEX 前的方法前缀（含尾部空格）。
     * <p>
     * 按方言能力判定，只有 BITMAP/CLUSTER/SPATIAL 会输出前缀；HASH/FULLTEXT/FUNCTION/BTREE
     * 走默认 {@code CREATE INDEX} 语法。这样即使旧数据或外部定义里带了不受支持的方法名，
     * 也不会生成达梦无法解析的 {@code CREATE HASH INDEX}。
     *
     * @return 方法前缀
     */
    public String methodPrefix() {
        return ShellIndexHelper.indexMethodPrefix(this.getDialect(), this.getMethod());
    }

    /**
     * 达梦索引方式下拉框。
     * <p>
     * 通用下拉框会列出 HASH/FULLTEXT/FUNCTION，但这些方式在当前生成器中无法稳定落地，
     * 选中后只会被静默创建为普通索引、刷新后显示 BTREE。这里按真实 DDL 能力裁剪选项；
     * 若当前索引从数据库回读到了不可新建的方式，则补入该项以保证回显真实值。
     * </p>
     *
     * @return 方式选择控件
     */
    @Override
    public DBIndexMethodComboBox getMethodControl() {
        DBIndexMethodComboBox comboBox = new DBIndexMethodComboBox(this.getDialect());
        comboBox.clearItems();
        comboBox.addItems(ShellIndexHelper.damengIndexMethodOptions(this.getMethod()));
        return ShellDBIndexControlHelper.methodControl(comboBox, this);
    }

    @Override
    public boolean isInvalid() {
        // 设计页不展示索引类型，类型由方言固定，不参与必填校验
        return StringUtil.isBlank(this.getName()) || !this.hasColumns();
    }

    @Override
    public void copy(DamengIndex index) {
        this.copyIndex(index);
    }
}
