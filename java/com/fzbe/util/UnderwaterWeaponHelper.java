/*
package com.fzbe.util;

import com.fzbe.FzbeMod;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.entity.EntityKineticBullet;
import java.util.ArrayList;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FzbeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class UnderwaterWeaponHelper {
    public static final ResourceLocation APS_GUN_ID = new ResourceLocation("fzbe", "aps");
    public static final WeaponProfile APS_PROFILE = new WeaponProfile(1.15F, 1.10F);

    private static final Map<ResourceLocation, WeaponProfile> PROFILES = new ConcurrentHashMap<>();
    private static final Map<EntityKineticBullet, Boolean> ACTIVE_BULLETS = new WeakHashMap<>();

    static {
        PROFILES.put(APS_GUN_ID, APS_PROFILE);
    }

    private UnderwaterWeaponHelper() {
    }

    public static void registerProfile(ResourceLocation gunId, WeaponProfile profile) {
        PROFILES.put(
                Objects.requireNonNull(gunId, "gunId"),
                Objects.requireNonNull(profile, "profile")
        );
    }

    @SubscribeEvent
    public static void onBulletJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof EntityKineticBullet bullet
                && PROFILES.containsKey(bullet.getGunId())) {
            synchronized (ACTIVE_BULLETS) {
                ACTIVE_BULLETS.put(bullet, Boolean.FALSE);
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        ArrayList<EntityKineticBullet> bullets;
        synchronized (ACTIVE_BULLETS) {
            bullets = new ArrayList<>(ACTIVE_BULLETS.keySet());
        }

        for (EntityKineticBullet bullet : bullets) {
            if (bullet.isRemoved()) {
                synchronized (ACTIVE_BULLETS) {
                    ACTIVE_BULLETS.remove(bullet);
                }
                continue;
            }

            if (bullet.level() != event.level) {
                continue;
            }

            WeaponProfile profile = PROFILES.get(bullet.getGunId());
            if (profile == null) {
                continue;
            }

            boolean inWater = bullet.isInWater();
            boolean enteringWater;
            synchronized (ACTIVE_BULLETS) {
                enteringWater = inWater && !ACTIVE_BULLETS.getOrDefault(bullet, false);
                ACTIVE_BULLETS.put(bullet, inWater);
            }

            if (enteringWater) {
                Vec3 motion = bullet.getDeltaMovement();
                bullet.setDeltaMovement(motion.scale(profile.underwaterVelocityMultiplier()));
            }
        }
    }

    @SubscribeEvent
    public static void onBulletHit(EntityHurtByGunEvent.Pre event) {
        if (!(event.getBullet() instanceof EntityKineticBullet bullet) || !bullet.isInWater()) {
            return;
        }

        WeaponProfile profile = PROFILES.get(event.getGunId());
        if (profile != null) {
            event.setBaseAmount(event.getBaseAmount() * profile.underwaterDamageMultiplier());
        }
    }

    public record WeaponProfile(
            float underwaterVelocityMultiplier,
            float underwaterDamageMultiplier
    ) {
        public WeaponProfile {
            validateMultiplier("underwaterVelocityMultiplier", underwaterVelocityMultiplier);
            validateMultiplier("underwaterDamageMultiplier", underwaterDamageMultiplier);
        }

        private static void validateMultiplier(String name, float value) {
            if (!Float.isFinite(value) || value < 0.0F) {
                throw new IllegalArgumentException(name + " must be finite and non-negative");
            }
        }
    }
}
*/
