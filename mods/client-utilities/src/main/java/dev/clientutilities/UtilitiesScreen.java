package dev.clientutilities;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.*;

/** Compact native screen, usable with mouse, keyboard navigation and GUI scaling. */
public final class UtilitiesScreen extends Screen {
    private int page, left, top, panelWidth;
    private EditBox food, weapons, friends, highlightRadius;
    private String error = "";
    public UtilitiesScreen() { super(Component.literal("生活与战斗助手")); }
    private Button button(String label, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 20).build());
    }
    @Override protected void init() {
        panelWidth = Math.min(400, width - 20); left = (width - panelWidth) / 2; top = Math.max(0, (height - 240) / 2);
        int third = (panelWidth - 16) / 3;
        button("功能", left, top + 24, third, () -> show(0));
        button("参数", left + third + 8, top + 24, third, () -> show(1));
        button("物品与好友", left + (third + 8) * 2, top + 24, third, () -> show(2));
        var c = ClientUtilities.config;
        if (page == 0) {
            feature("自动钓鱼", Controller.Feature.FISH, top + 50);
            feature("自动攻击", Controller.Feature.ATTACK, top + 75);
            feature("自动吃饭", Controller.Feature.EAT, top + 100);
            feature("生物高亮", Controller.Feature.HIGHLIGHT, top + 125);
            button("全部关闭", left, top + 168, panelWidth, () -> { ClientUtilities.CONTROL.disableAll(); rebuildWidgets(); });
        } else if (page == 1) {
            int col = (panelWidth - 8) / 2, right = left + col + 8;
            button("咬钩等待：" + c.catchDelay + " tick", left, top + 58, col, () -> { c.catchDelay = c.catchDelay == 15 ? 1 : c.catchDelay + 1; changed(); });
            button("抛竿间隔：" + c.castDelay + " tick", right, top + 58, col, () -> { c.castDelay = c.castDelay >= 40 ? 5 : c.castDelay + 1; changed(); });
            button("自动抛竿：" + yes(c.autoCast), left, top + 83, col, () -> { c.autoCast = !c.autoCast; changed(); });
            button("自动选竿：" + yes(c.switchRod), right, top + 83, col, () -> { c.switchRod = !c.switchRod; changed(); });
            button("进食饥饿值 ≤ " + c.hunger + "/20", left, top + 108, col, () -> { c.hunger = c.hunger == 19 ? 1 : c.hunger + 1; changed(); });
            button("显示状态：" + yes(c.hud), right, top + 108, col, () -> { c.hud = !c.hud; changed(); });
            button("攻击设置…", left, top + 143, col, () -> show(3));
            button("高亮距离 · " + c.highlightRange + " 格…", right, top + 143, col, () -> show(4));
        } else if (page == 4) {
            highlightRadius = new EditBox(font, left, top + 85, panelWidth, 20, Component.literal("高亮半径（格）"));
            highlightRadius.setMaxLength(8);
            highlightRadius.setValue(Integer.toString(c.highlightRange));
            addRenderableWidget(highlightRadius);
        } else if (page == 3) {
            int col = (panelWidth - 8) / 2, right = left + col + 8;
            button("攻击距离：" + String.format(Locale.ROOT, "%.1f 格", c.range), left, top + 58, col, () -> { c.range = c.range >= 4.5 ? 1 : Math.round((c.range + .5) * 2) / 2.0; changed(); });
            button("攻击视角：" + (c.faceTarget ? "跟随目标" : "自由"), right, top + 58, col, () -> { c.faceTarget = !c.faceTarget; changed(); });
            button("隔墙攻击：" + yes(c.throughWalls), left, top + 83, col, () -> { c.throughWalls = !c.throughWalls; changed(); });
            var wallsButton = button("隔墙距离：" + String.format(Locale.ROOT, "%.1f 格", c.wallsRange), right, top + 83, col, () -> { c.wallsRange = c.wallsRange >= 4.5 ? 0 : Math.round((c.wallsRange + .5) * 2) / 2.0; changed(); });
            wallsButton.active = c.throughWalls;
            button("攻击玩家：" + yes(c.players), left, top + 108, col, () -> { c.players = !c.players; changed(); });
            button("攻击动物：" + yes(c.animals), right, top + 108, col, () -> { c.animals = !c.animals; changed(); });
            button("保护命名生物：" + yes(c.ignoreNamed), left, top + 133, panelWidth, () -> { c.ignoreNamed = !c.ignoreNamed; changed(); });
        } else {
            food = field("不自动食用的物品 ID", c.excludedFood, top + 73);
            weapons = field("额外武器 ID", c.weapons, top + 117);
            friends = field("不攻击的玩家名", c.friends, top + 161);
        }
        button("保存并返回游戏", left, top + 214, panelWidth, this::onClose);
    }
    private void feature(String name, Controller.Feature feature, int y) {
        button(name + "   " + yes(ClientUtilities.CONTROL.enabled(feature)), left, y, panelWidth,
            () -> { ClientUtilities.CONTROL.toggle(feature); rebuildWidgets(); });
    }
    private EditBox field(String name, List<String> values, int y) {
        var box = new EditBox(font, left, y, panelWidth, 20, Component.literal(name));
        box.setMaxLength(4096); box.setValue(String.join(",", values)); addRenderableWidget(box); return box;
    }
    private String yes(boolean value) { return value ? "开启" : "关闭"; }
    private List<String> parse(EditBox box) { return Arrays.stream(box.getValue().split("[,，]")).map(String::trim).filter(s -> !s.isEmpty()).toList(); }
    private boolean collect() {
        if (page == 4) {
            String value = highlightRadius.getValue();
            int radius = value.matches("[0-9]{1,3}") ? Integer.parseInt(value) : 0;
            if (radius < 1 || radius > ClientConfig.MAX_HIGHLIGHT_RANGE) {
                error = "请输入 1 到 " + ClientConfig.MAX_HIGHLIGHT_RANGE + " 之间的整数";
                return false;
            }
            ClientUtilities.config.highlightRange = radius;
            error = "";
        }
        if (page != 2 || food == null) return true;
        var excluded = parse(food); var extra = parse(weapons);
        if (java.util.stream.Stream.concat(excluded.stream(), extra.stream()).anyMatch(s -> !s.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))) {
            error = "物品 ID 请写 namespace:item，用逗号分隔"; return false;
        }
        ClientUtilities.config.excludedFood = new ArrayList<>(excluded); ClientUtilities.config.weapons = new ArrayList<>(extra);
        ClientUtilities.config.friends = new ArrayList<>(parse(friends)); error = ""; return true;
    }
    private void changed() { ClientUtilities.save(); rebuildWidgets(); }
    private void show(int next) { if (collect()) { ClientUtilities.save(); page = next; rebuildWidgets(); } }
    @Override public void onClose() {
        if (collect() && ClientUtilities.save()) super.onClose();
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        g.fill(left - 8, top - 5, left + panelWidth + 8, top + 239, 0xee15232c);
        g.centeredText(font, title, width / 2, top + 5, 0xffa9efd4);
        if (page == 0) {
            g.text(font, "打开菜单时自动动作暂停；宠物始终受保护", left, top + 150, 0xffb9c9d1);
            g.text(font, "独立快捷键可在游戏的按键设置中绑定", left, top + 194, 0xffb9c9d1);
        } else if (page == 3) {
            g.text(font, "露出脚或身体即可识别，无需开启隔墙", left, top + 165, 0xffb9c9d1);
            g.text(font, "隔墙距离同时受总距离限制；命中由服务器决定", left, top + 185, 0xffb9c9d1);
        } else if (page == 4) {
            g.text(font, "高亮半径（1–" + ClientConfig.MAX_HIGHLIGHT_RANGE + " 格）", left, top + 65, 0xffb9c9d1);
            g.text(font, "显示已加载的生物，距离从玩家位置计算", left, top + 118, 0xffb9c9d1);
        } else if (page == 2) {
            g.text(font, "不自动食用的物品 ID（逗号分隔）", left, top + 60, 0xffb9c9d1);
            g.text(font, "额外武器 ID（原版剑斧与三叉戟已支持）", left, top + 104, 0xffb9c9d1);
            g.text(font, "不攻击的玩家名（逗号分隔）", left, top + 148, 0xffb9c9d1);
            g.text(font, "吃饭只选快捷栏/副手；设置保存，开关不保存", left, top + 190, 0xffb9c9d1);
        }
        super.extractRenderState(g, mouseX, mouseY, partial);
        String message = error.isEmpty() ? ClientUtilities.configError : error;
        if (!message.isEmpty()) g.centeredText(font, message, width / 2, Math.min(height - 10, top + 240), 0xffff7777);
    }
}
