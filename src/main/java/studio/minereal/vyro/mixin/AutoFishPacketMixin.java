package studio.minereal.vyro.mixin;

import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.minereal.vyro.AutoFish;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class AutoFishPacketMixin {
    @Inject(method = "onPlaySound", at = @At("HEAD"))
    private void vyro$onPlaySound(PlaySoundS2CPacket packet, CallbackInfo ci) {
        AutoFish.onPlaySound(packet);
    }
}
