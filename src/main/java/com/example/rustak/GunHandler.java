package com.example.rustak;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Вся серверная логика автомата: стрельба хитсканом, магазин, перезарядка, отдача. */
public final class GunHandler {
    // ===== Настройки баланса (меняй под себя) =====
    public static final int MAG_SIZE = 30;                 // как в Rust
    public static final int RELOAD_TICKS = 50;             // 2.5 сек
    private static final double FIRE_INTERVAL_TICKS = 2.6667; // 450 выстр/мин (20 тиков/сек * 60 / 450)
    private static final double RANGE = 120.0;             // дальность луча в блоках
    private static final float BODY_DAMAGE = 5.0f;         // 2.5 сердца
    private static final float HEAD_MULTIPLIER = 2.0f;     // хедшот
    private static final float BASE_SPREAD = 0.4f;         // разброс, градусы
    private static final float SPREAD_PER_SHOT = 0.12f;    // прирост разброса за выстрел в очереди
    private static final float MAX_SPREAD = 3.0f;
    private static final float BASE_RECOIL = 0.9f;         // подброс камеры, градусы
    private static final float RECOIL_PER_SHOT = 0.12f;

    private static final class GunState {
        double readyAt = 0;      // тик, начиная с которого можно стрелять
        int reloadEnd = -1;      // тик конца перезарядки, -1 = не перезаряжается
        int lastShotTick = -100;
        int burst = 0;           // сколько выстрелов подряд
    }

    private static final Map<UUID, GunState> STATES = new HashMap<>();

    private GunHandler() {}

    public static void init() {
        ServerPlayNetworking.registerGlobalReceiver(FirePayload.ID,
                (payload, context) -> tryFire(context.player(), context.server().getTicks()));
        ServerPlayNetworking.registerGlobalReceiver(ReloadPayload.ID,
                (payload, context) -> tryReload(context.player(), context.server().getTicks()));
        ServerTickEvents.END_SERVER_TICK.register(GunHandler::tickReloads);
        ServerPlayConnectionEvents.DISCONNECT.register(
                (handler, server) -> STATES.remove(handler.getPlayer().getUuid()));
    }

    private static GunState state(ServerPlayerEntity player) {
        return STATES.computeIfAbsent(player.getUuid(), id -> new GunState());
    }

    // ===================== СТРЕЛЬБА =====================
    private static void tryFire(ServerPlayerEntity player, int tick) {
        if (!player.isAlive() || player.isSpectator()) return;
        ItemStack stack = player.getMainHandStack();
        if (!stack.isOf(ModItems.AK47)) return;

        GunState st = state(player);
        if (st.reloadEnd >= 0 || tick < st.readyAt) return;

        ServerWorld world = player.getEntityWorld();
        int ammo = stack.getOrDefault(ModComponents.AMMO, 0);

        if (ammo <= 0) {
            st.readyAt = tick + 8;
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 0.8f, 1.6f);
            player.sendMessage(Text.translatable("message.rustak.empty"), true);
            return;
        }

        // Ограничение темпа стрельбы с дробным интервалом (чередует 2 и 3 тика)
        st.readyAt = Math.max(st.readyAt, tick - 1.0) + FIRE_INTERVAL_TICKS;

        if (!player.isCreative()) {
            ammo--;
            stack.set(ModComponents.AMMO, ammo);
        }

        // Разброс и отдача растут, пока игрок держит очередь
        if (tick - st.lastShotTick > 8) st.burst = 0;
        st.lastShotTick = tick;
        float spread = Math.min(BASE_SPREAD + st.burst * SPREAD_PER_SHOT, MAX_SPREAD);
        float recoilPitch = BASE_RECOIL + Math.min(st.burst, 10) * RECOIL_PER_SHOT;
        st.burst++;

        ThreadLocalRandom rng = ThreadLocalRandom.current();
        float pitch = player.getPitch() + (rng.nextFloat() * 2f - 1f) * spread;
        float yaw = player.getYaw() + (rng.nextFloat() * 2f - 1f) * spread;
        Vec3d dir = Vec3d.fromPolar(pitch, yaw);

