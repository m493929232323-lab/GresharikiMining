package ru.greshariki.mining;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class GresharikiMining extends JavaPlugin {

    private MoneyManager moneyManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        moneyManager = new MoneyManager(this);

        if (!MoneyManager.setupEconomy(this)) {
            getLogger().warning("Vault или экономика не найдены — монеты не будут начисляться!");
        }

        getServer().getPluginManager().registerEvents(new OreListener(this, moneyManager), this);
        getLogger().info("GresharikiMining включен! Деньги за руду работают.");
    }

    @Override
    public void onDisable() {
        getLogger().info("GresharikiMining выключен.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("money")) {
            if (sender instanceof Player player) {
                player.sendMessage("§6Твой баланс: §e" + MoneyManager.formatMoney(moneyManager.getBalance(player)));
            } else {
                sender.sendMessage("Команда только для игроков.");
            }
            return true;
        }
        return false;
    }
}
