package com.github.DasJava.land.service;

import com.github.DasJava.land.Land;
import com.github.DasJava.land.LandID;
import org.bukkit.entity.Player;

import java.util.Optional;

public class LandEventService {

    private final LandService landService;

    public LandEventService(LandService landService) {
        this.landService = landService;
    }

    public boolean canBreakBlock(LandID id, Player player) {
        if(player.isOp() || player.hasPermission("land.admin")) return true;

        Optional<Land> optLand = landService.getLandIfPresent(id);
        if(optLand.isEmpty()) return false;

        Land land = optLand.get();

        return land.isOwner(player.getUniqueId()) || land.isMember(player.getUniqueId());
    }

}
