package dev.starcatchertestkit;

import com.wdiscute.starcatcher.Starcatcher;
import com.wdiscute.starcatcher.fish.FishApi;
import com.wdiscute.starcatcher.fish.FishProperties;
import com.wdiscute.starcatcher.guide.FishingGuideScreen;
import com.wdiscute.starcatcher.guide.IsolatedFPScreen;
import com.wdiscute.starcatcher.guide.SettingsScreen;
import com.wdiscute.starcatcher.minigame.FishingMinigameScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import java.lang.reflect.Method;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

@EventBusSubscriber(modid = TestKit.ID, value = Dist.CLIENT)
public final class ClientTools {
    private static final String AFS = "com.autofishs.client.";
    private static Runnable pending;
    private static Method state;
    private static String previous;

    @SubscribeEvent
    public static void register(RegisterClientCommandsEvent event) {
        var root = literal("sctkview");
        root.then(literal("guide").executes(ctx -> {
            pending = () -> {
                try {
                    FishingGuideScreen.open(BlockPos.ZERO, null);
                } catch (NoSuchMethodError older) {
                    try {
                        Minecraft.getInstance().setScreen(FishingGuideScreen.class
                                .getConstructor(boolean.class, com.wdiscute.starcatcher.data.SignedGuide.class)
                                .newInstance(false, null));
                    } catch (ReflectiveOperationException ex) {
                        error("unsupported_guide");
                    }
                }
            };
            return 1;
        }));
        root.then(literal("settings").executes(ctx -> openHostScreen(null)));
        root.then(literal("fish").then(argument("fish", ResourceArgument.resource(event.getBuildContext(), Starcatcher.FISH_REGISTRY_KEY))
                .executes(ctx -> {
                    var id = ResourceArgument.getResource(ctx, "fish", Starcatcher.FISH_REGISTRY_KEY).key().location();
                    var fish = FishApi.getRegistry(Minecraft.getInstance().level).get(id);
                    if (fish == null) return error("unknown_fish=" + id);
                    return openHostScreen(fish);
                })));
        if (ModList.get().isLoaded("autofishs")) {
            root.then(literal("afs")
                    .then(literal("settings").executes(ctx -> openAssist("AutoFishSConfigScreen")))
                    .then(literal("blacklist").executes(ctx -> openAssist("BlacklistScreen")))
                    .then(literal("watch").executes(ctx -> watch()))
                    .then(literal("stop").executes(ctx -> {
                        stopWatching();
                        tell("watch=off");
                        return 1;
                    })));
        }
        event.getDispatcher().register(root);
    }

    // SC6 added a parent to settings and a flag to the isolated fish page.
    private static int openHostScreen(FishProperties fish) {
        try {
            try {
                return open(fish != null
                        ? IsolatedFPScreen.class.getConstructor(FishProperties.class, Screen.class, boolean.class)
                                .newInstance(fish, null, false)
                        : SettingsScreen.class.getConstructor(Screen.class).newInstance((Screen) null));
            } catch (NoSuchMethodException older) {
                return open(fish != null
                        ? IsolatedFPScreen.class.getConstructor(FishProperties.class, Screen.class).newInstance(fish, null)
                        : SettingsScreen.class.getConstructor().newInstance());
            }
        } catch (ReflectiveOperationException | LinkageError ex) {
            return error("unsupported_screen=" + (fish == null ? "settings" : "fish"));
        }
    }

    private static int openAssist(String name) {
        try {
            return open(Class.forName(AFS + name).asSubclass(Screen.class)
                    .getConstructor(Screen.class).newInstance((Screen) null));
        } catch (ReflectiveOperationException | ClassCastException | LinkageError ex) {
            return error("unsupported_autofishs_screen=" + name);
        }
    }

    private static int open(Screen screen) {
        // Chat closes its own screen after command execution.
        pending = () -> Minecraft.getInstance().setScreen(screen);
        return 1;
    }

    private static int watch() {
        try {
            state = Class.forName(AFS + "MinigameAutoHitHandler").getMethod("assistState");
            previous = null;
            tell("watch=on");
            return 1;
        } catch (ReflectiveOperationException | LinkageError ex) {
            stopWatching();
            return error("unsupported_autofishs_state");
        }
    }

    private static void stopWatching() {
        state = null;
        previous = null;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        pending = null;
        stopWatching();
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (pending != null) {
            var action = pending;
            pending = null;
            action.run();
        }
        if (state == null) return;
        try {
            String current = "IDLE";
            if (mc.screen instanceof FishingMinigameScreen screen) {
                current = state.invoke(null) + " screen=" + (screen.isSettingsScreen() ? "preview" : "minigame")
                        + " item=" + BuiltInRegistries.ITEM.getKey(screen.itemBeingFished.getItem());
            }
            if (!current.equals(previous)) {
                tell("afs=" + current);
                previous = current;
            }
        } catch (ReflectiveOperationException | LinkageError ex) {
            stopWatching();
            error("autofishs_read_failed");
        }
    }

    private static void tell(String text) {
        Minecraft.getInstance().player.sendSystemMessage(Component.literal("[SCTK] " + text));
    }

    private static int error(String reason) {
        tell("error=" + reason);
        return 0;
    }
}
