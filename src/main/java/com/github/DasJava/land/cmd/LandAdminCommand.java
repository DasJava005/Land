package com.github.DasJava.land.cmd;

import com.github.DasJava.land.Land;
import com.github.DasJava.land.LandID;
import com.github.DasJava.land.LandMotd;
import com.github.DasJava.land.service.LandService;
import com.github.DasJava.land.utils.MessageProvider;
import com.github.DasJava.land.utils.Position3D;
import com.github.DasJava005.cmdApi.reflection.annotations.Arg;
import com.github.DasJava005.cmdApi.reflection.annotations.Cmd;
import com.github.DasJava005.cmdApi.reflection.annotations.CommandGroup;
import com.github.DasJava005.cmdApi.reflection.annotations.Sender;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;

@CommandGroup(value = "landAdmin", aliases = {"la"})
public class LandAdminCommand {

    private final LandService landService;
    private final Executor mainExecutor;
    private final MessageProvider messageProvider;

    public LandAdminCommand(LandService landService, Executor mainExecutor, MessageProvider messageProvider) {
        this.landService = landService;
        this.mainExecutor = mainExecutor;
        this.messageProvider = messageProvider;
    }

    /**
     * Creates a new land claim at the admin's current location with the specified name
     * and a randomly generated UUID as its owner.
     *
     * @param admin the admin creating the land claim
     * @param landname the name of the new land
     */
    @Cmd(value = "fakeclaim #landname", permission = "land.admin.fakeclaim")
    public void onFakeClaim(@Sender Player admin, @Arg("landname") String landname) {
        final LandID id = LandID.fromLocation(admin.getLocation());
        UUID uuid = UUID.randomUUID();

        landService.update(id, _ -> new Land(id,
                    Instant.now(),
                    Position3D.fromLocation(admin.getLocation()),
                    landname,
                    uuid,
                    List.of(),
                    LandMotd.emptyMotd()))

                .thenAcceptAsync(_ -> {
                    messageProvider.send(admin, Component.text("Claimed a new Land with name: ", NamedTextColor.GREEN)
                            .append(Component.text(landname, NamedTextColor.YELLOW))
                            .append(Component.text(" and UUID: ", NamedTextColor.GREEN))
                            .append(Component.text(uuid.toString(), NamedTextColor.BLUE)));
        }, mainExecutor);
    }

}
