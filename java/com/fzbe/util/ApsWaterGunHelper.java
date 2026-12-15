package com.fzbe.util;

import com.fzbe.FzbeMod;
import com.tacz.guns.api.GunProperties;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.pojo.data.gun.ExtraDamage;
import com.tacz.guns.resource.pojo.data.gun.InaccuracyType;
import java.util.EnumMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FzbeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ApsWaterGunHelper {
    public static final ResourceLocation APS_GUN_ID = new ResourceLocation("fzbe", "aps");
    public static final WeaponProfile APS_PROFILE = new WeaponProfile(
            StatModifiers.NEUTRAL,
            new StatModifiers(1.15F, 1.10F, 0.80F, 1.20F)
    );

    private static final Map<ResourceLocation, WeaponProfile> PROFILES = new ConcurrentHashMap<>();
    private static final Map<AttachmentCacheProperty, BaseStats> BASE_STATS = new WeakHashMap<>();

    static {
        PROFILES.put(APS_GUN_ID, APS_PROFILE);
    }

    private ApsWaterGunHelper() {
    }

    public static void registerProfile(ResourceLocation gunId, WeaponProfile profile) {
        PROFILES.put(
                Objects.requireNonNull(gunId, "gunId"),
                Objects.requireNonNull(profile, "profile")
        );
    }

    @SubscribeEvent
    public static void onGunShoot(GunShootEvent event) {
        if (!(event.getGunItemStack().getItem() instanceof IGun gun)) {
            return;
        }

        WeaponProfile profile = PROFILES.get(gun.getGunId(event.getGunItemStack()));
        if (profile == null) {
            return;
        }

        AttachmentCacheProperty cache =
                IGunOperator.fromLivingEntity(event.getShooter()).getCacheProperty();
        if (cache == null) {
            return;
        }

        BaseStats baseStats;
        synchronized (BASE_STATS) {
            baseStats = BASE_STATS.computeIfAbsent(cache, BaseStats::capture);
        }

        StatModifiers modifiers = event.getShooter().isInWater()
                ? profile.water()
                : profile.land();
        apply(cache, baseStats, modifiers);
    }

    private static void apply(
            AttachmentCacheProperty cache,
            BaseStats baseStats,
            StatModifiers modifiers
    ) {
        cache.setCache(
                GunProperties.AMMO_SPEED,
                baseStats.ammoSpeed() * modifiers.velocityMultiplier()
        );
        cache.setCache(
                GunProperties.EFFECTIVE_RANGE,
                baseStats.range() * modifiers.rangeMultiplier()
        );

        Map<InaccuracyType, Float> inaccuracy = new EnumMap<>(InaccuracyType.class);
        baseStats.inaccuracy().forEach((type, value) ->
                inaccuracy.put(type, value * modifiers.spreadMultiplier()));
        cache.setCache(GunProperties.INACCURACY, inaccuracy);

        LinkedList<ExtraDamage.DistanceDamagePair> damage = new LinkedList<>();
        for (ExtraDamage.DistanceDamagePair pair : baseStats.damage()) {
            damage.add(new ExtraDamage.DistanceDamagePair(
                    pair.getDistance(),
                    pair.getDamage() * modifiers.damageMultiplier()
            ));
        }
        cache.setCache(GunProperties.DAMAGE, damage);
    }

    private record BaseStats(
            float ammoSpeed,
            float range,
            Map<InaccuracyType, Float> inaccuracy,
            LinkedList<ExtraDamage.DistanceDamagePair> damage
    ) {
        private static BaseStats capture(AttachmentCacheProperty cache) {
            Map<InaccuracyType, Float> inaccuracy = new EnumMap<>(InaccuracyType.class);
            inaccuracy.putAll(cache.getCache(GunProperties.INACCURACY));

            LinkedList<ExtraDamage.DistanceDamagePair> damage = new LinkedList<>();
            for (ExtraDamage.DistanceDamagePair pair : cache.<LinkedList<ExtraDamage.DistanceDamagePair>>getCache(GunProperties.DAMAGE)) {
                damage.add(new ExtraDamage.DistanceDamagePair(pair.getDistance(), pair.getDamage()));
            }

            return new BaseStats(
                    cache.getCache(GunProperties.AMMO_SPEED),
                    cache.getCache(GunProperties.EFFECTIVE_RANGE),
                    inaccuracy,
                    damage
            );
        }
    }

    public record WeaponProfile(StatModifiers land, StatModifiers water) {
        public WeaponProfile {
            Objects.requireNonNull(land, "land");
            Objects.requireNonNull(water, "water");
        }
    }

    public record StatModifiers(
            float velocityMultiplier,
            float damageMultiplier,
            float spreadMultiplier,
            float rangeMultiplier
    ) {
        public static final StatModifiers NEUTRAL = new StatModifiers(1.0F, 1.0F, 1.0F, 1.0F);

        public StatModifiers {
            validateMultiplier("velocityMultiplier", velocityMultiplier);
            validateMultiplier("damageMultiplier", damageMultiplier);
            validateMultiplier("spreadMultiplier", spreadMultiplier);
            validateMultiplier("rangeMultiplier", rangeMultiplier);
        }

        private static void validateMultiplier(String name, float value) {
            if (!Float.isFinite(value) || value < 0.0F) {
                throw new IllegalArgumentException(name + " must be finite and non-negative");
            }
        }
    }
}
