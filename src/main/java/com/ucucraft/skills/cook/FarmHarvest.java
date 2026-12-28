package com.ucucraft.skills.cook;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.CookClass;
import net.ucucraft.items.api.CropHarvestEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/** The Farming plugin's own crops. Apart from {@link CookPerks} because it needs the Items API. */
public final class FarmHarvest implements Listener {

    private final ClassManager classes;
    private final CookPerks perks;

    public FarmHarvest(ClassManager classes, CookPerks perks) {
        this.classes = classes;
        this.perks = perks;
    }

    @EventHandler
    public void onHarvest(CropHarvestEvent event) {
        if (!classes.is(event.getPlayer(), CookClass.ID)) {
            return;
        }
        if (perks.lucky(event.getPlayer())) {
            event.setAmount(event.getAmount() + 1);
        }
        classes.award(event.getPlayer(), "harvest");
    }
}
