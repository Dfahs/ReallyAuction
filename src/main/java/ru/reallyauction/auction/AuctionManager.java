
package ru.reallyauction.auction;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import ru.reallyauction.economy.EconomyHook;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AuctionManager {

    private static final long AUCTION_DURATION =
            7L * 24 * 60 * 60 * 1000;

    private final JavaPlugin plugin;
    private final EconomyHook economy;
    private final Map<UUID, AuctionItem> auctions =
            new ConcurrentHashMap<>();

    private final File auctionFile;

    public enum SellResult {
        SUCCESS,
        EMPTY_HAND,
        INVALID_PRICE,
        SAVE_FAILED
    }

    public enum BuyResult {
        SUCCESS,
        NOT_FOUND,
        EXPIRED,
        OWN_LISTING,
        NOT_ENOUGH_MONEY,
        PAYMENT_FAILED,
        SAVE_FAILED
    }

    public AuctionManager(
            JavaPlugin plugin,
            EconomyHook economy
    ) {
        this.plugin = plugin;
        this.economy = economy;

        this.auctionFile = new File(
                plugin.getDataFolder(),
                "auctions.yml"
        );

        loadAuctions();
    }

    public SellResult createListing(
            Player player,
            long price
    ) {
        if (price <= 0) {
            return SellResult.INVALID_PRICE;
        }

        ItemStack item =
                player.getInventory().getItemInMainHand();

        if (item.getType().isAir()) {
            return SellResult.EMPTY_HAND;
        }

        ItemStack listedItem = item.clone();

        AuctionItem auction = new AuctionItem(
                UUID.randomUUID(),
                player.getUniqueId(),
                listedItem,
                price,
                System.currentTimeMillis() + AUCTION_DURATION
        );

        player.getInventory().setItemInMainHand(
                new ItemStack(Material.AIR)
        );

        auctions.put(auction.getId(), auction);

        try {
            saveAuctions();
        } catch (RuntimeException exception) {
            auctions.remove(auction.getId());

            Map<Integer, ItemStack> leftovers =
                    player.getInventory().addItem(listedItem);

            for (ItemStack leftover : leftovers.values()) {
                player.getWorld().dropItemNaturally(
                        player.getLocation(),
                        leftover
                );
            }

            plugin.getLogger().severe(
                    "Не удалось сохранить новый лот: "
                            + exception.getMessage()
            );

            return SellResult.SAVE_FAILED;
        }

        return SellResult.SUCCESS;
    }

    public BuyResult buy(
            Player buyer,
            UUID auctionId
    ) {
        AuctionItem auction = auctions.get(auctionId);

        if (auction == null) {
            return BuyResult.NOT_FOUND;
        }

        if (auction.isExpired()) {
            return BuyResult.EXPIRED;
        }

        UUID buyerId = buyer.getUniqueId();

        if (auction.getSeller().equals(buyerId)) {
            return BuyResult.OWN_LISTING;
        }

        long price = auction.getPrice();

        try {
            if (economy.getBalance(buyerId) < price) {
                return BuyResult.NOT_ENOUGH_MONEY;
            }
        } catch (RuntimeException exception) {
            plugin.getLogger().severe(
                    "Ошибка проверки баланса: "
                            + exception.getMessage()
            );
            return BuyResult.PAYMENT_FAILED;
        }

        // Временно убираем лот и сохраняем изменения.
        auctions.remove(auctionId);

        try {
            saveAuctions();
        } catch (RuntimeException exception) {
            auctions.put(auctionId, auction);

            plugin.getLogger().severe(
                    "Не удалось сохранить покупку: "
                            + exception.getMessage()
            );

            return BuyResult.SAVE_FAILED;
        }

        boolean transferred;

        try {
            transferred = economy.transfer(
                    buyerId,
                    auction.getSeller(),
                    price
            );
        } catch (RuntimeException exception) {
            transferred = false;

            plugin.getLogger().severe(
                    "Ошибка перевода Крон: "
                            + exception.getMessage()
            );
        }

        if (!transferred) {
            auctions.put(auctionId, auction);

            try {
                saveAuctions();
            } catch (RuntimeException exception) {
                plugin.getLogger().severe(
                        "Не удалось восстановить лот: "
                                + exception.getMessage()
                );
            }

            return BuyResult.PAYMENT_FAILED;
        }

        ItemStack purchasedItem = auction.getItem();

        Map<Integer, ItemStack> leftovers =
                buyer.getInventory().addItem(purchasedItem);

        for (ItemStack leftover : leftovers.values()) {
            buyer.getWorld().dropItemNaturally(
                    buyer.getLocation(),
                    leftover
            );
        }

        return BuyResult.SUCCESS;
    }

    public List<AuctionItem> getActiveAuctions() {
        List<AuctionItem> result = new ArrayList<>();

        for (AuctionItem auction : auctions.values()) {
            if (!auction.isExpired()) {
                result.add(auction);
            }
        }

        return result;
    }

    public List<AuctionItem> getExpiredAuctions(UUID seller) {
        List<AuctionItem> result = new ArrayList<>();

        for (AuctionItem auction : auctions.values()) {
            if (auction.getSeller().equals(seller)
                    && auction.isExpired()) {
                result.add(auction);
            }
        }

        return result;
    }

    public AuctionItem getAuction(UUID id) {
        return auctions.get(id);
    }

    public void loadAuctions() {
        auctions.clear();

        if (!auctionFile.exists()) {
            return;
        }

        YamlConfiguration config =
                YamlConfiguration.loadConfiguration(auctionFile);

        ConfigurationSection section =
                config.getConfigurationSection("auctions");

        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            try {
                ConfigurationSection data =
                        section.getConfigurationSection(key);

                if (data == null) {
                    continue;
                }

                UUID id = UUID.fromString(
                        data.getString("id", key)
                );

                UUID seller = UUID.fromString(
                        data.getString("seller")
                );

                ItemStack item =
                        data.getItemStack("item");

                long price = data.getLong("price");
                long expiresAt = data.getLong("expiresAt");

                if (item == null
                        || item.getType().isAir()
                        || price <= 0
                        || expiresAt <= 0) {
                    continue;
                }

                AuctionItem auction = new AuctionItem(
                        id,
                        seller,
                        item,
                        price,
                        expiresAt
                );

                auctions.put(id, auction);

            } catch (Exception exception) {
                plugin.getLogger().warning(
                        "Пропущен повреждённый лот: " + key
                );
            }
        }

        plugin.getLogger().info(
                "Загружено лотов: " + auctions.size()
        );
    }

    public void saveAuctions() {
        YamlConfiguration config =
                new YamlConfiguration();

        for (AuctionItem auction : auctions.values()) {
            String path = "auctions." + auction.getId();

            config.set(path + ".id",
                    auction.getId().toString());

            config.set(path + ".seller",
                    auction.getSeller().toString());

            config.set(path + ".item",
                    auction.getItem());

            config.set(path + ".price",
                    auction.getPrice());

            config.set(path + ".expiresAt",
                    auction.getExpiresAt());
        }

        try {
            if (!plugin.getDataFolder().exists()
                    && !plugin.getDataFolder().mkdirs()) {
                throw new IOException(
                        "Не удалось создать папку плагина"
                );
            }

            config.save(auctionFile);

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Не удалось сохранить auctions.yml",
                    exception
            );
        }
    }
}
