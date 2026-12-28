package dev.extrahardmode.network;

import dev.extrahardmode.command.EhmPermissions;
import dev.extrahardmode.config.ConfigManager;
import dev.extrahardmode.config.WorldConfig;
import dev.extrahardmode.feature.Achievements;
import dev.extrahardmode.feature.AutoStack;
import dev.extrahardmode.feature.Cartographers;
import dev.extrahardmode.feature.Hunger;
import dev.extrahardmode.feature.CouncilMissions;
import dev.extrahardmode.feature.ManaAbilities;
import dev.extrahardmode.feature.OldMiners;
import dev.extrahardmode.feature.WiseLessons;
import dev.extrahardmode.world.WorldGate;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

public final class EhmNetworking {
    private EhmNetworking() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(ClientboundSyncPayload.TYPE, ClientboundSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ClientboundToastPayload.TYPE, ClientboundToastPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ClientboundManaPayload.TYPE, ClientboundManaPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundManaLearningPayload.TYPE, ClientboundManaLearningPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ClientboundFlightPayload.TYPE, ClientboundFlightPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundPowerMinePayload.TYPE, ClientboundPowerMinePayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundAbilityDurationsPayload.TYPE, ClientboundAbilityDurationsPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundAbilityReadyPayload.TYPE, ClientboundAbilityReadyPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundSoilLookPayload.TYPE, ClientboundSoilLookPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundGlowBerryLookPayload.TYPE, ClientboundGlowBerryLookPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundLightLookPayload.TYPE, ClientboundLightLookPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundCopperChestLookPayload.TYPE, ClientboundCopperChestLookPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundCouncilBountyPayload.TYPE, ClientboundCouncilBountyPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundMinerLeadPayload.TYPE, ClientboundMinerLeadPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundCartographyPayload.TYPE, ClientboundCartographyPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundWiseLessonPayload.TYPE, ClientboundWiseLessonPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundCompassSpawnPayload.TYPE, ClientboundCompassSpawnPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundAchievementFloatPayload.TYPE, ClientboundAchievementFloatPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundBossRayPayload.TYPE, ClientboundBossRayPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundAchievementScorePayload.TYPE, ClientboundAchievementScorePayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundCreditsPayload.TYPE, ClientboundCreditsPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundFoodCravingPayload.TYPE, ClientboundFoodCravingPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ServerboundConfigPayload.TYPE, ServerboundConfigPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay()
                .register(ServerboundFoodCravingRequestPayload.TYPE, ServerboundFoodCravingRequestPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay()
                .register(ServerboundAutoStackPayload.TYPE, ServerboundAutoStackPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay()
                .register(ServerboundAutoStackExcludePayload.TYPE, ServerboundAutoStackExcludePayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay()
                .register(ServerboundAutoStackChestQueryPayload.TYPE, ServerboundAutoStackChestQueryPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundAutoStackChestPayload.TYPE, ClientboundAutoStackChestPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundAutoStackFlyPayload.TYPE, ClientboundAutoStackFlyPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(ClientboundChunkClearShieldPayload.TYPE, ClientboundChunkClearShieldPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ServerboundConfigPayload.TYPE, EhmNetworking::onConfig);
        ServerPlayNetworking.registerGlobalReceiver(
                ServerboundFoodCravingRequestPayload.TYPE, EhmNetworking::onFoodCravingRequest);
        ServerPlayNetworking.registerGlobalReceiver(ServerboundAutoStackPayload.TYPE, EhmNetworking::onAutoStack);
        ServerPlayNetworking.registerGlobalReceiver(
                ServerboundAutoStackExcludePayload.TYPE, EhmNetworking::onAutoStackExclude);
        ServerPlayNetworking.registerGlobalReceiver(
                ServerboundAutoStackChestQueryPayload.TYPE, EhmNetworking::onAutoStackChestQuery);
        ServerPlayConnectionEvents.JOIN.register(EhmNetworking::onJoin);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ManaAbilities.clearPlayerLight(handler.player);
            ManaAbilities.clearStrongCastHud(handler.player);
            WiseLessons.clearHud(handler.player);
            OldMiners.clearHud(handler.player);
            Cartographers.clearHud(handler.player);
            CouncilMissions.clearHud(handler.player);
        });
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> {
            sendSync(player);
            Achievements.sendMana(player);
            ManaAbilities.onJoin(player);
            Achievements.onPlayerJoin(player);
        });
    }

    public static void sendSync(ServerPlayer player) {
        ServerPlayNetworking.send(player, ClientboundSyncPayload.from(player));
    }

    public static void sendSoilLook(ServerPlayer player, ClientboundSoilLookPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    public static void sendGlowBerryLook(ServerPlayer player, ClientboundGlowBerryLookPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    public static void sendLightLook(ServerPlayer player, ClientboundLightLookPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    public static void sendCopperChestLook(ServerPlayer player, ClientboundCopperChestLookPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    public static void sendCompassSpawn(ServerPlayer player) {
        ServerPlayer.RespawnConfig config = player.getRespawnConfig();
        if (config == null || config.respawnData() == null || config.respawnData().globalPos() == null) {
            ServerPlayNetworking.send(player, ClientboundCompassSpawnPayload.cleared());
            return;
        }
        ServerPlayNetworking.send(player, new ClientboundCompassSpawnPayload(true, config.respawnData().globalPos()));
    }

    public static void sendToast(ServerPlayer player, String messageId) {
        sendToast(player, messageId, "");
    }

    public static void sendToast(ServerPlayer player, String messageId, String arg) {
        ServerPlayNetworking.send(player, new ClientboundToastPayload(messageId, arg == null ? "" : arg));
    }

    public static void syncAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendSync(player);
            Achievements.sendMana(player);
        }
    }

    private static void onJoin(
            ServerGamePacketListenerImpl handler,
            net.fabricmc.fabric.api.networking.v1.PacketSender sender,
            MinecraftServer server) {
        sendSync(handler.player);
        Achievements.sendMana(handler.player);
        Hunger.onJoin(handler.player);
        Achievements.onPlayerJoin(handler.player);
        sendCompassSpawn(handler.player);
        ManaAbilities.onJoin(handler.player);
        CouncilMissions.sendHud(handler.player);
        WiseLessons.sendHud(handler.player);
        WorldGate.onPlayerJoin(handler.player);
    }

    private static void onFoodCravingRequest(
            ServerboundFoodCravingRequestPayload payload, ServerPlayNetworking.Context context) {
        Hunger.resendFoodCraving(context.player());
    }

    private static void onAutoStack(ServerboundAutoStackPayload payload, ServerPlayNetworking.Context context) {
        AutoStack.deposit(context.player());
    }

    private static void onAutoStackExclude(
            ServerboundAutoStackExcludePayload payload, ServerPlayNetworking.Context context) {
        AutoStack.toggleExcluded(context.player(), payload.slot(), payload.chest(), payload.whole());
    }

    private static void onAutoStackChestQuery(
            ServerboundAutoStackChestQueryPayload payload, ServerPlayNetworking.Context context) {
        AutoStack.queryChest(context.player());
    }

    private static void onConfig(ServerboundConfigPayload payload, ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        boolean ops = CommandPermissionLevels.LEVEL_ADMINS.check(player.permissions());
        if (!player.checkPermission(EhmPermissions.ADMIN, ops)) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        ConfigManager.setGlobal(ConfigManager.global()
                .withEnabledByDefault(payload.enabledByDefault())
                .withDebug(payload.debug())
                .withTutorialMaxShows(payload.tutorialMaxShows()));
        ConfigManager.saveGlobal();
        if (payload.applyWorld()) {
            WorldConfig world = ConfigManager.world(player.level());
            world.applyCloth(
                    payload.checkPermission(),
                    payload.creativeBypasses(),
                    payload.operatorsBypass(),
                    payload.limitedBuilding(),
                    payload.torchYDeny(),
                    payload.torchSoftDeny(),
                    payload.torchNoPlacementUnderY(),
                    payload.torchFizz(),
                    payload.torchBurnDays(),
                    payload.creeperTntWarning());
            world.save(server);
        }
        syncAll(server);
    }
}
