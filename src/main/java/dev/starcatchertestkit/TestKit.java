package dev.starcatchertestkit;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.wdiscute.starcatcher.SCTags;
import com.wdiscute.starcatcher.fish.FishProperties;
import com.wdiscute.starcatcher.registry.SCDataAttachments;
import com.wdiscute.starcatcher.data.network.CBFishingStartedPayload;
import com.wdiscute.utils.MaybeStack;
import net.neoforged.neoforge.network.PacketDistributor;
import com.wdiscute.starcatcher.bobentity.FishingBobEntity;
import com.wdiscute.starcatcher.Starcatcher;
import com.wdiscute.starcatcher.fish.FishApi;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.ServerClockManager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

@Mod(TestKit.ID)
@EventBusSubscriber(modid = TestKit.ID)
public final class TestKit {
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    public static final String ID = "starcatcher_test_kit";
    static final CatchPlans<Identifier> PLANS = new CatchPlans<>();

    @SubscribeEvent
    public static void onCast(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof FishingBobEntity bobber
                && bobber.player instanceof ServerPlayer player && PLANS.peek(player.getUUID()) != null) {
            bobber.modifiers.addFirst(SelectedCatch.INSTANCE);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        PLANS.clear(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) {
        PLANS.reset();
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var root = literal("sctk").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        root.then(literal("rod").then(argument("item", IdentifierArgument.id())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(
                        BuiltInRegistries.ITEM.stream().filter(i -> i.builtInRegistryHolder().is(SCTags.RODS))
                                .map(BuiltInRegistries.ITEM::getKey), builder))
                .executes(TestKit::rod)));
        for (String action : new String[]{"next", "lock", "play"}) {
            root.then(literal(action).then(argument("fish", ResourceArgument.resource(event.getBuildContext(), Starcatcher.FISH_REGISTRY_KEY))
                    .executes(ctx -> fish(ctx, action))));
        }
        root.then(literal("clear").executes(ctx -> {
            var player = ctx.getSource().getPlayerOrException();
            PLANS.clear(player.getUUID());
            return report(player, "plan=natural");
        }));
        root.then(literal("status").executes(ctx -> {
            var player = ctx.getSource().getPlayerOrException();
            var plan = PLANS.peek(player.getUUID());
            return report(player, plan == null ? "plan=natural" :
                    "plan=" + (plan.repeat() ? "lock" : "next") + " fish=" + plan.fish());
        }));
        var env = literal("env");
        for (String preset : new String[]{"day", "night", "clear", "rain", "thunder"}) {
            env.then(literal(preset).executes(ctx -> environment(ctx.getSource(), preset)));
        }
        event.getDispatcher().register(root.then(env));
    }

    private static int rod(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        var player = ctx.getSource().getPlayerOrException();
        var id = IdentifierArgument.getId(ctx, "item");
        var item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null || !item.builtInRegistryHolder().is(SCTags.RODS))
            return fail(ctx.getSource(), "invalid_rod=" + id);
        if (player.getInventory().getFreeSlot() < 0 || !player.getInventory().add(item.getDefaultInstance()))
            return fail(ctx.getSource(), "inventory_full");
        return report(player, "rod=" + id);
    }

    private static int fish(CommandContext<CommandSourceStack> ctx, String action) throws CommandSyntaxException {
        var player = ctx.getSource().getPlayerOrException();
        var id = ResourceArgument.getResource(ctx, "fish", Starcatcher.FISH_REGISTRY_KEY).key().identifier();
        var fish = FishApi.getRegistry(player.level()).getValue(id);
        if (fish == null) return fail(ctx.getSource(), "unknown_fish=" + id);
        if (action.equals("play")) {
            if (!player.getMainHandItem().is(SCTags.RODS)) return fail(ctx.getSource(), "hold_rod_in_main_hand");
            if (!HAS_MINIGAME_API) return legacyPlay(ctx.getSource(), player, fish, id);
            return ModernGame.start(ctx.getSource(), player, fish, id);
        }
        PLANS.set(player.getUUID(), id, action.equals("lock"));
        return report(player, "plan=" + action + " fish=" + id);
    }

    private static final boolean HAS_MINIGAME_API = hasMinigameApi();

    private static boolean hasMinigameApi() {
        try {
            FishApi.class.getMethod("isInMinigame", ServerPlayer.class);
            return true;
        } catch (NoSuchMethodException legacy) {
            return false;
        }
    }

    // SC3 and SC4 open the game with a packet. A real cast would receive
    // the result, so refuse to start while the player has a bobber.
    private static int legacyPlay(CommandSourceStack source, ServerPlayer player, FishProperties fish, Identifier id) {
        if (!SCDataAttachments.get(player, SCDataAttachments.FISHING_BOB).isEmpty())
            return fail(source, "reel_in_first");
        try {
            var packet = CBFishingStartedPayload.class
                    .getConstructor(FishProperties.class, MaybeStack.class, MaybeStack.class)
                    .newInstance(fish, MaybeStack.EMPTY, new MaybeStack(player.getMainHandItem()));
            PacketDistributor.sendToPlayer(player, packet);
            return report(player, "play=" + id + " result=unavailable");
        } catch (ReflectiveOperationException | LinkageError ex) {
            return fail(source, "unsupported_minigame");
        }
    }

    // Keep all references to MinigameResult out of classes loaded on SC3/4.
    private static final class ModernGame {
        static int start(CommandSourceStack source, ServerPlayer player, FishProperties fish, Identifier id) {
            if (FishApi.isInMinigame(player)) return fail(source, "already_playing");
            var run = java.util.UUID.randomUUID();
            LOGGER.info("SCTK_TEST start={} fish={}", run, id);
            FishApi.startMinigame(player, fish, java.util.List.of(), result -> {
                String summary = "fish=" + id + " completed=" + result.completed() + " canceled=" + result.canceled()
                        + " hits=" + result.hits() + " perfect=" + result.perfectCatch();
                LOGGER.info("SCTK_TEST result={} {}", run, summary);
                report(player, "result=" + run + " " + summary);
            });
            return report(player, "play=" + id + " run=" + run);
        }
    }

    private static int environment(CommandSourceStack source, String preset) {
        var server = source.getServer();
        switch (preset) {
            case "day", "night" -> {
                var clock = source.getLevel().dimensionType().defaultClock();
                if (clock.isEmpty() || server.clockManager().moveToTimeMarker(clock.get(),
                        preset.equals("day") ? ClockTimeMarkers.DAY : ClockTimeMarkers.NIGHT)
                        == ServerClockManager.MoveResult.NO_TIME_MARKER_FOUND)
                    return fail(source, "no_time_marker=" + preset);
            }
            case "clear" -> server.setWeatherParameters(1200, 0, false, false);
            case "rain", "thunder" -> server.setWeatherParameters(0, 1200, true, preset.equals("thunder"));
            default -> throw new IllegalArgumentException(preset);
        }
        source.sendSuccess(() -> Component.literal("[SCTK] env=" + preset), true);
        return 1;
    }

    static int report(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal("[SCTK] " + message));
        return 1;
    }

    private static int fail(CommandSourceStack source, String reason) {
        source.sendFailure(Component.literal("[SCTK] error=" + reason));
        return 0;
    }
}
