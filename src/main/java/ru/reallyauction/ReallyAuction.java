
package ru.reallyauction;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class ReallyAuction extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("ReallyAuction успешно запущен!");

        if (getCommand("ah") != null) {
            getCommand("ah").setExecutor(this);
        }
    }

    @Override
    public void onDisable() {
        getLogger().info("ReallyAuction выключен!");
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Эту команду может использовать только игрок.");
            return true;
        }

        if (args.length == 0) {
            player.sendMessage("§6§lАУКЦИОН");
            player.sendMessage("§e/ah §7- открыть аукцион");
            player.sendMessage("§e/ah sell <цена> §7- выставить предмет");
            player.sendMessage("§e/ah search <название> §7- поиск предмета");
            player.sendMessage("§e/ah expire §7- истёкшие объявления");
            return true;
        }

        switch (args[0].toLowerCase()) {

            case "sell" -> {
                if (args.length < 2) {
                    player.sendMessage("§cИспользование: /ah sell <цена>");
                    return true;
                }

                try {
                    long price = Long.parseLong(args[1]);

                    if (price <= 0) {
                        player.sendMessage("§cЦена должна быть больше нуля.");
                        return true;
                    }

                    if (player.getInventory().getItemInMainHand().getType().isAir()) {
                        player.sendMessage("§cВозьми предмет в руку.");
                        return true;
                    }

                    player.sendMessage("§eВыставление предметов будет добавлено следующим этапом.");
                } catch (NumberFormatException exception) {
                    player.sendMessage("§cУкажи правильную цену.");
                }
                return true;
            }

            case "search" -> {
                if (args.length < 2) {
                    player.sendMessage("§cИспользование: /ah search <название>");
                    return true;
                }

                String search = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
                player.sendMessage("§eПоиск предмета: §f" + search);
                player.sendMessage("§7Система поиска будет добавлена следующим этапом.");
                return true;
            }

            case "expire" -> {
                player.sendMessage("§eИстёкшие объявления будут добавлены следующим этапом.");
                return true;
            }

            default -> {
                player.sendMessage("§cНеизвестная команда. Используй /ah");
                return true;
            }
        }
    }
}
