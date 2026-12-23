package com.github.DasJava.land.service;

import com.github.DasJava.land.LandID;
import com.github.DasJava.land.LandMotd;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.UnaryOperator;

public class LandMotdService {

    private final LandService landService;

    public LandMotdService(LandService landService) {
        this.landService = landService;
    }

    public CompletableFuture<MotdEditResult> editMotd(LandID id, UUID executor, UnaryOperator<LandMotd> motdUnaryOperator) {
        return landService.getLand(id).thenCompose(land -> {
            if(!land.isOwner(executor) && !land.isMember(executor)) {
                return CompletableFuture.completedFuture(MotdEditResult.NO_PERMISSION);
            }

            return landService.update(id, l -> {
                LandMotd modifiedMotd = motdUnaryOperator.apply(l.motd());
                return l.withMotd(modifiedMotd);
            }).thenApply(v -> MotdEditResult.SUCCESS);
        });
    }

    public CompletableFuture<MotdEditResult> setLine(LandID id, UUID executor, int line, String text) {
        return editMotd(id, executor, motd -> motd.editor().setLine(line, text).build());
    }

    public CompletableFuture<MotdEditResult> addLine(LandID id, UUID executor, String text) {
        return editMotd(id, executor, motd -> motd.editor().addLine(text).build());
    }

    public CompletableFuture<MotdEditResult> addEmptyLine(LandID id, UUID executor) {
        return addLine(id, executor, "");
    }

    public CompletableFuture<MotdEditResult> setVisibility(LandID id, UUID executor, boolean visibility) {
        return editMotd(id, executor, motd -> motd.editor().setVisibility(visibility).build());
    }

    public static enum MotdEditResult {
        SUCCESS,
        NO_PERMISSION,
        ;
    }

}
