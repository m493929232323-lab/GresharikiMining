package ru.greshariki.mining;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.Locale;
import java.util.Random;
import java.util.UUID;

public class MoneyManager {

    private final GresharikiMining plugin;
    private final Random random = new Random();

    private static Economy econ;

    public static NamespacedKey MONEY_KEY;
    public static NamespacedKey AMOUNT_KEY;
    public static NamespacedKey HOLO_KEY;

    public MoneyManager(GresharikiMining plugin) {
        this.plugin = plugin;
        MONEY_KEY = new NamespacedKey(plugin, "money");
        AMOUNT_KEY = new NamespacedKey(plugin, "amount");
        HOLO_KEY = new NamespacedKey(plugin, "hologram");
    }

    /** Подключаемся к экономике через Vault. Вызвать из onEnable(). */
    public static boolean setupEconomy(GresharikiMining plugin) {
        RegisteredServiceProvider<Economy> rsp =
                plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        econ = rsp.getProvider();
        return true;
    }

    public double getBalance(Player player) {
        if (econ == null) return 0.0;
        return econ.getBalance(player);
    }

    public void addBalance(Player player, double amount) {
        if (econ == null) {
            plugin.getLogger().warning("Экономика не подключена — монета потеряна!");
            return;
        }
        econ.depositPlayer(player, amount);
    }

    /** Случайная сумма от min до max с одним знаком после запятой. */
    public double randomAmount(double min, double max) {
        if (max < min) {
            double t = min;
            min = max;
            max = t;
        }
        double raw = min + random.nextDouble() * (max - min);
        return Math.round(raw * 10.0) / 10.0;
    }

    public static String formatMoney(double amount) {
        return String.format(Locale.US, "$%.1f", amount);
    }

    public boolean isMoney(Item item) {
        return item.getPersistentDataContainer().has(MONEY_KEY, PersistentDataType.BYTE);
    }

    public void spawnMoney(Location loc, double amount) {
        for (Entity entity : loc.getWorld().getNearbyEntities(loc, 1.5, 1.5, 1.5)) {
            if (entity instanceof Item item && isMoney(item)) {
                double existing = item.getPersistentDataContainer().get(AMOUNT_KEY, PersistentDataType.DOUBLE);
                double newTotal = Math.round((existing + amount) * 10.0) / 10.0;
                item.getPersistentDataContainer().set(AMOUNT_KEY, PersistentDataType.DOUBLE, newTotal);
                updateHologram(item, newTotal);
                return;
            }
        }

        ItemStack stack = new ItemStack(Material.GOLD_NUGGET);
        Item item = loc.getWorld().dropItem(loc, stack);
        item.getPersistentDataContainer().set(MONEY_KEY, PersistentDataType.BYTE, (byte) 1);
        item.getPersistentDataContainer().set(AMOUNT_KEY, PersistentDataType.DOUBLE, amount);
        item.setPickupDelay(20);

        TextDisplay holo = loc.getWorld().spawn(loc.clone().add(0, 0.4, 0), TextDisplay.class, d -> {
            d.setText("§e+" + formatMoney(amount));
            d.setBillboard(Display.Billboard.CENTER);
            d.setTransformation(new Transformation(
                    new Vector3f(0f, 0.4f, 0f),
                    new AxisAngle4f(),
                    new Vector3f(1f, 1f, 1f),
                    new AxisAngle4f()));
        });
        item.addPassenger(holo);
        item.getPersistentDataContainer().set(HOLO_KEY, PersistentDataType.STRING, holo.getUniqueId().toString());
    }

    private void updateHologram(Item item, double newAmount) {
        String holoId = item.getPersistentDataContainer().get(HOLO_KEY, PersistentDataType.STRING);
        if (holoId == null) return;
        for (Entity e : item.getPassengers()) {
            if (e.getUniqueId().toString().equals(holoId) && e instanceof TextDisplay td) {
                td.setText("§e+" + formatMoney(newAmount));
            }
        }
    }

    public void removeHologram(Item item) {
        String holoId = item.getPersistentDataContainer().get(HOLO_KEY, PersistentDataType.STRING);
        if (holoId == null) return;
        try {
            Entity holo = Bukkit.getEntity(UUID.fromString(holoId));
            if (holo != null) holo.remove();
        } catch (IllegalArgumentException ignored) {}
    }
}
