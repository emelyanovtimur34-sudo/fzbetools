package com.fzbe.item;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import com.tacz.guns.util.AttachmentDataUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

public final class AutoAmmoConverter {
    private static final int MAIN_INVENTORY_SIZE = 36;
    private static final double MIN_AMMO_ID_SIMILARITY = 0.85;

    private AutoAmmoConverter() {
    }

    public static boolean needsConversion(ItemStack gun, Inventory inventory) {
        ReloadInfo reloadInfo = getReloadInfo(gun);
        if (reloadInfo == null || reloadInfo.neededAmmo <= 0) {
            return false;
        }

        int nativeAmmo = 0;
        for (int slot = 0; slot < MAIN_INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            IAmmo ammo = IAmmo.getIAmmoOrNull(stack);
            if (ammo != null && reloadInfo.ammoId.equals(ammo.getAmmoId(stack))) {
                nativeAmmo += stack.getCount();
                if (nativeAmmo >= reloadInfo.neededAmmo) {
                    return false;
                }
            }
        }

        return hasMatchingForeignAmmo(inventory, reloadInfo.ammoId);
    }

    public static ResourceLocation convertForReload(ServerPlayer player) {
        ItemStack gun = player.getMainHandItem();
        ReloadInfo reloadInfo = getReloadInfo(gun);
        if (reloadInfo == null || reloadInfo.neededAmmo <= 0) {
            return null;
        }

        Inventory inventory = player.getInventory();
        int nativeAmmo = countNativeAmmo(inventory, reloadInfo.ammoId);
        int amountToConvert = reloadInfo.neededAmmo - nativeAmmo;
        if (amountToConvert <= 0) {
            return null;
        }

        for (int slot = 0; slot < MAIN_INVENTORY_SIZE && amountToConvert > 0; slot++) {
            ItemStack source = inventory.getItem(slot);
            IAmmo sourceAmmo = IAmmo.getIAmmoOrNull(source);
            if (sourceAmmo == null) {
                continue;
            }

            ResourceLocation sourceId = sourceAmmo.getAmmoId(source);
            if (!isMatchingForeignAmmo(sourceId, reloadInfo.ammoId)) {
                continue;
            }

            int convertedCount = Math.min(source.getCount(), amountToConvert);
            ItemStack converted = source.copy();
            converted.setCount(convertedCount);
            sourceAmmo.setAmmoId(converted, reloadInfo.ammoId);

            ItemStack remainder = source.copy();
            remainder.shrink(convertedCount);
            if (!replaceWithConvertedAmmo(inventory, slot, converted, remainder)) {
                continue;
            }
            amountToConvert -= convertedCount;
        }

        if (amountToConvert == reloadInfo.neededAmmo - nativeAmmo) {
            return null;
        }

        inventory.setChanged();
        player.containerMenu.broadcastChanges();
        return reloadInfo.gunId;
    }

    private static ReloadInfo getReloadInfo(ItemStack gun) {
        if (!(gun.getItem() instanceof AbstractGunItem gunItem) || gunItem.useInventoryAmmo(gun)
            || gunItem.useDummyAmmo(gun)) {
            return null;
        }

        IGun iGun = IGun.getIGunOrNull(gun);
        if (iGun == null) {
            return null;
        }

        ResourceLocation gunId = iGun.getGunId(gun);
        CommonGunIndex gunIndex = TimelessAPI.getCommonGunIndex(gunId).orElse(null);
        if (gunIndex == null || gunIndex.getGunData().getReloadData().isInfinite()
            || gunIndex.getGunData().getReloadData().getType() != FeedType.MAGAZINE) {
            return null;
        }

        ResourceLocation ammoId = gunIndex.getGunData().getAmmoId();
        if (ammoId == null || TimelessAPI.getCommonAmmoIndex(ammoId).isEmpty()) {
            return null;
        }

        int maxAmmo = AttachmentDataUtils.getAmmoCountWithAttachment(gun, gunIndex.getGunData());
        int neededAmmo = Math.max(0, maxAmmo - gunItem.getCurrentAmmoCount(gun));
        return new ReloadInfo(gunId, ammoId, neededAmmo);
    }

