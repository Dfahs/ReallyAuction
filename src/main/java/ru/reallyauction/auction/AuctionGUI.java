
package ru.reallyauction.auction;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class AuctionGUI {

    private static final String TITLE =
            ChatColor.GOLD + "АУКЦИОН";

    private final AuctionManager manager;
    private final NamespacedKey auctionIdKey;

    public AuctionGUI(
            JavaPlugin plugin,
            AuctionManager manager
    ) {
        this.manager = manager;
        this.auctionIdKey = new NamespacedKey(
                plugin,
                "auction_id"
        );
    }

    public void open(Player player) {
        Inventory inventory = Bukkit.createInventory(
                null,
                54,
                TITLE
        );

        ItemStack border = createItem(
                Material.ORANGE_STAINED_GLASS_PANE,
                " ",
                List.of()
        );

        for (int slot = 0; slot < 54; slot++) {
            if (slot < 9 || slot >= 45
                    || slot % 9 == 0 || slot % 9 == 8) {
                inventory.setItem(slot, border);
            }
        }

        inventory.setItem(4, createItem(
                Material.GOLD_INGOT,
                ChatColor.GOLD + "АУКЦИОН",
                List.of(
                        ChatColor.GRAY + "Покупай и продавай предметы",
                        ChatColor.YELLOW + "Торговля за Кроны"
                )
        ));

        inventory.setItem(45, createItem(
                Material.COMPASS,
                ChatColor.YELLOW + "Выбрать категорию",
                List.of(
                        ChatColor.GRAY
                                + "Сейчас выбрана: Все Предметы"
                )
        ));

        inventory.setItem(47, createItem(
                Material.CLOCK,
                ChatColor.YELLOW + "Сортировка",
                List.of(
                        ChatColor.GRAY
                                + "Нажмите, чтобы изменить сортировку",
                        ChatColor.YELLOW + "Сначала новые"
                )
        ));

        inventory.setItem(49, createItem(
                Material.EMERALD,
                ChatColor.GREEN + "Обновить Аукцион",
                List.of(
                        ChatColor.GRAY
                                + "Нажмите, чтобы обновить список товара"
                )
        ));

        inventory.setItem(53, createItem(
                Material.ARROW,
                ChatColor.YELLOW + "Следующая страница",
                List.of()
        ));

        List<AuctionItem> auctions =
                manager.getActiveAuctions();

        int slot = 10;

        for (AuctionItem auction : auctions) {
            if (slot >= 44) {
                break;
            }

            if (slot % 9 == 8) {
                slot += 2;
            }

            ItemStack item = auction.getItem();
            ItemMeta meta = item.getItemMeta();

            if (meta != null) {
                List<String> lore = new ArrayList<>();

                String sellerName = Bukkit
                        .getOfflinePlayer(auction.getSeller())
                        .getName();

                if (sellerName == null) {
                    sellerName = "Неизвестен";
                }

                lore.add(
                        ChatColor.GRAY + "Продавец: "
                                + sellerName
                );

                lore.add(
                        ChatColor.GOLD + "Цена: "
                                + auction.getPrice() + " Крон"
                );

                long remaining = Math.max(
                        0,
                        auction.getExpiresAt()
                                - System.currentTimeMillis()
                );

                long hours = remaining / 3600000;

                lore.add(
                        ChatColor.GRAY + "Истекает через: "
                                + hours + " ч."
                );

                lore.add("");
                lore.add(
                        ChatColor.YELLOW + "Нажмите, чтобы купить"
                );

                meta.setLore(lore);

                meta.getPersistentDataContainer().set(
                        auctionIdKey,
                        PersistentDataType.STRING,
                        auction.getId().toString()
                );

                item.setItemMeta(meta);
            }

            inventory.setItem(slot, item);
            slot++;
        }

        player.openInventory(inventory);
    }

    public String getAuctionId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }

        return item.getItemMeta()
                .getPersistentDataContainer()
                .get(
                        auctionIdKey,
                        PersistentDataType.STRING
                );
    }

    public boolean isAuctionMenu(String title) {
        return TITLE.equals(title);
    }

    private ItemStack createItem(
            Material material,
            String name,
            List<String> lore
    ) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }

        return item;
    }
}
