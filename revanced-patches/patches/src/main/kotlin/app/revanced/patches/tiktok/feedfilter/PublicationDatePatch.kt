package app.revanced.patches.tiktok.feedfilter

import app.revanced.patcher.extensions.addInstructions
import app.revanced.patcher.extensions.instructions
import app.revanced.patcher.firstMethod
import app.revanced.patcher.patch.BytecodePatchContext
import app.revanced.util.getReference
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OffsetInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val MODEL = "Lcom/ss/android/ugc/aweme/feed/model/"
private const val AWEME = "${MODEL}Aweme;"
private const val PARAMS = "${MODEL}VideoItemParams;"
private const val HOOK = "Lapp/revanced/extension/tiktok/feedfilter/PublicationDateHook;"

/** Fill TikTok's native postTimeText. Never append to the nickname or mutate the post. */
internal fun BytecodePatchContext.addPublicationDate() {
    val vm = classDefs.single {
        it.type == "Lcom/ss/android/ugc/aweme/feed/assem/videoauthorinfo/VideoAuthorInfoVM;"
    }
    val bind = vm.methods.single {
        it.name == "paramSync2StateAccept" && it.parameterTypes.size == 2 &&
            it.parameterTypes.last().toString() == PARAMS
    }
    vm.firstMethod(bind).apply {
        val code = instructions.toList()
        val constructor = code.withIndex().single { (_, insn) ->
            insn.opcode == Opcode.INVOKE_DIRECT_RANGE && insn.getReference<MethodReference>()?.let {
                it.name == "<init>" && it.parameterTypes.joinToString("") ==
                    "Ljava/lang/String;IILkotlin/Pair;Ljava/lang/String;"
            } == true
        }
        val stateType = constructor.value.getReference<MethodReference>()!!.definingClass
        val state = this@addPublicationDate.classDefs.single { it.type == stateType }
        check(state.methods.any { method ->
            method.name == "toString" && method.implementation?.instructions?.any {
                it.getReference<StringReference>()?.string == ", postTimeText="
            } == true
        }) { "Could not verify the author's postTimeText field" }

        val range = constructor.value as RegisterRangeInstruction
        val date = range.startRegister + range.registerCount - 1
        val end = constructor.index
        // The two paths below converge immediately on getClass, allocation, Pair move,
        // constructor and return. v0 and v1 are dead on both paths. p2 is VideoItemParams.
        check(range.startRegister >= 2 && date < implementation!!.registerCount - 3)
        check(code[end - 3].getReference<MethodReference>()?.name == "getClass" &&
            code[end - 2].opcode == Opcode.NEW_INSTANCE &&
            (code[end - 1] as TwoRegisterInstruction).registerB >= 2 &&
            code[end + 1].opcode == Opcode.RETURN_OBJECT)
        val empty = end - 4
        check((code[empty] as NarrowLiteralInstruction).narrowLiteral == 0 &&
            (code[empty] as OneRegisterInstruction).registerA == date)
        val created = code.indexOfLast {
            it.getReference<MethodReference>()?.let { ref ->
                ref.definingClass == AWEME && ref.name == "getCreateTime" && ref.returnType == "J"
            } == true
        }
        check(created > end)
        val formatted = (created + 1 until code.lastIndex).single { index ->
            code[index].opcode == Opcode.MOVE_RESULT_OBJECT &&
                (code[index] as OneRegisterInstruction).registerA == date
        }
        val jump = code[formatted + 1]
        check(jump.opcode in setOf(Opcode.GOTO, Opcode.GOTO_16, Opcode.GOTO_32))
        check((jump as OffsetInstruction).codeOffset ==
            -code.subList(empty + 1, formatted + 1).sumOf { it.codeUnits }) {
            "Unexpected post time branch in TikTok author row"
        }

        // Other paths supply play counts or story annotations. Keep them untouched.
        // Insert after each write so branches from those other paths skip our code.
        for (slot in listOf(formatted, empty)) {
            addInstructions(slot + 1, """
                invoke-virtual/range {p2 .. p2}, $PARAMS->getAweme()$AWEME
                move-result-object v0
                move-object/from16 v1, v$date
                invoke-static {v0, v1}, $HOOK->label(${AWEME}Ljava/lang/String;)Ljava/lang/String;
                move-result-object v$date
            """)
        }
        println("Wanned publication date installed in native postTimeText")
    }
}
