package com.github.DasJava.land.cmd;

import com.github.DasJava.land.service.*;
import com.github.DasJava005.cmdApi.reflection.annotations.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import com.github.DasJava.land.Land;
import com.github.DasJava.land.LandID;
import com.github.DasJava.land.LandMotd;
import com.github.DasJava.land.utils.MessageProvider;
import com.github.DasJava.land.utils.Position3D;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@CommandGroup(value = "land", aliases = {"l"})
public class LandCommand {

    private final Executor mainThreadExecutor;
    private final MessageProvider messageProvider;

    private final LandService landService;
    private final LandTeleportService teleportService;
    private final LandClaimService claimService;
    private final LandMemberService memberService;
    private final LandMotdService motdService;

    public LandCommand(Executor mainThreadExecutor,
                       MessageProvider messageProvider,
                       LandService landService,
                       LandTeleportService teleportService,
                       LandClaimService claimService,
                       LandMemberService memberService,
                       LandMotdService motdService) {

        this.mainThreadExecutor = mainThreadExecutor;
        this.messageProvider = messageProvider;
        this.landService = landService;
        this.teleportService = teleportService;
        this.claimService = claimService;
        this.memberService = memberService;
        this.motdService = motdService;
    }

    @Cmd("info")
    public void info(@Sender Player player) {
        CompletableFuture<Land> futureLand = landService.getLand(LandID.fromLocation(player.getLocation()));
        futureLand.thenAcceptAsync(land -> {
            if(!land.isClaimed()){
                messageProvider.send(player, Component.text("Land is not claimed!", NamedTextColor.RED));
                return;
            }

            OfflinePlayer owner = Bukkit.getOfflinePlayer(land.owner());
            String ownerName = owner.getName() != null ? owner.getName() : "null";

            messageProvider.send(player,  Component.text("--------------").color(NamedTextColor.GRAY).decorate(TextDecoration.STRIKETHROUGH));

            messageProvider.send(player,  Component.text("ID: ", NamedTextColor.WHITE)
                    .append(Component.text(land.id().toString(), NamedTextColor.YELLOW)));

            messageProvider.send(player, Component.text("Name: ", NamedTextColor.WHITE)
                    .append(Component.text(land.name(), NamedTextColor.GREEN)));

            messageProvider.send(player, Component.text("Owner: ", NamedTextColor.WHITE)
                    .append(Component.text(Objects.requireNonNull(Bukkit.getOfflinePlayer(land.owner()).getName()), NamedTextColor.YELLOW)));

            messageProvider.send(player, Component.text("Claimed at", NamedTextColor.WHITE)
                    .append(Component.text(messageProvider.formatInstant(land.createdAt()), NamedTextColor.WHITE)));

            messageProvider.send(player,  Component.text("--------------").color(NamedTextColor.GRAY).decorate(TextDecoration.STRIKETHROUGH));

        }, mainThreadExecutor);
    }

    @Cmd("list")
    public void list(@Sender Player player) {
        CompletableFuture<List<Land>> future = landService.getLands(player.getUniqueId());
        future.thenAcceptAsync(list -> {
            list.forEach(land -> {
                if(!player.isOnline()) return;

                Component text = Component.empty()
                        .append(Component.text("- ", NamedTextColor.GRAY))
                        .append(Component.text(land.name(), NamedTextColor.GOLD))
                        .append(Component.text(" <tp>", NamedTextColor.YELLOW, TextDecoration.ITALIC)
                                .clickEvent(ClickEvent.runCommand("/land go " + land.id().worldName() + " " +  land.id().x() + " " + land.id().z()))
                                .hoverEvent(HoverEvent.showText(Component.text("Click to teleport").color(NamedTextColor.YELLOW))));

                messageProvider.send(player, text);
            });
        }, mainThreadExecutor);
    }

    @Cmd("middle")
    public void middle(@Sender Player player) {
        final LandID id = LandID.fromLocation(player.getLocation());
        teleportService.teleportToCenter(player, id);
        messageProvider.send(player, Component.text("Teleported you to center of: ", NamedTextColor.GREEN)
                .append(Component.text(id.toString(), NamedTextColor.YELLOW)));
    }

    @Cmd("go #id")
    public void go(@Sender Player player, @Arg("id") LandID id) {
        teleportService.teleport(player, id).thenAcceptAsync(result -> {
            if(!player.isOnline()) return;
            switch (result) {
                case SUCCESS -> messageProvider.send(player, Component.text("You have been teleported", NamedTextColor.GREEN));
                case WORLD_NOT_FOUND -> messageProvider.send(player, Component.text("Could not find world!", NamedTextColor.RED));
                default -> {}
            }
        }, mainThreadExecutor);
    }

    @Cmd("claim #name")
    public void claim(@Sender Player player, @Arg("name") String name) {
        LandID id = LandID.fromLocation(player.getLocation());
        UUID owner = player.getUniqueId();
        Position3D home = Position3D.fromLocation(player.getLocation());

        claimService.claim(id, owner, home, name).thenAcceptAsync(result -> {
            if(!player.isOnline()) return;

            switch (result) {
                case SUCCESS -> messageProvider.send(player, Component.text("You have claimed a new Land.", NamedTextColor.GREEN)
                        .append(Component.text("'" + name + "'", NamedTextColor.YELLOW)));
                case ALREADY_CLAIMED -> messageProvider.send(player, Component.text("Land is already claimed!", NamedTextColor.RED));
                case NAME_ALREADY_IN_USE -> messageProvider.send(player, Component.text("'" +  name + "'", NamedTextColor.WHITE)
                        .append(Component.text("is already in use!", NamedTextColor.RED)));
            }
        },  mainThreadExecutor);
    }

