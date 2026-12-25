package com.ucucraft.skills.thief;

import com.ucucraft.countries.api.CountriesAPI;
import com.ucucraft.countries.api.CountriesProvider;
import com.ucucraft.countries.api.LockService;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Soft dependency on the Countries plugin, which decides whose containers are locked and when a lock
 * may be picked. Compiled against its API but resolved at runtime: without Countries, or with a build
 * from before {@link LockService}, nothing is locked.
 */
public final class CountriesHook {

    private static LockService locks() {
        try {
            if (Bukkit.getPluginManager().getPlugin("Countries") == null) {
                return null;
            }
            CountriesAPI api = CountriesProvider.get();
            return api == null ? null : api.locks();
        } catch (LinkageError | IllegalStateException missingOrOld) {
            return null;
        }
    }

    /** True when this container won't open for the player because of whose land it is on. */
    public boolean locked(Player player, Block container) {
        LockService locks = locks();
        return locks != null && locks.locked(player, container);
    }

    /** Why the lock can't be picked now, or null when it can. */
    public Component refusal(Player player, Block container) {
        LockService locks = locks();
        return locks == null ? null : locks.refusal(player, container);
    }

    /** Warns the owners; {@code hidden} leaves out where. */
    public void tried(Player player, Block container, boolean hidden) {
        LockService locks = locks();
        if (locks != null) {
            locks.tried(player, container, hidden);
        }
    }

    /** Records the picked lock; false when someone was faster. */
    public boolean picked(Player player, Block container) {
        LockService locks = locks();
        return locks != null && locks.picked(player, container);
    }
}
