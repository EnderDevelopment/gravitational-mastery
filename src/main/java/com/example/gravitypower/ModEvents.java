package com.example.gravitypower;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class ModEvents {
    private ModEvents() {
    }

    public static void init() {
        // Simple /graviton command that explains the power and hands one out.
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("graviton").executes(context -> {
                    var source = context.getSource();
                    var player = source.getPlayerOrException();
                    player.getInventory().placeItemBackInInventory(
                            new net.minecraft.world.item.ItemStack(ModItems.GRAVITON_CORE), false,
                            null);
                    source.sendSuccess(() -> Component.literal(
                            "You received the Graviton Core! Right click to launch, sneak + right click to slam."),
                            false);
                    return com.mojang.brigadier.Command.SINGLE_SUCCESS;
                })));
    }
}
