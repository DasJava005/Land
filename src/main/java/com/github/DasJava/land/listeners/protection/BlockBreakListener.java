package com.github.DasJava.land.listeners.protection;

import com.github.DasJava.land.service.LandEventService;
import com.github.DasJava.land.utils.MessageProvider;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import com.github.DasJava.land.LandID;

public class BlockBreakListener implements Listener {

    private final LandEventService landEventService;
    private final MessageProvider messageProvider;

    public BlockBreakListener(LandEventService landEventService, MessageProvider messageProvider) {
        this.landEventService = landEventService;
        this.messageProvider = messageProvider;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onBlockBreak(BlockBreakEvent event) {
        final Player player = event.getPlayer();
        final LandID landID = LandID.fromLocation(event.getBlock().getLocation());

        if(!landEventService.canBreakBlock(landID, player)){
            event.setCancelled(true);
            messageProvider.send(player, Component.text("You can't break this block!", NamedTextColor.RED));
        }
    }

}
