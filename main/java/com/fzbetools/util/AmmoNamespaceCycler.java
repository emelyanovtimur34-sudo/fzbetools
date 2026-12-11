package com.fzbetools.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAmmo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** Finds ammunition variants by an explicit caliber alias and bullet-type database. */
public final class AmmoNamespaceCycler {
    private AmmoNamespaceCycler() {}

    public static List<ResourceLocation> findVariants(ResourceLocation currentAmmoId) {
        AmmoConfigManager.Match sourceMatch = AmmoConfigManager.recognize(currentAmmoId);
        if (sourceMatch == null) return Collections.emptyList();

        List<ResourceLocation> variants = new ArrayList<>();
        var ammoEntries = TimelessAPI.getAllCommonAmmoIndex();
        if (ammoEntries != null) {
            for (var entry : ammoEntries) {
                ResourceLocation candidate = entry.getKey();
                AmmoConfigManager.Match candidateMatch = AmmoConfigManager.recognize(candidate);
                if (candidateMatch != null
                        && sourceMatch.caliberId().equals(candidateMatch.caliberId())
                        && sourceMatch.bulletType().equals(candidateMatch.bulletType())) {
                    variants.add(candidate);
                }
            }
        }
        variants.sort(Comparator
                .comparing((ResourceLocation id) -> !id.equals(currentAmmoId))
                .thenComparing(ResourceLocation::getNamespace)
                .thenComparing(ResourceLocation::getPath));
        return variants;
    }

    public static boolean areCompatible(ResourceLocation sourceId, ResourceLocation targetId) {
        if (sourceId == null || targetId == null) return false;
        AmmoConfigManager.Match source = AmmoConfigManager.recognize(sourceId);
        AmmoConfigManager.Match target = AmmoConfigManager.recognize(targetId);
        if (source == null || target == null) return false;
        if (!source.caliberId().equals(target.caliberId()) || !source.bulletType().equals(target.bulletType())) return false;
        var index = TimelessAPI.getAllCommonAmmoIndex();
        if (index == null) return false;
        for (var entry : index) {
            if (targetId.equals(entry.getKey())) return true;
        }
        return false;
    }

    public static ResourceLocation getNextVariant(ResourceLocation currentAmmoId) {
        List<ResourceLocation> variants = findVariants(currentAmmoId);
        if (variants.size() <= 1) return null;
        int currentIndex = variants.indexOf(currentAmmoId);
        if (currentIndex == -1) return variants.get(0);
        return variants.get((currentIndex + 1) % variants.size());
    }

    public static boolean isAmmo(ItemStack stack) {
        return stack.getItem() instanceof IAmmo;
    }

    public static ResourceLocation getAmmoId(ItemStack stack) {
        if (stack.getItem() instanceof IAmmo ammo) return ammo.getAmmoId(stack);
        return null;
    }
}
