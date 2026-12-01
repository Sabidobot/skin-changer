package me.edoren.skin_changer.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * End-to-end in-game test: real 26.2 client connected to a real offline-mode dedicated server,
 * both running the mod. Exercises the commands, networking, textures and every mixin, and takes screenshots.
 */
public class SkinChangerClientGameTest implements FabricClientGameTest {
    private static final Logger LOG = LogManager.getLogger("SkinChangerGameTest");
    private static final String ASSETS = "https://raw.githubusercontent.com/Sabidobot/skin-changer/main/docs/test-assets/";
    private static final String SKIN_URL = ASSETS + "test_skin.png";
    private static final String CAPE_URL = ASSETS + "test_cape.png";
    private static final int NET_TIMEOUT = 20 * 30; // 30 s, the server downloads the image

    private final List<String> report = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        Properties props = new Properties();
        props.setProperty("level-type", "minecraft:flat");
        props.setProperty("generate-structures", "false");

        try (TestDedicatedServerContext server = context.worldBuilder().createServer(props);
             TestDedicatedServerConnection connection = server.connect()) {
            connection.waitForChunksRender();
            String name = context.computeOnClient(client -> client.getUser().getName());
            ok("connected to offline-mode dedicated server as " + name);

            server.runCommand("time set noon");
            server.runCommand("weather clear");
            server.runCommand("tp " + name + " 0.5 -60 0.5 0 0");
            context.waitTicks(20);
            connection.waitForChunksRender();
            String vanillaBody = bodyPath(context);
            ok("vanilla skin before: " + vanillaBody);
            setCamera(context, CameraType.THIRD_PERSON_FRONT);
            shot(context, "01_before_vanilla_skin");

            // 1) /skin set <url> (run by the console on the player)
            server.runCommand("skin player " + name + " set " + SKIN_URL);
            context.waitFor(client -> isCustom(bodyPathOn(client)), NET_TIMEOUT);
            ok("/skin set <url> -> body texture " + bodyPath(context));
            context.waitTicks(5);
            shot(context, "02_custom_skin_front");

            // 2) /cape set <url>
            server.runCommand("cape player " + name + " set " + CAPE_URL);
            context.waitFor(client -> isCustom(capePathOn(client)), NET_TIMEOUT);
            ok("/cape set <url> -> cape texture " + capePath(context));
            setCamera(context, CameraType.THIRD_PERSON_BACK);
            context.waitTicks(5);
            shot(context, "03_custom_cape_back");

            // 3) Tab list shows faces on an offline-mode server (PlayerTabOverlayMixin)
            setCamera(context, CameraType.FIRST_PERSON);
            context.getInput().holdKey(options -> options.keyPlayerList);
            context.waitTicks(3);
            shot(context, "04_tab_list");
            context.getInput().releaseKey(options -> options.keyPlayerList);

            // 4) Player head block (PlayerSkinRenderInfoMixin)
            BlockPos head = new BlockPos(0, -60, 2);
            server.runCommand("setblock 0 -60 2 minecraft:player_head[rotation=8]{profile:{name:\"" + name + "\"}}");
            context.waitFor(client -> client.level != null && client.level.getBlockEntity(head) != null, 100);
            context.getInput().lookAt(head);
            context.waitTicks(20);
            Identifier skinId = Identifier.parse(bodyPath(context));
            boolean headOk = context.computeOnClient(client -> {
                RenderType type = client.playerSkinRenderCache().getOrDefault(ResolvableProfile.createUnresolved(name)).renderType();
                return type.equals(SkullBlockRenderer.getPlayerSkinRenderType(skinId));
            });
            check(headOk, "player head uses the custom skin");
            shot(context, "05_player_head");

            // 5) /skin clear and /cape clear
            server.runCommand("skin player " + name + " clear");
            server.runCommand("cape player " + name + " clear");
            context.waitFor(client -> !isCustom(bodyPathOn(client)) && !isCustom(capePathOn(client)), NET_TIMEOUT);
            ok("/skin clear + /cape clear -> body " + bodyPath(context) + ", cape " + capePath(context));
            setCamera(context, CameraType.THIRD_PERSON_FRONT);
            context.waitTicks(5);
            shot(context, "06_after_clear");

            // 6) /skin set <player name> (playerdb + Crafatar mirrors) - depends on third-party sites, not fatal
            server.runCommand("skin player " + name + " set jeb_");
            try {
                context.waitFor(client -> isCustom(bodyPathOn(client)), NET_TIMEOUT);
                ok("/skin set jeb_ (by name) -> " + bodyPath(context));
            } catch (Throwable t) {
                report.add("[WARN] /skin set by name did not load within 30 s (external skin sites): " + t.getMessage());
            }
            context.waitTicks(5);
            shot(context, "07_skin_by_name");
            setCamera(context, CameraType.FIRST_PERSON);

            // 7) Force-apply every mixin to every target
            context.runOnClient(client -> MixinEnvironment.getCurrentEnvironment().audit());
            ok("Mixin audit passed");
        } finally {
            writeReport();
        }
    }

    // ------------------------------------------------------------------ helpers

    private static PlayerSkin skinOn(Minecraft client) {
        if (client.player == null || client.getConnection() == null) return null;
        PlayerInfo info = client.getConnection().getPlayerInfo(client.player.getUUID());
        return info != null ? info.getSkin() : null;
    }

    private static String bodyPathOn(Minecraft client) {
        PlayerSkin skin = skinOn(client);
        return skin != null && skin.body() != null ? skin.body().texturePath().toString() : "none";
    }

    private static String capePathOn(Minecraft client) {
        PlayerSkin skin = skinOn(client);
        ClientAsset.Texture cape = skin != null ? skin.cape() : null;
        return cape != null ? cape.texturePath().toString() : "none";
    }

    private static String bodyPath(ClientGameTestContext context) {
        return context.computeOnClient(SkinChangerClientGameTest::bodyPathOn);
    }

    private static String capePath(ClientGameTestContext context) {
        return context.computeOnClient(SkinChangerClientGameTest::capePathOn);
    }

    private static boolean isCustom(String path) {
        return path.startsWith("skin_changer:");
    }

    private static void setCamera(ClientGameTestContext context, CameraType type) {
        context.runOnClient(client -> client.options.setCameraType(type));
    }

    private void shot(ClientGameTestContext context, String name) {
        Path path = context.takeScreenshot(name);
        try {
            Path dir = Path.of("skin-changer-screenshots");
            Files.createDirectories(dir);
            Files.copy(path, dir.resolve(name + ".png"), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            LOG.warn("Could not copy screenshot {}", path, e);
        }
    }

    private void ok(String message) {
        report.add("[OK] " + message);
        LOG.info("[OK] {}", message);
    }

    private void check(boolean condition, String message) {
        if (!condition) {
            report.add("[FAIL] " + message);
            writeReport();
            throw new AssertionError(message);
        }
        ok(message);
    }

    private void writeReport() {
        try {
            Path dir = Path.of("skin-changer-screenshots");
            Files.createDirectories(dir);
            Files.write(dir.resolve("REPORT.txt"), report);
        } catch (Exception e) {
            LOG.warn("Could not write report", e);
        }
    }
}
