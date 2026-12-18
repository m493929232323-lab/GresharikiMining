package ru.greshariki.mining;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.concurrent.ThreadLocalRandom;

public class OreListener implements Listener {

    private final GresharikiMining plugin;
    private final MoneyManager moneyManager;

    public OreListener(GresharikiMining plugin, MoneyManager moneyManager) {
        this.plugin = plugin;
        this.moneyManager = moneyManager;
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (!event.isDropItems()) return;

        Block block = event.getBlock();
        ConfigurationSection section = plugin.getConfig()
                .getConfigurationSection("ores." + block.getType().name());
        if (section == null) return;

        double chance = plugin.getConfig().getDouble("chance", 100.0);
        if (ThreadLocalRandom.current().nextDouble(100.0) >= chance) return;

        double min = section.getDouble("min", 1.0);
        double max = section.getDouble("max", min);
        double amount = moneyManager.randomAmount(min, max);

        Location loc = block.getLocation().add(0.5, 0.5, 0.5);
        moneyManager.spawnMoney(loc, amount);
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Item item = event.getItem();
        if (!moneyManager.isMoney(item)) return;

        double amount = item.getPersistentDataContainer()
                .getOrDefault(MoneyManager.AMOUNT_KEY, PersistentDataType.DOUBLE, 0.0);
        if (amount > 0) {
            moneyManager.addBalance(player, amount);
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.5f);
            player.sendMessage("§a+" + MoneyManager.formatMoney(amount));
        }
        moneyManager.removeHologram(item);
        event.setCancelled(true);
        item.remove();
    }

    @EventHandler
    public void onDespawn(ItemDespawnEvent event) {
        Item item = event.getEntity();
        if (moneyManager.isMoney(item)) {
            moneyManager.removeHologram(item);
        }
    }
}
