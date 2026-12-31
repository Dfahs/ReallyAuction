
package ru.reallyauction;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import ru.reallyauction.auction.AuctionItem;
import ru.reallyauction.auction.AuctionManager;
import ru.reallyauction.economy.EconomyHook;

import java.util.List;
import java.util.Locale;

public final class ReallyAuction extends JavaPlugin {

    private AuctionManager auctionManager;

    @Override
    public void onEnable() {
        try {
            EconomyHook economy = new EconomyHook();
            auctionManager = new AuctionManager(this, economy);
        } catch (RuntimeException exception) {
            getLogger().severe(
                    "Не удалось подключить экономику VanillaEconomy!"
            );
            exception.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        if (getCommand("ah") != null) {
            getCommand("ah").setExecutor(this);
        }

        getLogger().info("ReallyAuction включён!");
    }

    @Override
    public void onDisable() {
        if (auctionManager != null) {
            auctionManager.saveAuctions();
        }
    }

    public AuctionManager getAuctionManager() {
        return auctionManager;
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
            player.sendMessage(
                    ChatColor.GOLD + "АУКЦИОН"
            );
            player.sendMessage(
                    ChatColor.YELLOW + "/ah sell <цена>"
            );
            player.sendMessage(
                    ChatColor.YELLOW + "/ah search <название предмета>"
            );
            player.sendMessage(
                    ChatColor.YELLOW + "/ah expire"
            );
            player.sendMessage(
                    ChatColor.GRAY + "Интерфейс аукциона добавим следующим шагом."
            );
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {

            case "sell" -> {
                if (args.length < 2) {
                    player.sendMessage(
                            ChatColor.RED + "Использование: /ah sell <цена>"
                    );
                    return true;
                }

                long price;

                try {
                    price = Long.parseLong(args[1]);
                } catch (NumberFormatException exception) {
                    player.sendMessage(
                            ChatColor.RED + "Цена должна быть целым числом."
                    );
                    return true;
                }

                AuctionManager.SellResult result =
                        auctionManager.createListing(player, price);

                switch (result) {
                    case SUCCESS -> player.sendMessage(
                            ChatColor.GREEN
                                    + "Предмет выставлен на аукцион за "
                                    + price + " Крон!"
                    );

                    case EMPTY_HAND -> player.sendMessage(
                            ChatColor.RED + "Возьми предмет в основную руку."
                    );

                    case INVALID_PRICE -> player.sendMessage(
                            ChatColor.RED + "Цена должна быть больше нуля."
                    );

                    case SAVE_FAILED -> player.sendMessage(
                            ChatColor.RED
                                    + "Не удалось сохранить лот. Предмет возвращён."
                    );
                }

                return true;
            }

            case "search" -> {
                if (args.length < 2) {
                    player.sendMessage(
                            ChatColor.RED
                                    + "Использование: /ah search <название предмета>"
                    );
                    return true;
                }

                String search = String.join(
                        " ", java.util.Arrays.copyOfRange(args, 1, args.length)
                ).toLowerCase(Locale.ROOT);

                List<AuctionItem> results =
                        auctionManager.getActiveAuctions()
                                .stream()
                                .filter(auction -> {
                                    String materialName =
                                            auction.getItem().getType().name()
                                                    .replace('_', ' ')
                                                    .toLowerCase(Locale.ROOT);

                                    String displayName = "";

                                    if (auction.getItem().hasItemMeta()
                                            && auction.getItem().getItemMeta()
                                            .hasDisplayName()) {
                                        displayName =
                                                ChatColor.stripColor(
                                                        auction.getItem()
                                                                .getItemMeta()
                                                                .getDisplayName()
                                                ).toLowerCase(Locale.ROOT);
                                    }

                                    return materialName.contains(search)
                                            || displayName.contains(search);
                                })
                                .toList();

                player.sendMessage(
                        ChatColor.GOLD + "Результаты поиска: "
                                + results.size()
                );

                for (AuctionItem auction : results) {
                    player.sendMessage(
                            ChatColor.YELLOW
                                    + auction.getItem().getType().name()
                                    + ChatColor.GRAY + " — "
                                    + ChatColor.GOLD
                                    + auction.getPrice() + " Крон"
                    );
                }

                if (results.isEmpty()) {
                    player.sendMessage(
                            ChatColor.GRAY + "Подходящих предметов не найдено."
                    );
                }

                return true;
            }

            case "expire" -> {
                List<AuctionItem> expired =
                        auctionManager.getExpiredAuctions(
                                player.getUniqueId()
                        );

                player.sendMessage(
                        ChatColor.GOLD + "Твои истёкшие объявления: "
                                + expired.size()
                );

                for (AuctionItem auction : expired) {
                    player.sendMessage(
                            ChatColor.YELLOW
                                    + auction.getItem().getType().name()
                                    + ChatColor.GRAY + " — "
                                    + auction.getPrice() + " Крон"
                    );
                }

                if (expired.isEmpty()) {
                    player.sendMessage(
                            ChatColor.GRAY + "Истёкших объявлений нет."
                    );
                }

                return true;
            }

            default -> {
                player.sendMessage(
                        ChatColor.RED + "Неизвестная команда. Используй /ah"
                );
                return true;
            }
        }
    }
}