    @Cmd("members")
    public void members(@Sender Player player) {
        membersList(player);
    }

    @Cmd("members list")
    public void membersList(@Sender Player player) {
        landService.getLand(LandID.fromLocation(player.getLocation())).thenAcceptAsync(land -> {
            if(!land.isClaimed()) {
                messageProvider.send(player,  Component.text("This Land is unclaimed!", NamedTextColor.RED));
                return;
            }

            if(land.members().isEmpty()) {
                messageProvider.send(player, Component.text("This Land does not have any members yet :(", NamedTextColor.YELLOW));
                return;
            }

            land.members().stream()
                    .map(uuid -> Bukkit.getOfflinePlayer(uuid).getName())
                    .filter(Objects::nonNull)
                    .forEach(playerName -> messageProvider.send(player, Component.text("- ", NamedTextColor.GRAY).append(Component.text(playerName, NamedTextColor.YELLOW))));

        }, mainThreadExecutor);
    }

    @Cmd("members add #player")
    public void addMember(@Sender Player player, @Arg("player") OfflinePlayer target) {
        LandID id = LandID.fromLocation(player.getLocation());

        memberService.addMember(id, player.getUniqueId(), target.getUniqueId()).thenAcceptAsync(result -> {
           switch (result) {
               case SUCCESS -> messageProvider.send(player, Component.text("Successfully added: ", NamedTextColor.GREEN)
                       .append(Component.text(Objects.requireNonNull(target.getName()), NamedTextColor.YELLOW)));
               case CANNOT_ADD_SELF ->   messageProvider.send(player, Component.text("Cannot add self!").color(NamedTextColor.RED));
               case PLAYER_NOT_OWNER -> messageProvider.send(player, Component.text("You do not own this land!", NamedTextColor.RED));
               case TARGET_ALREADY_MEMBER -> messageProvider.send(player, Component.text("Target player is already a member!", NamedTextColor.RED));
           }
        }, mainThreadExecutor);
    }

    @Cmd("members remove #player")
    public void removeMember(@Sender Player player, @Arg("player") @NonNull OfflinePlayer target) {
        LandID id = LandID.fromLocation(player.getLocation());

        memberService.removeMember(id, player.getUniqueId(), target.getUniqueId()).thenAcceptAsync(result -> {
            switch (result) {
                case SUCCESS -> messageProvider.send(player, Component.text("Successfully removed: ", NamedTextColor.GREEN)
                        .append(Component.text(Objects.requireNonNull(target.getName()), NamedTextColor.YELLOW)));
                case CANNOT_REMOVE_SELF ->   messageProvider.send(player, Component.text("Cannot remove self!").color(NamedTextColor.RED));
                case PLAYER_NOT_OWNER -> messageProvider.send(player, Component.text("You do not own this land!", NamedTextColor.RED));
                case TARGET_NO_MEMBER -> messageProvider.send(player, Component.text("Target player is not a member!", NamedTextColor.RED));
            }
        },  mainThreadExecutor);
    }

    @Cmd("motd")
    public void motd(@Sender Player player) {
        motdShow(player);
    }

    @Cmd("motd show")
    public void motdShow(@Sender Player player) {
        final LandID id = LandID.fromLocation(player.getLocation());
        landService.getLand(id).thenAcceptAsync(result -> {
            LandMotd motd = result.motd();

            if(motd.isEmpty()) {
                messageProvider.send(player, Component.text("This Land has no motd set!", NamedTextColor.RED));
                return;
            }

            final MiniMessage miniMessage = MiniMessage.miniMessage();
            int i = 0;
            for(String line : motd.lines()) {
                Component lineNumber = Component.empty()
                        .append(Component.text("[", NamedTextColor.GRAY))
                        .append(Component.text(i, NamedTextColor.YELLOW))
                        .append(Component.text("] ", NamedTextColor.GRAY));
                messageProvider.send(player, lineNumber.append(miniMessage.deserialize(line)));
                i++;
            }

        }, mainThreadExecutor);
    }

    @Cmd(value = "motd line set #lineNumber #msg")
    public void motdLineSet(@Sender Player player, @Arg("lineNumber") int lineNumber, @Greedy @Arg("msg") String msg) {
        final LandID id = LandID.fromLocation(player.getLocation());

        motdService.setLine(id, player.getUniqueId(), lineNumber, msg).thenAcceptAsync(result -> {
            switch (result) {
                case SUCCESS -> messageProvider.send(player, Component.text("Successfully changed motd line.", NamedTextColor.GREEN));
                case NO_PERMISSION -> messageProvider.send(player, Component.text("You have no permission to do that!", NamedTextColor.RED));
            }
        }, mainThreadExecutor);
    }

    @Cmd("show")
    public void show(@Sender Player player) {
        final LandID id = LandID.fromLocation(player.getLocation());
    }

}

