package com.example.tensuraleveling.command;

import com.example.tensuraleveling.event.ProgressionEvents;
import com.example.tensuraleveling.progression.ModAttachments;
import com.example.tensuraleveling.progression.PlayerProgressData;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;
import java.util.Locale;

public final class ProgressionCommands {
    private static final List<String> STATS = List.of(
            "strength", "vitality", "agility", "potential", "defense", "intelligence", "magic");
    private static final SuggestionProvider<CommandSourceStack> STAT_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(STATS, builder);

    private ProgressionCommands() {}

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        registerRoot(event, "tlevel");
        registerRoot(event, "tensuralevel");
    }

    private static void registerRoot(RegisterCommandsEvent event, String rootName) {
        event.getDispatcher().register(Commands.literal(rootName)
                .executes(context -> showLevel(context.getSource()))
                .then(Commands.literal("level").executes(context -> showLevel(context.getSource())))
                .then(Commands.literal("stats").executes(context -> showStats(context.getSource())))
                .then(Commands.literal("allocate")
                        .then(Commands.argument("stat", StringArgumentType.word())
                                .suggests(STAT_SUGGESTIONS)
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000))
                                        .executes(context -> allocate(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "stat"),
                                                IntegerArgumentType.getInteger(context, "amount")))))));
    }

    private static int showLevel(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerProgressData data = player.getData(ModAttachments.PLAYER_PROGRESS);
        long required = PlayerProgressData.xpToNextLevel(data.getLevel());
        source.sendSuccess(() -> Component.literal("Tensura Level: " + data.getLevel()
                + " | XP: " + data.getXp() + "/" + required
                + " | Unspent stat points: " + data.getUnspentPoints()), false);
        source.sendSuccess(() -> Component.literal("Use /tlevel stats and /tlevel allocate <stat> <amount>"), false);
        return 1;
    }

    private static int showStats(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerProgressData data = player.getData(ModAttachments.PLAYER_PROGRESS);
        source.sendSuccess(() -> Component.literal("Your Tensura stats (" + data.getUnspentPoints() + " points available):"), false);
        source.sendSuccess(() -> Component.literal("Strength: " + data.getStrength()
                + " | Vitality: " + data.getVitality()
                + " | Agility: " + data.getAgility()), false);
        source.sendSuccess(() -> Component.literal("Potential: " + data.getPotential()
                + " | Defense: " + data.getDefense()
                + " (+" + ((long) data.getPotential() * 5L) + "% Magicule Gain and Aura Gain)"), false);
        source.sendSuccess(() -> Component.literal("Intelligence: " + data.getIntelligence()
                + " (+" + ((long) data.getIntelligence() * 5L) + "% skill mastery and learning gain)"), false);
        source.sendSuccess(() -> Component.literal("Magic: " + data.getMagic()
                + " (+" + ((long) data.getMagic() * 5L) + "% magic and elemental damage)"), false);
        return 1;
    }

    private static int allocate(CommandSourceStack source, String statName, int amount)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        String stat = statName.toLowerCase(Locale.ROOT);
        if (!STATS.contains(stat)) {
            source.sendFailure(Component.literal("Unknown stat. Choose: strength, vitality, agility, potential, defense, intelligence, or magic."));
            return 0;
        }

        PlayerProgressData data = player.getData(ModAttachments.PLAYER_PROGRESS);
        if (!data.spendPoints(stat, amount)) {
            source.sendFailure(Component.literal("You do not have enough unspent stat points."));
            return 0;
        }

        ProgressionEvents.applyStats(player, data);
        source.sendSuccess(() -> Component.literal("Spent " + amount + " point(s) on " + stat
                + ". Remaining points: " + data.getUnspentPoints()), false);
        return 1;
    }
}
