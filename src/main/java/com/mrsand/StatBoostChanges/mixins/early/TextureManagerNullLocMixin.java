package com.mrsand.StatBoostChanges.mixins.early;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mrsand.StatBoostChanges.util.AgentDebugLog;

import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.ResourceLocation;

/**
 * Debug + provisional guard: vanilla TextureManager NPEs when ResourceLocation is null
 * (seen via NEI SpawnerRenderer → RenderMillVillager with uninitialized texture).
 */
@Mixin(TextureManager.class)
public abstract class TextureManagerNullLocMixin {

	private static final int MAX_LOGS = 40;
	private static int bindNullLogs;
	private static int loadNullLogs;
	private static int bindNullHits;
	private static int loadNullHits;

	/** bindTexture — srg {@code func_110577_a} */
	@Inject(method = "func_110577_a", at = @At("HEAD"), cancellable = true)
	private void bvGuardBindTexture(ResourceLocation location, CallbackInfo ci) {
		if (location != null) {
			return;
		}
		bindNullHits++;
		// #region agent log
		if (bindNullLogs < MAX_LOGS) {
			bindNullLogs++;
			AgentDebugLog.log("H1-H2", "TextureManagerNullLocMixin.bind", "null_bindTexture",
					"{\"hits\":" + bindNullHits + ",\"method\":\"func_110577_a\",\"caller\":\""
							+ callerHint() + "\"}");
		}
		// #endregion
		// Provisional: skip null bind so render loop cannot spam ReportedException / freeze.
		ci.cancel();
	}

	/** loadTexture — srg {@code func_110579_a}; returns boolean → CallbackInfoReturnable */
	@Inject(method = "func_110579_a", at = @At("HEAD"), cancellable = true)
	private void bvGuardLoadTexture(ResourceLocation location, ITextureObject texture,
			CallbackInfoReturnable<Boolean> cir) {
		if (location != null) {
			return;
		}
		loadNullHits++;
		// #region agent log
		if (loadNullLogs < MAX_LOGS) {
			loadNullLogs++;
			AgentDebugLog.log("H2-H4", "TextureManagerNullLocMixin.load", "null_loadTexture",
					"{\"hits\":" + loadNullHits + ",\"method\":\"func_110579_a\",\"caller\":\""
							+ callerHint() + "\"}");
		}
		// #endregion
		cir.setReturnValue(Boolean.FALSE);
	}

	// #region agent log
	private static String callerHint() {
		try {
			StackTraceElement[] st = Thread.currentThread().getStackTrace();
			StringBuilder sb = new StringBuilder();
			int kept = 0;
			for (int i = 0; i < st.length && kept < 8; i++) {
				String cn = st[i].getClassName();
				if (cn == null) {
					continue;
				}
				if (cn.contains("TextureManagerNullLoc") || cn.contains("AgentDebugLog")
						|| cn.startsWith("java.") || cn.startsWith("sun.")
						|| cn.contains("spongepowered") || cn.contains("asm.")) {
					continue;
				}
				if (sb.length() > 0) {
					sb.append(" <- ");
				}
				String simple = cn;
				int dot = cn.lastIndexOf('.');
				if (dot >= 0) {
					simple = cn.substring(dot + 1);
				}
				sb.append(simple).append('.').append(st[i].getMethodName());
				kept++;
			}
			String out = sb.toString();
			if (out.length() > 500) {
				out = out.substring(0, 500);
			}
			return out.replace("\\", "\\\\").replace("\"", "'");
		} catch (Throwable t) {
			return "stack_fail";
		}
	}
	// #endregion
}
