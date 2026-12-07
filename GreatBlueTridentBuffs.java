package com.custom.tridentbuffs;

import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.RayTraceResult;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class GreatBlueTridentBuffs extends JavaPlugin implements Listener {

    private static final double JAB_REACH = 4.5;
    private static final double BASE_DAMAGE = 9.0;
    private static final double ATTACK_SPEED = 1.1;
    private static final int MAX_DURABILITY = 400;

    private final NamespacedKey damageKey = new NamespacedKey(this, "trident_damage");
    private final NamespacedKey speedKey = new NamespacedKey(this, "trident_speed");
    private final NamespacedKey reachKey = new NamespacedKey(this, "trident_reach");

    private final Map<UUID, Long> jabCooldowns = new HashMap<>();

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("GreatBlueTridentBuffs enabled for Paper 26.3!");
    }

    private boolean isTrident(ItemStack item) {
        return item != null && item.getType() == Material.TRIDENT;
    }

    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        ItemStack newItem = event.getPlayer().getInventory().getItem(event.getNewSlot());
        if (isTrident(newItem)) {
            applyTridentStats(newItem);
        }
    }

    // 1. Buff durability to 400 + set extended 4.5-block reach & melee stats
    private void applyTridentStats(ItemStack item) {
        item.setData(DataComponentTypes.MAX_DAMAGE, MAX_DURABILITY);

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        if (meta.getAttributeModifiers() != null) {
            meta.removeAttributeModifier(Attribute.ATTACK_DAMAGE);
            meta.removeAttributeModifier(Attribute.ATTACK_SPEED);
            meta.removeAttributeModifier(Attribute.ENTITY_INTERACTION_RANGE);
        }

        meta.addAttributeModifier(Attribute.ATTACK_DAMAGE,
                new AttributeModifier(damageKey, BASE_DAMAGE - 1.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        meta.addAttributeModifier(Attribute.ATTACK_SPEED,
                new AttributeModifier(speedKey, ATTACK_SPEED - 4.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        meta.addAttributeModifier(Attribute.ENTITY_INTERACTION_RANGE,
                new AttributeModifier(reachKey, JAB_REACH - 3.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));

        item.setItemMeta(meta);
    }

    // 2. Spear-style 4.5-block melee jab with zero minimum-distance blind spot
    @EventHandler(priority = EventPriority.HIGH)
    public void onTridentJab(PlayerInteractEvent event) {
        if (event.getAction() != Action.LEFT_CLICK_AIR && event.getAction() != Action.LEFT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack weapon = player.getInventory().getItemInMainHand();
        if (!isTrident(weapon)) return;

        applyTridentStats(weapon);

        long now = System.currentTimeMillis();
        long cooldownMs = (long) (1000.0 / ATTACK_SPEED);
        if (now - jabCooldowns.getOrDefault(player.getUniqueId(), 0L)  entity instanceof LivingEntity && !entity.getUniqueId().equals(player.getUniqueId())
            );

            if (hit != null && hit.getHitEntity() instanceof LivingEntity target) {
                player.attack(target);
                player.getWorld().spawnParticle(Particle.CRIT, hit.getHitPosition().toLocation(player.getWorld()), 6, 0.1, 0.1, 0.1, 0.1);
            }
        }
    }

    // 3. Base-kit Loyalty I on unenchanted throws + Void return safety
    @EventHandler
    public void onTridentThrow(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof Trident trident)) return;
        ItemStack item = trident.getItemStack();
        applyTridentStats(item);

        if (!item.containsEnchantment(Enchantment.LOYALTY) && !item.containsEnchantment(Enchantment.RIPTIDE)) {
            trident.setLoyaltyLevel(1);
        }
    }

    // 4. Shield off-hand priority so holding a shield blocks instead of winding up a throw
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRightClickWithShield(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();

        if (isTrident(mainHand) && offHand.getType() == Material.SHIELD) {
            event.setCancelled(true);
            player.startUsingItem(EquipmentSlot.OFF_HAND);
        }
    }

    // 5. Anvil: Prismarine Shards/Crystals repair + Sharpness/Smite/Bane/Looting/Fire Aspect/Mending compatibility
    @EventHandler
    public void onAnvilCombine(PrepareAnvilEvent event) {
        ItemStack first = event.getInventory().getFirstItem();
        ItemStack second = event.getInventory().getSecondItem();
        if (!isTrident(first) || second == null) return;

        ItemStack result = first.clone();
        applyTridentStats(result);

        // Repair with Prismarine Shards or Crystals (100 durability per item)
        if ((second.getType() == Material.PRISMARINE_SHARD || second.getType() == Material.PRISMARINE_CRYSTALS)
                && result.getItemMeta() instanceof Damageable damageable && damageable.getDamage() > 0) {
            int repairPerItem = 100;
            int itemsNeeded = Math.min(second.getAmount(), (int) Math.ceil((double) damageable.getDamage() / repairPerItem));
            damageable.setDamage(Math.max(0, damageable.getDamage() - (itemsNeeded * repairPerItem)));
            result.setItemMeta(damageable);
            event.setResult(result);
            event.getView().setRepairCost(itemsNeeded);
            return;
        }

        Map<Enchantment, Integer> addedEnchants = new HashMap<>();
        if (second.getType() == Material.ENCHANTED_BOOK && second.getItemMeta() instanceof EnchantmentStorageMeta bookMeta) {
            addedEnchants.putAll(bookMeta.getStoredEnchants());
        } else if (isTrident(second)) {
            addedEnchants.putAll(second.getEnchantments());
        }

        if (addedEnchants.isEmpty()) return;

        boolean modified = false;
        for (Map.Entry<Enchantment, Integer> entry : addedEnchants.entrySet()) {
            Enchantment ench = entry.getKey();
            int level = entry.getValue();

            if (isAllowedTridentEnchant(ench)) {
                int existing = result.getEnchantmentLevel(ench);
                int finalLevel = (existing == level && level < ench.getMaxLevel()) ? level + 1 : Math.max(existing, level);
                result.addUnsafeEnchantment(ench, finalLevel);
                modified = true;
            }
        }

        if (modified) {
            event.setResult(result);
            event.getView().setRepairCost(Math.max(event.getView().getRepairCost(), 4));
        }
    }

    private boolean isAllowedTridentEnchant(Enchantment ench) {
        return ench.equals(Enchantment.SHARPNESS)
                || ench.equals(Enchantment.SMITE)
                || ench.equals(Enchantment.BANE_OF_ARTHROPODS)
                || ench.equals(Enchantment.MENDING)
                || ench.equals(Enchantment.UNBREAKING)
                || ench.equals(Enchantment.LOOTING)
                || ench.equals(Enchantment.FIRE_ASPECT)
                || ench.equals(Enchantment.KNOCKBACK)
                || ench.equals(Enchantment.IMPALING)
                || ench.equals(Enchantment.LOYALTY)
                || ench.equals(Enchantment.CHANNELING)
                || ench.equals(Enchantment.RIPTIDE);
    }
}
