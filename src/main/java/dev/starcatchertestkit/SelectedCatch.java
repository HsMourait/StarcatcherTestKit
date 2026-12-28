package dev.starcatchertestkit;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import com.wdiscute.starcatcher.bobentity.FishingBobEntity;
import com.wdiscute.starcatcher.fish.FishApi;
import com.wdiscute.starcatcher.fish.FishProperties;
import com.wdiscute.starcatcher.modifiers.catchmodifiers.AbstractCatchModifier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** A transient modifier on the server bobber only. Never written to the rod. */
final class SelectedCatch extends AbstractCatchModifier {
    static final SelectedCatch INSTANCE = new SelectedCatch();
    private static final MapCodec<SelectedCatch> CODEC = MapCodec.unit(INSTANCE);
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(TestKit.ID, "selected_catch");

    private SelectedCatch() {
        super(null);
    }

    @Override public ResourceLocation getIdentifier() { return ID; }
    @Override public MapCodec<SelectedCatch> getCodec() { return CODEC; }

    @Override
    public Pair<FishProperties, ResourceLocation> forceSelectFish(FishingBobEntity bobber) {
        if (!(bobber.player instanceof ServerPlayer player)) return null;
        var id = TestKit.PLANS.select(player.getUUID());
        if (id == null) return null;
        var fish = FishApi.getRegistry(bobber.level()).get(id);
        if (fish == null) {
            TestKit.PLANS.clear(player.getUUID());
            TestKit.report(player, "missing=" + id + " fallback=natural");
            return null;
        }
        TestKit.report(player, "selected=" + id);
        return Pair.of(fish, id);
    }
}
