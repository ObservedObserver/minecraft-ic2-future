package dev.clientutilities;

import dev.clientutilities.mixin.FishingHookAccess;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

/** Client-thread controller. Only one automatic action owner may use the player in a tick. */
public final class Controller {
    public enum Feature { FISH, ATTACK, EAT, HIGHLIGHT }
    private final EnumSet<Feature> enabled = EnumSet.noneOf(Feature.class);
    private final FishingCycle fishing = new FishingCycle();
    private final SlotLease foodSlot = new SlotLease();
    private Object levelIdentity, playerIdentity;
    private long clock, manualUntil, eatStarted;
    private boolean eating, ownsUse;
    private InteractionHand eatHand;
    private ItemStack food = ItemStack.EMPTY;
    private int foodCount;
    private String status = "全部关闭";
    public boolean enabled(Feature feature) { return enabled.contains(feature); }
    public boolean anyEnabled() { return !enabled.isEmpty(); }
    public String status() { return status; }
    public boolean isEating() { return eating; }

    public void toggle(Feature feature) {
        if (!enabled.remove(feature)) enabled.add(feature);
        if (feature == Feature.EAT && !enabled(feature)) stopEating(true);
        if (feature == Feature.FISH) fishing.reset(clock, ClientUtilities.config.castDelay);
    }
    public void disableAll() {
        enabled.clear(); stopEating(true); fishing.reset(clock, 0); status = "全部关闭";
    }
    public void manualInput() {
        foodSlot.abandon(); stopEating(false);
        manualUntil = clock + 40;
        fishing.reset(clock, 40);
    }
    public void tick() {
        clock++;
        var mc = Minecraft.getInstance();
        if (mc.level != levelIdentity || mc.player != playerIdentity) {
            foodSlot.abandon(); disableAll(); levelIdentity = mc.level; playerIdentity = mc.player;
        }
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (!mc.player.isAlive() || mc.player.isSpectator()) { disableAll(); status = "已停止"; return; }
        if (!anyEnabled()) { status = "全部关闭"; return; }
        if (enabled.size() == 1 && enabled(Feature.HIGHLIGHT)) {
            status = "生物高亮 · " + ClientUtilities.config.highlightRange + " 格";
            return;
        }
        if (mc.gui.screen() != null || !mc.isWindowActive() || mc.isPaused() || mc.player.isPassenger()) {
            stopEating(true); fishing.reset(clock, ClientUtilities.config.castDelay);
            status = "暂停 · 界面 / 失焦 / 乘坐"; return;
        }
        if (clock < manualUntil || mc.options.keyAttack.isDown() || (!ownsUse && mc.options.keyUse.isDown())) {
            stopEating(false); status = "暂停 · 手动操作"; return;
        }
        if (eating) {
            tickEating(); return;
        }
        if (mc.player.isUsingItem() || mc.gameMode.isDestroying()) { status = "暂停 · 正在使用物品"; return; }
        if (enabled(Feature.EAT) && mc.player.getFoodData().getFoodLevel() <= ClientUtilities.config.hunger) {
            if (startEating()) return;
            status = "进食 · 快捷栏/副手无可用食物";
        } else status = "等待";
        if (enabled(Feature.ATTACK) && attack()) { fishing.reset(clock, ClientUtilities.config.castDelay); return; }
        if (enabled(Feature.FISH)) fish();
    }
    private record Held(InteractionHand hand, int slot, ItemStack stack) {}
    private Held findFood() {
        var p = Minecraft.getInstance().player;
        Held best = null; float bestScore = -1;
        for (int i = 0; i < 10; i++) {
            ItemStack stack = i == 9 ? p.getOffhandItem() : p.getInventory().getItem(i);
            var nutrition = stack.get(DataComponents.FOOD);
            var consumable = stack.get(DataComponents.CONSUMABLE);
            if (nutrition == null || consumable == null || nutrition.nutrition() <= 0 || !consumable.canConsume(p, stack)) continue;
            if (ClientUtilities.config.excludedFood.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) continue;
            float score = nutrition.saturation() + nutrition.nutrition();
            if (score > bestScore) { bestScore = score; best = new Held(i == 9 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, i, stack); }
        }
        return best;
    }
    private boolean startEating() {
        var mc = Minecraft.getInstance(); var p = mc.player;
        Held candidate = findFood(); if (candidate == null) return false;
        int oldSlot = p.getInventory().getSelectedSlot();
        int selected = candidate.hand == InteractionHand.OFF_HAND ? oldSlot : candidate.slot;
        foodSlot.begin(oldSlot, selected); p.getInventory().setSelectedSlot(selected);
        eatHand = candidate.hand; food = candidate.stack.copy(); foodCount = food.getCount(); eatStarted = clock;
        mc.gameMode.useItem(p, eatHand);
        if (!p.isUsingItem()) { foodSlotRestore(); status = "进食 · 使用未开始"; manualUntil = clock + 10; return true; }
        eating = ownsUse = true; mc.options.keyUse.setDown(true);
        fishing.reset(clock, ClientUtilities.config.castDelay);
        status = "进食 · " + food.getHoverName().getString(); return true;
    }
    private void tickEating() {
        var mc = Minecraft.getInstance(); var p = mc.player;
        if (!foodSlot.owns(p.getInventory().getSelectedSlot())) { stopEating(false); manualUntil = clock + 40; return; }
        ItemStack held = p.getItemInHand(eatHand);
        boolean consumed = held.getCount() < foodCount || !ItemStack.isSameItemSameComponents(food, held);
        if (consumed || !p.isUsingItem() || clock - eatStarted > 200) {
            stopEating(true); status = consumed ? "进食完成" : "进食中断";
            manualUntil = clock + 2; return;
        }
        mc.options.keyUse.setDown(true);
        status = "进食 · " + food.getHoverName().getString();
    }
    private void foodSlotRestore() {
        var p = Minecraft.getInstance().player;
        if (p != null) p.getInventory().setSelectedSlot(foodSlot.release(p.getInventory().getSelectedSlot()));
        else foodSlot.abandon();
    }
    private void stopEating(boolean restore) {
        var mc = Minecraft.getInstance();
        if (ownsUse) {
            mc.options.keyUse.setDown(false);
            if (mc.player != null && mc.gameMode != null && mc.player.isUsingItem()) mc.gameMode.releaseUsingItem(mc.player);
        }
        if (restore) foodSlotRestore(); else foodSlot.abandon();
        eating = ownsUse = false; food = ItemStack.EMPTY;
    }
    private boolean usableRod(ItemStack stack) {
        // Hooking an entity can cost five durability. Never choose a nearly broken rod.
        return stack.getItem() instanceof FishingRodItem && (!stack.isDamageableItem() || stack.getMaxDamage() - stack.getDamageValue() > 5);
    }
    private Held rod() {
        var p = Minecraft.getInstance().player;
        if (usableRod(p.getMainHandItem())) return new Held(InteractionHand.MAIN_HAND, p.getInventory().getSelectedSlot(), p.getMainHandItem());
        if (usableRod(p.getOffhandItem())) return new Held(InteractionHand.OFF_HAND, -1, p.getOffhandItem());
        if (ClientUtilities.config.switchRod) for (int i = 0; i < 9; i++) {
            ItemStack stack = p.getInventory().getItem(i);
            if (usableRod(stack)) return new Held(InteractionHand.MAIN_HAND, i, stack);
        }
        return null;
    }
    private void fish() {
        var mc = Minecraft.getInstance(); var p = mc.player; var c = ClientUtilities.config;
        Held rod = rod();
        if (rod == null) { status = "钓鱼 · 无可用钓竿 / 耐久过低"; fishing.reset(clock, c.castDelay); return; }
        var hook = p.fishing;
        var action = fishing.tick(clock, hook == null ? -1 : hook.getId(),
            hook != null && ((FishingHookAccess) hook).clientUtilities$isBiting(),
            hook != null && hook.isInWater(), hook != null && hook.getHookedIn() != null,
            c.autoCast, c.catchDelay, c.castDelay);
        if (action != FishingCycle.Action.WAIT) {
            if (rod.hand == InteractionHand.MAIN_HAND) p.getInventory().setSelectedSlot(rod.slot);
            mc.gameMode.useItem(p, rod.hand);
            status = action == FishingCycle.Action.CAST ? "钓鱼 · 抛竿" : "钓鱼 · 收竿";
        } else status = hook == null ? "钓鱼 · 等待抛竿" : "钓鱼 · 等待咬钩";
    }
    private boolean weapon(ItemStack stack) {
        return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(Items.TRIDENT)
            || ClientUtilities.config.weapons.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }
    private boolean validTarget(LivingEntity e) {
        var p = Minecraft.getInstance().player; var c = ClientUtilities.config;
        if (e == p || !e.isAlive() || e.isDeadOrDying() || e instanceof OwnableEntity || e.isAlliedTo(p)) return false;
        if (c.ignoreNamed && e.hasCustomName()) return false;
        if (e instanceof Player player) {
            if (!c.players || player.isCreative() || player.isSpectator()
                || c.friends.stream().anyMatch(n -> n.equalsIgnoreCase(player.getGameProfile().name()))) return false;
        } else if (!(e instanceof Enemy) && !(c.animals && e instanceof net.minecraft.world.entity.animal.Animal)) return false;
        var box = e.getBoundingBox(); var eye = p.getEyePosition();
        var closest = new Vec3(Mth.clamp(eye.x, box.minX, box.maxX), Mth.clamp(eye.y, box.minY, box.maxY), Mth.clamp(eye.z, box.minZ, box.maxZ));
        return eye.distanceToSqr(closest) <= c.range * c.range;
    }
    private record AttackTarget(LivingEntity entity, Vec3 point) {}
    private boolean attack() {
        var mc = Minecraft.getInstance(); var p = mc.player;
        if (!weapon(p.getMainHandItem()) || p.cannotAttackWithItem(p.getMainHandItem(), 0)
            || p.getMainHandItem().has(DataComponents.PIERCING_WEAPON)) { status = "攻击 · 请手持武器"; return false; }
        AttackTarget selected = mc.level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(ClientUtilities.config.range + 2), this::validTarget)
            .stream().sorted(Comparator.comparingDouble(p::distanceToSqr))
            .map(e -> new AttackTarget(e, AttackAim.find(p, e, ClientUtilities.config)))
            .filter(t -> t.point() != null).findFirst().orElse(null);
        if (selected == null) { status = "攻击 · 无目标"; return false; }
        LivingEntity target = selected.entity();
        if (ClientUtilities.config.faceTarget) {
            var delta = selected.point().subtract(p.getEyePosition());
            p.setYRot((float) Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90);
            p.setXRot((float) -Math.toDegrees(Math.atan2(delta.y, Math.sqrt(delta.x * delta.x + delta.z * delta.z))));
        }
        status = "攻击 · " + target.getName().getString();
        if (p.getAttackStrengthScale(0) >= 1) {
            mc.gameMode.attack(p, target); p.swing(InteractionHand.MAIN_HAND, p.getMainHandItem().getAttackAnimation(), false);
        }
        return true;
    }
}