        // 1) Луч по блокам — чтобы не стрелять сквозь стены
        Vec3d eye = player.getEyePos();
        Vec3d farEnd = eye.add(dir.multiply(RANGE));
        BlockHitResult blockHit = world.raycast(new RaycastContext(
                eye, farEnd, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        double maxDist = blockHit.getType() == HitResult.Type.MISS
                ? RANGE : blockHit.getPos().distanceTo(eye);
        Vec3d clipEnd = eye.add(dir.multiply(maxDist));

        // 2) Луч по сущностям до ближайшей стены
        Box searchBox = player.getBoundingBox().stretch(dir.multiply(maxDist)).expand(1.0);
        EntityHitResult entityHit = ProjectileUtil.raycast(
                player, eye, clipEnd, searchBox,
                e -> !e.isSpectator() && e.canHit(),
                maxDist * maxDist); // в ванильной функции дистанция передаётся в квадрате

        Vec3d hitPos = clipEnd;
        if (entityHit != null) {
            hitPos = entityHit.getPos();
            Entity hit = entityHit.getEntity();
            if (hit instanceof LivingEntity target) {
                boolean headshot = hitPos.y >= target.getEyeY() - 0.2;
                float damage = BODY_DAMAGE * (headshot ? HEAD_MULTIPLIER : 1.0f);
                // Сбрасываем "кадры неуязвимости", иначе очередь почти не наносит урон
                target.timeUntilRegen = 0;
                target.damage(world, world.getDamageSources().playerAttack(player), damage);
                player.playSoundToPlayer(SoundEvents.ENTITY_ARROW_HIT_PLAYER,
                        SoundCategory.PLAYERS, 0.6f, headshot ? 1.8f : 1.0f);
            }
        }

        // Эффекты: дульная вспышка, попадание, звук выстрела
        Vec3d muzzle = eye.add(dir.multiply(1.0)).add(0, -0.15, 0);
        world.spawnParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z, 2, 0.02, 0.02, 0.02, 0.01);
        world.spawnParticles(entityHit != null ? ParticleTypes.CRIT : ParticleTypes.SMOKE,
                hitPos.x, hitPos.y, hitPos.z, 4, 0.05, 0.05, 0.05, 0.1);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, SoundCategory.PLAYERS, 2.0f, 1.5f);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 0.25f, 2.0f);

        ServerPlayNetworking.send(player,
                new RecoilPayload(recoilPitch, (rng.nextFloat() * 2f - 1f) * 0.5f));
        player.sendMessage(Text.translatable("message.rustak.ammo", ammo, MAG_SIZE), true);
    }

    // ===================== ПЕРЕЗАРЯДКА =====================
    private static void tryReload(ServerPlayerEntity player, int tick) {
        if (!player.isAlive() || player.isSpectator()) return;
        ItemStack stack = player.getMainHandStack();
        if (!stack.isOf(ModItems.AK47)) return;

        GunState st = state(player);
        if (st.reloadEnd >= 0) return;
        if (stack.getOrDefault(ModComponents.AMMO, 0) >= MAG_SIZE) return;

        if (!player.isCreative() && countAmmo(player) == 0) {
            player.sendMessage(Text.translatable("message.rustak.no_ammo"), true);
            return;
        }

        st.reloadEnd = tick + RELOAD_TICKS;
        player.getEntityWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_CROSSBOW_LOADING_START.value(), SoundCategory.PLAYERS, 1.0f, 1.2f);
        player.sendMessage(Text.translatable("message.rustak.reloading"), true);
    }

    private static void tickReloads(MinecraftServer server) {
        int tick = server.getTicks();
        Iterator<Map.Entry<UUID, GunState>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, GunState> entry = it.next();
            GunState st = entry.getValue();
            if (st.reloadEnd < 0) continue;

            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            if (player == null) {
                it.remove();
                continue;
            }

            ItemStack stack = player.getMainHandStack();
            if (!player.isAlive() || !stack.isOf(ModItems.AK47)) {
                st.reloadEnd = -1; // сменил предмет или умер — перезарядка сорвана
                continue;
            }

            if (tick == st.reloadEnd - RELOAD_TICKS / 2) {
                player.getEntityWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ITEM_CROSSBOW_LOADING_MIDDLE.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
            }

            if (tick >= st.reloadEnd) {
                int ammo = stack.getOrDefault(ModComponents.AMMO, 0);
                int need = MAG_SIZE - ammo;
                int taken = player.isCreative() ? need : consumeAmmo(player, need);
                stack.set(ModComponents.AMMO, ammo + taken);
                st.reloadEnd = -1;
                player.getEntityWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ITEM_CROSSBOW_LOADING_END.value(), SoundCategory.PLAYERS, 1.0f, 1.0f);
                player.sendMessage(Text.translatable("message.rustak.ammo", ammo + taken, MAG_SIZE), true);
            }
        }
    }

    private static int countAmmo(ServerPlayerEntity player) {
        Inventory inv = player.getInventory();
        int total = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.isOf(ModItems.RIFLE_AMMO)) total += s.getCount();
        }
        return total;
    }

    private static int consumeAmmo(ServerPlayerEntity player, int max) {
        Inventory inv = player.getInventory();
        int taken = 0;
        for (int i = 0; i < inv.size() && taken < max; i++) {
            ItemStack s = inv.getStack(i);
            if (s.isOf(ModItems.RIFLE_AMMO)) {
                int n = Math.min(s.getCount(), max - taken);
                s.decrement(n);
                taken += n;
            }
        }
        return taken;
    }
}
