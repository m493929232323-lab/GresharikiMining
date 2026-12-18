package ru.greshariki.mining;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class MoneyManager {

    private final GresharikiMining plugin;
    private final Random random = new Random();
    private final Map<UUID, Double> balances = new HashMap<>();
    private final File balancesFile;

    public static final NamespacedKey MONEY_KEY;
    public static final NamespacedKey AMOUNT_KEY;
    public static final NamespacedKey HOLO_KEY;

    public MoneyManager(GresharikiMining plugin) {
        this.plugin = plugin;
        this.balancesFile = new File(plugin.getDataFolder(), "balances.yml");
        MONEY_KEY = new NamespacedKey(plugin, "money");
        AMOUNT_KEY = new NamespacedKey(plugin, "amount");
        HOLO_KEY = new NamespacedKey(plugin, "hologram");
    }

    public void load() {
        if (!balancesFile.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(balancesFile);
        for (String key : cfg.getKeys(false)) {
            try {
                balances.put(UUID.fromString(key), cfg.getDouble(key));
            } catch (IllegalArgumentException ignored) {}
        }
    }

    public void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (Map.Entry<UUID, Double> e : balances.entrySet()) {
            cfg.set(e.getKey().toString(), e.getValue());
        }
        try {
            cfg.save(balancesFile);
        } catch (Exception ex) {
            plugin.getLogger().severe("Не удалось сохранить balances.yml: " + ex.getMessage());
        }
    }

    public double getBalance(Player player) {
        return balances.getOrDefault(player.getUniqueId(), 0.0);
    }

    public void addBalance(Player player, double amount) {
        balances.merge(player.getUniqueId(), amount, Double::sum);
        save();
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
        item.setPickupDelay(32767);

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
