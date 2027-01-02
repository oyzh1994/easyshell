package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.database.AccessSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DuckdbSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ClickhouseSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.CrateDBSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TDengineSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DamengSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.FirebirdSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.InfluxDBSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.QuestDBSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TrinoSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.PhoenixSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.HiveSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.IrisSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.H2SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.HSqlDBSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DerbySVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.MariadbSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.OceanbaseSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.PolardbxSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.MysqlSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TidbSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DoltSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.GreatsqlSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.OracleSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.PostgreSQLSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.KingbaseSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.CockroachDBSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.OpenGuassSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.SqlServerSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.SqliteSVGGlyph;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.pane.FXStackPane;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controls.table.FXTableCell;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.beans.property.ReadOnlyObjectWrapper;

import java.util.Locale;

/**
 * 驱动身份列：数据库图标、驱动名称与用途说明。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverInfoTableColumn extends FXTableColumn<JdbcDriver, JdbcDriver> {

    /**
     * 构造ShellDriverInfoTableColumn实例
     */
    public ShellDriverInfoTableColumn() {
        this.cellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        this.cellFactory(column -> new InfoCell());
    }

    private static final class InfoCell extends FXTableCell<JdbcDriver, JdbcDriver> {

        private final FXHBox content = new FXHBox();

        private final FXStackPane iconBox = new FXStackPane();

        private final FXLabel nameLabel = new FXLabel();

        private final FXLabel metaLabel = new FXLabel();

        /**
         * 构造InfoCell实例
         */
        private InfoCell() {
            this.content.spacing(11);
            this.content.getStyleClass().add("driver-identity-cell");
            this.iconBox.getStyleClass().add("driver-type-icon");
            this.nameLabel.getStyleClass().add("driver-driver-name");
            this.metaLabel.getStyleClass().add("driver-driver-meta");
            FXVBox textBox = new FXVBox();
            textBox.spacing(2);
            textBox.getChildren().addAll(this.nameLabel, this.metaLabel);
            this.content.getChildren().addAll(this.iconBox, textBox);
            this.setLineHeight(58);
        }

        @Override
        protected void updateItem(JdbcDriver item, boolean empty) {
            super.updateItem(item, empty);
            super.text(null);
            if (empty || item == null) {
                super.graphic(null);
                return;
            }
            this.iconBox.getChildren().setAll(iconFor(item.getType()));
            this.nameLabel.text(item.displayName());
            String type = item.getType() == null
                    ? "" : item.getType().toUpperCase(Locale.ROOT);
            String remark = item.remark();
            String meta = StringUtil.isBlank(remark) ? type : type + "  ·  " + remark;
            if (StringUtil.isNotBlank(item.getJdkTarget())) {
                meta += "  ·  JDK " + item.getJdkTarget();
            }
            if (!JdbcDriverUtil.isJdkCompatible(item)) {
                meta += "  ·  " + ShellI18nHelper.driverJdkIncompatible(
                        item.getJdkTarget(), Runtime.version().feature());
            }
            this.metaLabel.text(meta);
            super.graphic(this.content);
            this.initLineHeight();
        }
    }

    /**
     * 获取图标For
     *
     * @param type 类型
     * @return 处理结果
     */
    private static SVGGlyph iconFor(String type) {
        String typeValue = type == null ? "" : type.toUpperCase(Locale.ROOT);
        return switch (typeValue) {
            case "MYSQL" -> new MysqlSVGGlyph();
            case "MARIADB" -> new MariadbSVGGlyph();
            case "TIDB" -> new TidbSVGGlyph();
            case "DOLT" -> new DoltSVGGlyph();
            case "GREATSQL" -> new GreatsqlSVGGlyph();
            case "OCEANBASE" -> new OceanbaseSVGGlyph();
            case "POLARDBX" -> new PolardbxSVGGlyph();
            case "ORACLE" -> new OracleSVGGlyph();
            case "DM" -> new DamengSVGGlyph();
            case "FIREBIRD" -> new FirebirdSVGGlyph();
            case "QUESTDB" -> new QuestDBSVGGlyph();
            case "INFLUXDB" -> new InfluxDBSVGGlyph();
            case "PHOENIX" -> new PhoenixSVGGlyph();
            case "HIVE" -> new HiveSVGGlyph();
            case "TRINO" -> new TrinoSVGGlyph();
            case "IRIS" -> new IrisSVGGlyph();
            case "POSTGRESQL" -> new PostgreSQLSVGGlyph();
            case "OPENGAUSS" -> new OpenGuassSVGGlyph();
            case "KINGBASE" -> new KingbaseSVGGlyph();
            case "COCKROACHDB" -> new CockroachDBSVGGlyph();
            case "SQLSERVER" -> new SqlServerSVGGlyph();
            case "SQLITE" -> new SqliteSVGGlyph();
            case "ACCESS" -> new AccessSVGGlyph();
            case "DUCKDB" -> new DuckdbSVGGlyph();
            case "CLICKHOUSE" -> new ClickhouseSVGGlyph();
            case "CRATEDB" -> new CrateDBSVGGlyph();
            case "TDENGINE" -> new TDengineSVGGlyph();
            case "H2" -> new H2SVGGlyph();
            case "HSQLDB" -> new HSqlDBSVGGlyph();
            case "DERBY" -> new DerbySVGGlyph();
            default -> new DatabaseSVGGlyph();
        };
    }
}
