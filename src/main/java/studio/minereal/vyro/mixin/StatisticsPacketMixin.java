package studio.minereal.vyro.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.StatisticsS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.minereal.vyro.StatisticsService;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class StatisticsPacketMixin {
    @Inject(method = "onStatistics", at = @At("TAIL"))
    private void vyro$afterStatistics(StatisticsS2CPacket packet, CallbackInfo ci) {
        StatisticsService.onStatisticsPacket(MinecraftClient.getInstance(), packet);
    }
}
