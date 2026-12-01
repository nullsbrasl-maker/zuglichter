package de.pau.zuglichter.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import de.pau.zuglichter.client.FreieKamera;
import net.minecraft.client.player.LocalPlayer;

/**
 * Minecraft steuert die Figur nur, wenn die Kamera an ihr haengt. Waehrend der Free Cam
 * soll sie trotzdem mit WASD laufen und ihre Position an den Server senden.
 */
@Mixin(LocalPlayer.class)
public class LocalPlayerMixin {
    @Inject(method = "isControlledCamera", at = @At("HEAD"), cancellable = true)
    private void zuglichter$figurBleibtSteuerbar(CallbackInfoReturnable<Boolean> antwort) {
        if (FreieKamera.aktiv())
            antwort.setReturnValue(true);
    }
}
