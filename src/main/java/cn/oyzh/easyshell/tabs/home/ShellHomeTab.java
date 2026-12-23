 package cn.oyzh.easyshell.tabs.home;

 import cn.oyzh.easyshell.store.ShellSettingStore;
 import cn.oyzh.fx.plus.gui.svg.glyph.HomeSVGGlyph;
 import cn.oyzh.fx.plus.gui.tabs.RichTab;
 import cn.oyzh.i18n.I18nHelper;
 import javafx.scene.Cursor;

 /**
  * shell主页tab
  *
  * @author oyzh
  * @since 2023-08-16
  */
 public class ShellHomeTab extends RichTab {

     /**
      * 构造主页标签页
      */
     public ShellHomeTab() {
         super();
         super.flush();
     }

     @Override
     protected String url() {
         // 全屏模式
         if (ShellSettingStore.SETTING.isLayout2()) {
             return "/tabs/home/shellHomeTab2.fxml";
         }
         return "/tabs/home/shellHomeTab.fxml";
     }

     @Override
     public void flushGraphic() {
         HomeSVGGlyph glyph = (HomeSVGGlyph) this.getGraphic();
         if (glyph == null) {
             glyph = new HomeSVGGlyph();
             glyph.setCursor(Cursor.DEFAULT);
             this.graphic(glyph);
         }
     }

     @Override
     public String getTabTitle() {
         return I18nHelper.homeTitle();
     }

     @Override
     public void initNode() {
         this.setClosable(false);
         super.initNode();
     }
 }
