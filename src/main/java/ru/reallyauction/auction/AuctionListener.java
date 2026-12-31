
package ru.reallyauction.auction;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public final class AuctionListener implements Listener {

    private final AuctionManager manager;
    private final AuctionGUI gui;

    public AuctionListener(
            AuctionManager manager,
            AuctionGUI gui
    ) {
        this.manager = manager;
        this.gui = gui;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (!gui.isAuctionMenu(event.getView().getTitle())) {
            return;
        }

        event.setCancelled(true);

        // Не обрабатываем нижний инвентарь игрока.
        if (event.getClickedInventory() == null
                || event.getClickedInventory()
                != event.getView().getTopInventory()) {
            return;
        }

        ItemStack clicked = event.getCurrentItem();

        if (clicked == null || clicked.getType().isAir()) {
            return;
        }

        String auctionIdText = gui.getAuctionId(clicked);

        // Это кнопка меню, а не предмет на продаже.
        if (auctionIdText == null) {
            if (event.getRawSlot() == 49) {
                gui.open(player);
            }
            return;
        }

        UUID auctionId;

        try {
            auctionId = UUID.fromString(auctionIdText);
        } catch (IllegalArgumentException exception) {
            player.sendMessage(
                    ChatColor.RED + "Не удалось определить лот."
            );
            return;
        }

        AuctionManager.BuyResult result =
                manager.buy(player, auctionId);

        switch (result) {

            case SUCCESS -> {
                player.sendMessage(
                        ChatColor.GREEN
                                + "Покупка успешна! Предмет передан тебе."
                );

                gui.open(player);
            }

            case NOT_FOUND -> {
                player.sendMessage(
                        ChatColor.RED
                                + "Этот лот больше не существует."
                );

                gui.open(player);
            }

            case EXPIRED -> {
                player.sendMessage(
                        ChatColor.RED
                                + "Время продажи этого лота истекло."
                );

                gui.open(player);
            }

            case OWN_LISTING -> player.sendMessage(
                    ChatColor.RED
                            + "Нельзя покупать собственный лот."
            );

            case NOT_ENOUGH_MONEY -> player.sendMessage(
                    ChatColor.RED
                            + "У тебя недостаточно Крон."
            );

            case PAYMENT_FAILED -> player.sendMessage(
                    ChatColor.RED
                            + "Не удалось выполнить оплату. Попробуй позже."
            );

            case SAVE_FAILED -> player.sendMessage(
                    ChatColor.RED
                            + "Не удалось сохранить покупку. Обратись к администрации."
            );
        }
    }
}
