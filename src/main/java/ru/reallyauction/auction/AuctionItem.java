
package ru.reallyauction.economy;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.UUID;

public final class EconomyHook {

    private final Object economy;
    private final Method getKrona;
    private final Method setKrona;

    public EconomyHook() {
        Plugin plugin = Bukkit.getPluginManager()
                .getPlugin("VanillaEconomy");

        if (plugin == null || !plugin.isEnabled()) {
            throw new IllegalStateException(
                    "VanillaEconomy не найден или выключен!"
            );
        }

        try {
            economy = plugin;

            getKrona = plugin.getClass()
                    .getMethod("getKrona", UUID.class);

            setKrona = plugin.getClass()
                    .getMethod("setKrona", UUID.class, long.class);

        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "Не удалось подключить VanillaEconomy", e
            );
        }
    }

    public long getBalance(UUID player) {
        try {
            return (long) getKrona.invoke(economy, player);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "Ошибка получения баланса", e
            );
        }
    }

    public void setBalance(UUID player, long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException(
                    "Баланс не может быть отрицательным"
            );
        }

        try {
            setKrona.invoke(economy, player, amount);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "Ошибка изменения баланса", e
            );
        }
    }

    public boolean transfer(
            UUID buyer,
            UUID seller,
            long amount
    ) {
        if (amount <= 0 || buyer.equals(seller)) {
            return false;
        }

        long buyerBalance = getBalance(buyer);

        if (buyerBalance < amount) {
            return false;
        }

        long sellerBalance = getBalance(seller);

        if (sellerBalance > Long.MAX_VALUE - amount) {
            return false;
        }

        setBalance(buyer, buyerBalance - amount);

        try {
            setBalance(seller, sellerBalance + amount);
        } catch (RuntimeException e) {
            setBalance(buyer, buyerBalance);
            throw e;
        }

        return true;
    }
}
