package app.revanced.patches.tiktok.playback

import app.revanced.com.android.tools.smali.dexlib2.mutable.MutableMethod
import app.revanced.patcher.extensions.*
import app.revanced.patcher.firstMethod
import app.revanced.patcher.patch.bytecodePatch
import app.revanced.patches.tiktok.misc.extension.sharedExtensionPatch
import app.revanced.patches.tiktok.misc.settings.settingsStatusLoadMethod
import app.revanced.util.addInstructionsAtControlFlowLabel
import app.revanced.util.getReference
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val NET = "Lapp/revanced/extension/tiktok/playback/NetworkHooks;"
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

        getter("feed_jato_queue_buffer_opt", "Ljava/lang/Object;").apply {
            val box = instructions.withIndex().single {
                val ref = it.value.getReference<MethodReference>()
                ref?.definingClass == "Ljava/lang/Boolean;" && ref.name == "valueOf"
            }
            val reg = (box.value as FiveRegisterInstruction).registerC
            addInstructionsAtControlFlowLabel(box.index, """
                invoke-static {v$reg}, $NET->queue(Z)Z
                move-result v$reg
            """)
        }

        val media = "Lcom/ss/mediakit/medialoader/AVMDLDataLoader;"
        method(media, "setConfigureInternal", media.dropLast(1) + "Configure;", "V").apply {
            val read = instructions.withIndex().single {
                it.value.opcode == Opcode.IGET &&
                    it.value.getReference<FieldReference>()?.name == "mEnableTTQuicHeLoader"
            }
            check((instructions.toList()[read.index - 1] as NarrowLiteralInstruction).narrowLiteral == 7352)
            val reg = (read.value as TwoRegisterInstruction).registerA
            addInstructions(read.index + 1, """
                invoke-static {v$reg}, $NET->mediaQuic(I)I
                move-result v$reg
            """)
        }
        method(media, "setIntValue", "II", "V").addInstructions(0, """
            invoke-static/range {p1 .. p2}, $NET->mediaOption(II)I
            move-result p2
        """)
        method(media, "onLogInfo", "IIILjava/lang/String;", "V")
            .addInstruction(0, "invoke-static/range {p4 .. p4}, $NET->sample(Ljava/lang/String;)V")

        val model = "Lcom/ss/android/ugc/playerkit/simapicommon/model/"
        for (dimension in listOf("getVideoWidth", "getVideoHeight")) {
            method(model + "SimBitRate;", dimension, "", "I")
        }
        for ((owner, name, hook) in listOf(
            Triple("SimVideo", "getBitRate", "rates"),
            Triple("SimVideoUrlModel", "getBitRate", "rates"),
            Triple("SimUrlModel", "getUrlList", "links"),
        )) {
            val list = "Ljava/util/List;"
            method(model + owner + ";", name, "", list).apply {
                val exits = instructions.withIndex().filter { it.value.opcode == Opcode.RETURN_OBJECT }
                check(exits.isNotEmpty())
                for ((index, insn) in exits.reversed()) {
                    val reg = (insn as OneRegisterInstruction).registerA
                    addInstructionsAtControlFlowLabel(index, """
                        invoke-static/range {v$reg .. v$reg}, $NET->$hook($list)$list
                        move-result-object v$reg
                    """)
                }
            }
        }

        // Keep the explicit cellular Network path. The other two workers construct a
        // lookup context in v0. A null answer falls through the original lookup.
        for (worker in listOf("LocalDNS", "LocalDNSHosts")) {
            val cls = byType.getValue("Lcom/ss/mediakit/net/$worker\$1;")
            val target = cls.methods.single { m ->
                m.parameterTypes.isEmpty() && m.implementation?.instructions?.any {
                    it.opcode == Opcode.INVOKE_STATIC &&
                        it.getReference<MethodReference>()?.returnType == "[Ljava/net/InetAddress;"
                } == true
            }
            cls.firstMethod(target).apply {
                val code = instructions.toList()
                val call = code.withIndex().single {
                    it.value.opcode == Opcode.INVOKE_STATIC &&
                        it.value.getReference<MethodReference>()?.returnType == "[Ljava/net/InetAddress;"
                }
                val lookup = call.value as FiveRegisterInstruction
                val host = lookup.registerC
                val result = lookup.registerD
                val alloc = (call.index - 1 downTo call.index - 4).first { code[it].opcode == Opcode.NEW_INSTANCE }
                check(lookup.registerCount == 2 && host != result &&
                    (code[alloc] as OneRegisterInstruction).registerA == result &&
                    code[call.index + 1].opcode == Opcode.MOVE_RESULT_OBJECT &&
                    (code[call.index + 1] as OneRegisterInstruction).registerA == result &&
                    code[call.index + 2].getReference<FieldReference>()?.name == "mAddress")
                // LocalDNSHosts initializes a null array argument between new-instance
                // and <init>. The loop after mAddress reuses it. A DoH hit must also
                // initialize that register, or ART can reject the entire worker.
                val init = code[call.index - 1]
                check(init.opcode == Opcode.INVOKE_DIRECT &&
                    init.getReference<MethodReference>()?.name == "<init>" &&
                    (init as FiveRegisterInstruction).registerC == result)
                val setup = when (call.index - alloc) {
                    2 -> ""
                    3 -> {
                        val zero = code[alloc + 1]
                        check(zero.opcode == Opcode.CONST_4 && (zero as NarrowLiteralInstruction).narrowLiteral == 0)
                        val reg = (zero as OneRegisterInstruction).registerA
                        check(reg != result && reg != host && (init as FiveRegisterInstruction).registerE == reg)
                        "const/4 v$reg, 0x0"
                    }
                    else -> error("Unexpected lookup setup in $worker")
                }
                addInstructionsWithLabels(alloc, """
                    $setup
                    invoke-static {v$host}, $NET->resolve(Ljava/lang/String;)[Ljava/net/InetAddress;
                    move-result-object v$result
                    if-nez v$result, :rv_dns_done
                """, ExternalLabel("rv_dns_done", getInstruction(call.index + 2)))
            }
        }

        for ((name, hook) in listOf("onResume" to "resume", "onPause" to "pause")) {
            method(panel, name, "", "V").apply {
                check(implementation!!.registerCount > 1)
                addInstructions(0, """
                    invoke-virtual/range {p0 .. p0}, $panel->getActivity()Landroid/app/Activity;
                    move-result-object v0
                    invoke-static {v0}, $NET->$hook(Landroid/app/Activity;)V
                """)
            }
        }
        settingsStatusLoadMethod.addInstruction(
            0, "invoke-static {}, Lapp/revanced/extension/tiktok/settings/SettingsStatus;->enablePlaybackTuning()V",
        )
    }
}