    private static int countNativeAmmo(Inventory inventory, ResourceLocation ammoId) {
        int count = 0;
        for (int slot = 0; slot < MAIN_INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            IAmmo ammo = IAmmo.getIAmmoOrNull(stack);
            if (ammo != null && ammoId.equals(ammo.getAmmoId(stack))) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static boolean hasMatchingForeignAmmo(Inventory inventory, ResourceLocation targetAmmoId) {
        for (int slot = 0; slot < MAIN_INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            IAmmo ammo = IAmmo.getIAmmoOrNull(stack);
            if (ammo == null) {
                continue;
            }

            ResourceLocation sourceId = ammo.getAmmoId(stack);
            if (isMatchingForeignAmmo(sourceId, targetAmmoId)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isMatchingForeignAmmo(ResourceLocation sourceId, ResourceLocation targetAmmoId) {
        return sourceId != null
            && !sourceId.getNamespace().equals(targetAmmoId.getNamespace())
            && areAmmoIdsSimilar(sourceId.getPath(), targetAmmoId.getPath())
            && TimelessAPI.getCommonAmmoIndex(sourceId).isPresent();
    }

    private static boolean areAmmoIdsSimilar(String sourcePath, String targetPath) {
        String source = normalizeAmmoPath(sourcePath);
        String target = normalizeAmmoPath(targetPath);
        if (hasSameDigits(source, target) && similarity(source, target) >= MIN_AMMO_ID_SIMILARITY) {
            return true;
        }

        String sourceWithoutIndex = removeNumericSuffix(sourcePath);
        String targetWithoutIndex = removeNumericSuffix(targetPath);
        return (sourceWithoutIndex != null
                && hasSameDigits(normalizeAmmoPath(sourceWithoutIndex), target)
                && similarity(normalizeAmmoPath(sourceWithoutIndex), target) >= MIN_AMMO_ID_SIMILARITY)
            || (targetWithoutIndex != null
                && hasSameDigits(source, normalizeAmmoPath(targetWithoutIndex))
                && similarity(source, normalizeAmmoPath(targetWithoutIndex)) >= MIN_AMMO_ID_SIMILARITY)
            || (sourceWithoutIndex != null && targetWithoutIndex != null
                && hasSameDigits(normalizeAmmoPath(sourceWithoutIndex), normalizeAmmoPath(targetWithoutIndex))
                && similarity(normalizeAmmoPath(sourceWithoutIndex), normalizeAmmoPath(targetWithoutIndex))
                    >= MIN_AMMO_ID_SIMILARITY);
    }

    private static String normalizeAmmoPath(String path) {
        return path.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static String removeNumericSuffix(String path) {
        String[] parts = path.toLowerCase(Locale.ROOT).split("[._-]");
        if (parts.length < 2 || !parts[parts.length - 1].matches("\\d+")) {
            return null;
        }

        StringBuilder base = new StringBuilder();
        for (int i = 0; i < parts.length - 1; i++) {
            if (i > 0) {
                base.append('_');
            }
            base.append(parts[i]);
        }
        return base.toString();
    }

    private static boolean hasSameDigits(String first, String second) {
        return first.replaceAll("[^0-9]", "").equals(second.replaceAll("[^0-9]", ""));
    }

    private static double similarity(String first, String second) {
        if (first.isEmpty() || second.isEmpty()) {
            return 0;
        }

        int[] previous = new int[second.length() + 1];
        for (int j = 0; j <= second.length(); j++) {
            previous[j] = j;
        }

        for (int i = 1; i <= first.length(); i++) {
            int[] current = new int[second.length() + 1];
            current[0] = i;
            for (int j = 1; j <= second.length(); j++) {
                int substitutionCost = first.charAt(i - 1) == second.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(
                    Math.min(current[j - 1] + 1, previous[j] + 1),
                    previous[j - 1] + substitutionCost
                );
            }
            previous = current;
        }

        int maxLength = Math.max(first.length(), second.length());
        return 1.0 - (double) previous[second.length()] / maxLength;
    }

    private static boolean replaceWithConvertedAmmo(Inventory inventory, int sourceSlot,
                                                    ItemStack converted, ItemStack remainder) {
        ItemStack[] planned = new ItemStack[MAIN_INVENTORY_SIZE];
        for (int slot = 0; slot < MAIN_INVENTORY_SIZE; slot++) {
            planned[slot] = slot == sourceSlot ? ItemStack.EMPTY : inventory.getItem(slot).copy();
        }

        if (!insertIntoInventory(planned, converted) || (!remainder.isEmpty() && !insertIntoInventory(planned, remainder))) {
            return false;
        }

        for (int slot = 0; slot < MAIN_INVENTORY_SIZE; slot++) {
            inventory.setItem(slot, planned[slot]);
        }
        return true;
    }

    private static boolean insertIntoInventory(ItemStack[] inventory, ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (ItemStack existing : inventory) {
            if (remaining.isEmpty()) {
                return true;
            }
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, remaining)) {
                continue;
            }
            int moved = Math.min(existing.getMaxStackSize() - existing.getCount(), remaining.getCount());
            if (moved > 0) {
                existing.grow(moved);
                remaining.shrink(moved);
            }
        }

        for (int slot = 0; slot < inventory.length && !remaining.isEmpty(); slot++) {
            if (!inventory[slot].isEmpty()) {
                continue;
            }
            int moved = Math.min(remaining.getMaxStackSize(), remaining.getCount());
            inventory[slot] = remaining.copy();
            inventory[slot].setCount(moved);
            remaining.shrink(moved);
        }
        return remaining.isEmpty();
    }

    private static final class ReloadInfo {
        private final ResourceLocation gunId;
        private final ResourceLocation ammoId;
        private final int neededAmmo;

        private ReloadInfo(ResourceLocation gunId, ResourceLocation ammoId, int neededAmmo) {
            this.gunId = gunId;
            this.ammoId = ammoId;
            this.neededAmmo = neededAmmo;
        }
    }
}
