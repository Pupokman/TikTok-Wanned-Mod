package app.revanced.patches.tiktok.playback

import app.revanced.com.android.tools.smali.dexlib2.mutable.MutableMethod
import app.revanced.patcher.extensions.*
import app.revanced.patcher.firstMethod
import app.revanced.patcher.patch.bytecodePatch
import app.revanced.patches.tiktok.misc.extension.sharedExtensionPatch
import app.revanced.patches.tiktok.misc.settings.settingsStatusLoadMethod
import app.revanced.util.addInstructionsAtControlFlowLabel
import app.revanced.util.getReference
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val HOOKS = "Lapp/revanced/extension/tiktok/playback/PlaybackHooks;"
private const val FEED = "Lcom/ss/android/ugc/aweme/feed/"
private const val VIDEO = "Lcom/ss/android/ugc/aweme/video/"

private fun Method.hasKey(key: String) = implementation?.instructions?.any {
    it.getReference<StringReference>()?.string == key
} == true

private fun MutableMethod.wrapReturns(hook: String) {
    val type = returnType
    check(type == "I" || type == "Z")
    val exits = instructions.withIndex().filter { it.value.opcode == Opcode.RETURN }
    check(exits.isNotEmpty()) { "No return for $hook" }
    for ((index, insn) in exits.reversed()) {
        val reg = (insn as OneRegisterInstruction).registerA
        check(reg <= 15)
        addInstructionsAtControlFlowLabel(index, """
            invoke-static {v$reg}, $HOOKS->$hook($type)$type
            move-result v$reg
        """)
    }
}

val playbackTuningPatch = bytecodePatch(
    name = "Playback tuning beta",
    description = "Adds optional feed preloading, player and network controls with session counters.",
    use = false,
) {
    dependsOn(sharedExtensionPatch)
    compatibleWith("com.zhiliaoapp.musically")

    apply {
        val byType = classDefs.associateBy { it.type }
        fun method(owner: String, name: String, params: String, result: String): MutableMethod {
            val cls = byType.getValue(owner)
            val target = cls.methods.single {
                it.name == name && it.returnType == result && it.parameterTypes.joinToString("") == params
            }
            return cls.firstMethod(target)
        }

        method(VIDEO + "preload/model/PreloadTask;", "getVideoPreloadSize", "", "I").wrapReturns("preload")
        method(VIDEO + "simpreloader/PreloaderExperiment;", "EnginePreloaderConcurrentNumExperiment", "", "I")
            .wrapReturns("concurrency")
        for (owner in listOf("simplayer/PlayerExperimentImpl;", "simpreloader/VideoPreloadManagerConfigImpl;")) {
            val dash = method(VIDEO + owner, "isDashABREnabled", "", "Z")
            check(dash.hasKey("player_abr_enable"))
            dash.wrapReturns("dash")
        }

        // Obfuscated getters are identified by both their signature and config key.
        val candidates = byType.values.filter { it.type.startsWith("LX/") }
        fun getter(key: String, type: String): MutableMethod {
            val target = candidates.asSequence().flatMap { it.methods.asSequence() }.filter {
                it.returnType == type && it.parameterTypes.isEmpty() &&
                    (type == "I" || it.name == "invoke") && it.hasKey(key)
            }.single()
            return byType.getValue(target.definingClass).firstMethod(target)
        }
        getter("player_max_buffer_time", "I").wrapReturns("buffer")
        getter("max_medialoader_retry_count_exp", "Ljava/lang/Object;").apply {
            val box = instructions.withIndex().single {
                val ref = it.value.getReference<MethodReference>()
                ref?.definingClass == "Ljava/lang/Integer;" && ref.name == "valueOf"
            }
            val reg = (box.value as FiveRegisterInstruction).registerC
            addInstructionsAtControlFlowLabel(box.index, """
                invoke-static {v$reg}, $HOOKS->retries(I)I
                move-result v$reg
            """)
        }

        // Only adjust the builder argument inside the provider's QUIC-enabled branch.
        val cronet = byType.getValue("Lorg/chromium/CronetClient;")
        val init = cronet.methods.single { it.name == "tryCreateCronetEngine" && it.hasKey("isEnableQuic") }
        cronet.firstMethod(init).apply {
            val code = instructions.toList()
            val start = code.indexOfFirst { it.getReference<StringReference>()?.string == "isEnableQuic" }
            check(start >= 0)
            val call = (start + 1 until minOf(start + 18, code.size)).first { i ->
                val ref = code[i].getReference<MethodReference>()
                ref != null && ref.parameterTypes.joinToString("") == "Z" &&
                    ref.returnType == ref.definingClass && code[i - 1].opcode == Opcode.CONST_4
            }
            val reg = (code[call] as FiveRegisterInstruction).registerD
            check(reg == (code[call - 1] as OneRegisterInstruction).registerA)
            addInstructions(call, """
                invoke-static {v$reg}, $HOOKS->quic(Z)Z
                move-result v$reg
            """)
        }

        val panel = FEED + "panel/BaseListFragmentPanel;"
        method(panel, "onPreparePlay", "Ljava/lang/String;", "V")
            .addInstruction(0, "invoke-static {p1}, $HOOKS->prepare(Ljava/lang/String;)V")
        method(panel, "onRenderFirstFrame", "Ljava/lang/String;", "V")
            .addInstruction(0, "invoke-static {p1}, $HOOKS->frame(Ljava/lang/String;)V")

        val controller = byType.getValue(FEED + "controller/PlayerController;")
        // Both onBuffering overloads converge on this dispatcher in 48.4.2.
        val buffering = controller.methods.single { m ->
            m.parameterTypes.joinToString("") == "Ljava/lang/String;ZZ" && m.returnType == "V" &&
                m.implementation?.instructions?.any {
                    it.getReference<MethodReference>()?.name == "onBuffering"
                } == true
        }
        controller.firstMethod(buffering).addInstruction(0, "invoke-static/range {p2 .. p2}, $HOOKS->waiting(Z)V")
        method(controller.type, "onDecoderBuffering", "Z", "V")
            .addInstruction(0, "invoke-static {p1}, $HOOKS->decoding(Z)V")
        for ((event, count, hook) in listOf(Triple("onRetryOnError", 1, "retried"), Triple("onPlayFailed", 3, "failed"))) {
            val target = controller.methods.single { it.name == event && it.parameterTypes.size == count }
            controller.firstMethod(target).addInstruction(0, "invoke-static {}, $HOOKS->$hook()V")
        }
        settingsStatusLoadMethod.addInstruction(
            0, "invoke-static {}, Lapp/revanced/extension/tiktok/settings/SettingsStatus;->enablePlaybackTuning()V",
        )
    }
}
