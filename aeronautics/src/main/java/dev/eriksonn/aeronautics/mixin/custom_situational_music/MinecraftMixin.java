package dev.eriksonn.aeronautics.mixin.custom_situational_music;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.eriksonn.aeronautics.api.CustomSituationalMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Replaces the vanilla GAME music choice with the aeronautics situational music.
 *
 * <p>NOTE: this mixin deliberately avoids {@code @Shadow LocalPlayer player}. Shadowing a client
 * player type makes Mixin resolve {@code LocalPlayer} while the configs are being prepared, which
 * loads {@code AbstractClientPlayer} before Flywheel's accessor mixin can be applied (authlib-injector
 * transforms that class eagerly, so the mixin then fails with MixinTargetAlreadyLoadedException).
 */
@Mixin(Minecraft.class)
public class MinecraftMixin {

	@WrapOperation(method = "getSituationalMusic", at = @At(value = "FIELD", target = "Lnet/minecraft/sounds/Musics;GAME:Lnet/minecraft/sounds/Music;", opcode = 178))
	private Music aeronautics$getSituationalMusic(final Operation<Music> original) {
		Music music = original.call();
		// NOTE: pass "this" as Object; naming Minecraft#player here would resolve LocalPlayer (and with
		// it AbstractClientPlayer) while Mixin is still selecting configs.
		final Music customMusic = CustomSituationalMusic.getSituationalMusic(this);

		if (customMusic != null) {
			music = customMusic;
		}
		return music;
	}
}

