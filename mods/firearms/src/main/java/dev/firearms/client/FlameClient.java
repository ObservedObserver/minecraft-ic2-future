package dev.firearms.client;

import dev.firearms.*;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

final class FlameClient {
    private static boolean armed, held;
    private static int slot = -1, refresh;
    private static net.minecraft.client.multiplayer.ClientLevel world;

    static void install(IEventBus bus) {
        bus.addListener((RegisterSpecialModelRendererEvent event) ->
                event.register(Firearms.id("flame_equipment"),FlameItemRenderer.Unbaked.CODEC));
        NeoForge.EVENT_BUS.addListener(FlameItemRenderer::firstPerson);
        bus.addListener((RegisterParticleProvidersEvent event) -> event.registerSpecial(Firearms.FLAME_STREAM.get(),
                (type, level, x, y, z, dx, dy, dz, random) -> {
            Vec3 start = new Vec3(x, y, z), forward = new Vec3(dx, dy, dz).normalize();
            Vec3 visualStart = plumeOrigin(start,forward);
            Vec3 side = forward.cross(Math.abs(forward.y) < .9 ? new Vec3(0,1,0) : new Vec3(1,0,0)).normalize();
            Vec3 up = forward.cross(side);
            var engine = Minecraft.getInstance().particleEngine;
            for (int ray = 0; ray < 5; ray++) {
                double angle = (ray + random.nextDouble()) * Math.PI * 2 / 5;
                double radius = FlameStream.RADIUS * Math.sqrt(random.nextDouble());
                Vec3 end = start.add(forward.scale(FlameStream.RANGE)).add(side.scale(radius * Math.cos(angle)))
                        .add(up.scale(radius * Math.sin(angle)));
                Vec3 endInWorld = FlameStream.clipped(level,start,end);
                Vec3 origin = endInWorld.subtract(visualStart).dot(forward)>0 ? visualStart : start;
                Vec3 span = end.subtract(origin);
                double limit = FlameStream.clipped(level,origin,endInWorld).distanceTo(origin) / span.length();
                for (double t = .025 + random.nextDouble() * .08; t < limit; t += .135) {
                    Vec3 point = origin.add(span.scale(t));
                    var ember = engine.createParticle(ParticleTypes.FLAME, point.x, point.y, point.z, 0,0,0);
                    if (ember != null) {
                        double drift = Math.min(.022, (limit - t) / 4);
                        ember.setParticleSpeed(span.x * drift, span.y * drift, span.z * drift);
                        ember.scale((float)(1 + t * 2.2));
                        ember.setLifetime(3);
                    }
                }
            }
            return null;
        }));
        bus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(Firearms.id("flame_fuel"), (g,dt) -> {
            var mc = Minecraft.getInstance();
            if (mc.player == null || mc.gui.screen() != null || mc.gui.hud.isHidden()) return;
            var stack = mc.player.getMainHandItem();
            if (!stack.is(Firearms.FLAMETHROWER.get()) && !stack.is(Firearms.FUEL_CANISTER.get())) return;
            var hint = hint(stack);
            g.text(mc.font, hint, g.guiWidth() - mc.font.width(hint) - 12, g.guiHeight() - 48, 0xffffba76);
        }));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event) -> {
            var stack = event.getItemStack();
            if (stack.is(Firearms.FLAMETHROWER.get()) || stack.is(Firearms.FUEL_CANISTER.get()))
                event.getToolTip().add(hint(stack));
        });
    }

    private static Vec3 plumeOrigin(Vec3 start,Vec3 forward) {
        var mc=Minecraft.getInstance();
        var player=mc.player;
        if (!held || player==null || mc.getCameraEntity()!=player || !mc.options.getCameraType().isFirstPerson()
                || !player.getMainHandItem().is(Firearms.FLAMETHROWER.get()) || player.getLookAngle().dot(forward)<.95) return start;
        float side=player.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT ? 1 : -1;
        // Only remap a nearby pulse from the held gun. All endpoints still stop at server-side cover.
        var expected=player.getEyePosition().add(Vec3.directionFromRotation(0,player.getYRot()+90).scale(.23*side))
                .add(0,-.15,0).add(forward.scale(.58));
        if(start.distanceToSqr(expected)>.12)return start;
        return FlameStream.clipped(player.level(),start,FlameItemRenderer.visibleMuzzle(side));
    }

    private static Component hint(ItemStack stack) {
        boolean gun = stack.is(Firearms.FLAMETHROWER.get());
        ItemStack canister = gun ? FuelCanister.installed(stack) : stack;
        var key = CarbineClient.RELOAD.getTranslatedKeyMessage();
        if (canister.isEmpty()) return Component.translatable("hud.firearms.no_canister", key);
        String seconds = String.format(Locale.ROOT, "%.2f", FuelCanister.fuel(canister) / 20.0);
        return Component.translatable(gun ? "hud.firearms.flame_gun" : "hud.firearms.flame_fuel", seconds, key);
    }

    static void tick(Minecraft mc) {
        var player = mc.player;
        boolean valid = player != null && player.isAlive() && !player.isPassenger() && !player.isSpectator()
                && player.getMainHandItem().is(Firearms.FLAMETHROWER.get()) && mc.gui.screen() == null && mc.isWindowActive();
        int selected = valid ? player.getInventory().getSelectedSlot() : -1;
        if (!valid || selected != slot || world != mc.level) {
            if (held && mc.getConnection() != null && world == mc.level) send(false);
            armed = held = false;
            slot = selected;
            world = mc.level;
        }
        if (!valid) return;
        if (CarbineClient.RELOAD.consumeClick()) {
            if (held) send(false);
            armed = held = false;
            ClientPacketDistributor.sendToServer(new GunInput(GunInput.SWAP_CANISTER, player.isShiftKeyDown()));
            return;
        }
        if (!mc.options.keyAttack.isDown()) {
            if (held) send(false);
            held = false;
            armed = true;
        } else if (armed && (!held || player.tickCount >= refresh)) {
            send(true);
            held = true;
            refresh = player.tickCount + 5;
        }
    }

    private static void send(boolean down) {
        ClientPacketDistributor.sendToServer(new GunInput(GunInput.FLAME_TRIGGER, down));
    }
    private FlameClient() {}
}
