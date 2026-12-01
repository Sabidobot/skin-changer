package me.edoren.skin_changer.server;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import me.edoren.skin_changer.common.SharedPool;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.net.URI;
import java.net.URL;

/**
 * /skin set <name|url>, /skin clear, /skin player <target> set|clear (ops)
 * /cape set <name|url>, /cape clear, /cape player <target> set|clear (ops)
 */
public class SkinsCommand {
    static final Component ISSUER = Component.literal("SkinChanger");

    private enum Kind { SKIN, CAPE }

    @FunctionalInterface
    private interface TargetGetter {
        ServerPlayer get(CommandContext<CommandSourceStack> context) throws CommandSyntaxException;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(build("skin", Kind.SKIN));
        dispatcher.register(build("cape", Kind.CAPE));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build(String literal, Kind kind) {
        TargetGetter self = context -> context.getSource().getPlayerOrException();
        TargetGetter target = context -> EntityArgument.getPlayer(context, "target");

        return Commands.literal(literal)
            .then(setNode(kind, self))
            .then(clearNode(kind, self))
            .then(Commands.literal("player")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("target", EntityArgument.player())
                    .then(setNode(kind, target))
                    .then(clearNode(kind, target))
                )
            );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> setNode(Kind kind, TargetGetter getter) {
        return Commands.literal("set").then(Commands.argument("arg", MessageArgument.message()).executes(context ->
            set(kind, context.getSource(), getter.get(context), MessageArgument.getMessage(context, "arg").getString().trim())
        ));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> clearNode(Kind kind, TargetGetter getter) {
        return Commands.literal("clear").executes(context -> clear(kind, context.getSource(), getter.get(context)));
    }

    private static URL tryParseUrl(String arg) {
        try {
            URI uri = new URI(arg);
            if (uri.getScheme() == null) return null;
            String scheme = uri.getScheme().toLowerCase();
            if (!scheme.equals("http") && !scheme.equals("https")) return null;
            return uri.toURL();
        } catch (Exception e) {
            return null;
        }
    }

    private static int set(Kind kind, CommandSourceStack source, ServerPlayer targetPlayer, String arg) {
        String key = kind == Kind.SKIN ? "skin" : "cape";
        GameProfile profile = targetPlayer.getGameProfile();
        URL url = tryParseUrl(arg);

        notify(source, "commands.skin_changer." + key + ".loading");
        SharedPool.get().execute(() -> {
            SkinProviderController controller = SkinProviderController.GetInstance();
            boolean ok;
            if (kind == Kind.SKIN) {
                ok = url != null ? controller.setPlayerSkinByURL(profile, url, true) : controller.setPlayerSkinByName(profile, arg, true);
            } else {
                ok = url != null ? controller.setPlayerCapeByURL(profile, url, true) : controller.setPlayerCapeByName(profile, arg, true);
            }
            notify(source, "commands.skin_changer." + key + (ok ? ".load_succeeded" : ".load_failed"));
        });
        return 1;
    }

    private static int clear(Kind kind, CommandSourceStack source, ServerPlayer targetPlayer) {
        String key = kind == Kind.SKIN ? "skin" : "cape";
        GameProfile profile = targetPlayer.getGameProfile();

        notify(source, "commands.skin_changer." + key + ".removing");
        SharedPool.get().execute(() -> {
            if (kind == Kind.SKIN) {
                SkinProviderController.GetInstance().clearPlayerSkin(profile);
            } else {
                SkinProviderController.GetInstance().clearPlayerCape(profile);
            }
            notify(source, "commands.skin_changer." + key + ".remove_succeeded");
        });
        return 1;
    }

    /** Sends feedback on the server thread (the work itself runs on a background pool). */
    private static void notify(CommandSourceStack source, String translationKey) {
        Component message = Component.translatable("chat.type.announcement", ISSUER, Component.translatable(translationKey));
        source.getServer().execute(() -> source.sendSystemMessage(message));
    }
}
