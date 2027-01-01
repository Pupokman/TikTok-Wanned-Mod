package app.revanced.patches.tiktok.misc.settings

import app.revanced.patcher.extensions.*
import app.revanced.patcher.firstMethod
import app.revanced.patcher.immutableClassDef
import app.revanced.patcher.patch.bytecodePatch
import app.revanced.patches.tiktok.misc.extension.sharedExtensionPatch
import app.revanced.util.addInstructionsAtControlFlowLabel
import app.revanced.util.getReference
import app.revanced.util.indexOfFirstInstruction
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference

private const val EXTENSION_CLASS_DESCRIPTOR =
    "Lapp/revanced/extension/tiktok/settings/TikTokActivityHook;"

val settingsPatch = bytecodePatch(
    name = "Settings",
    description = "Adds Wanned Menu on Home long press, in the profile menu and in settings.",
) {
    dependsOn(sharedExtensionPatch)

    compatibleWith(
        "com.ss.android.ugc.trill",
        "com.zhiliaoapp.musically",
    )

    apply {
        // Resolve the Home-only icon factory from the protocol. Other tabs share its
        // superclass, so changing the common View class would hijack every long press.
        val home = classDefs.firstOrNull {
            it.type == "Lcom/ss/android/ugc/aweme/homepage/ui/view/tab/bottom/hometab/HomeTabProtocol;"
        }
        if (home != null) {
            val factoryType = home.methods.firstNotNullOfOrNull { method ->
                if (method.parameterTypes.isNotEmpty() || method.name == "<init>") null
                else method.implementation?.instructions?.firstOrNull {
                    it.opcode == Opcode.NEW_INSTANCE &&
                        it.getReference<TypeReference>()?.type != method.returnType
                }?.getReference<TypeReference>()?.type
            }
            val factory = classDefs.firstOrNull { it.type == factoryType }
            val create = factory?.methods?.singleOrNull { method ->
                method.returnType == "Landroid/view/View;" && method.parameterTypes.size == 2 &&
                    method.implementation?.instructions?.any {
                        it.getReference<MethodReference>()?.name == "setSelected"
                    } == true
            }
            if (factory != null && create != null) {
                factory.firstMethod(create).apply {
                    val exit = instructions.withIndex().single { it.value.opcode == Opcode.RETURN_OBJECT }
                    val view = (exit.value as OneRegisterInstruction).registerA
                    addInstructionsAtControlFlowLabel(
                        exit.index,
                        "invoke-static/range {v$view .. v$view}, $EXTENSION_CLASS_DESCRIPTOR->attachHome(Landroid/view/View;)V",
                    )
                }
                println("Wanned Menu Home long press installed")
            }
        }

        // Keep the settings entry as a fallback for other versions / profile layouts.
        val profile = classDefs.firstOrNull {
            it.type == "Lcom/ss/android/ugc/profile/business/profile/menu/ProfilePageMenuFragment;"
        }
        val onView = profile?.methods?.firstOrNull {
            it.name == "onViewCreated" && it.returnType == "V" &&
                it.parameterTypes.joinToString("") == "Landroid/view/View;Landroid/os/Bundle;"
        }
        if (profile != null && onView != null) {
            profile.firstMethod(onView).addInstruction(
                0,
                "invoke-static/range {p1 .. p1}, $EXTENSION_CLASS_DESCRIPTOR->attachMenu(Landroid/view/View;)V",
            )
            println("Wanned Menu profile shortcut installed")
        }

        val initializeSettingsMethodDescriptor =
            "$EXTENSION_CLASS_DESCRIPTOR->initialize(" +
                "Lcom/bytedance/ies/ugc/aweme/commercialize/compliance/personalization/AdPersonalizationActivity;" +
                ")Z"

        val createSettingsEntryMethodDescriptor =
            "$EXTENSION_CLASS_DESCRIPTOR->createSettingsEntry(" +
                "Ljava/lang/String;" +
                "Ljava/lang/String;" +
                ")Ljava/lang/Object;"

        fun String.toClassName() = substring(1, this.length - 1).replace("/", ".")

        // Find the class name of classes which construct a settings entry
        val settingsButtonClass = settingsEntryMethod.immutableClassDef.type.toClassName()
        val settingsButtonInfoClass = settingsEntryInfoMethod.immutableClassDef.type.toClassName()

        // Create a settings entry for Wanned Menu and add it to the settings page as the
        // FIRST item, so it is immediately visible when the page opens.
        //
        // On TikTok 45.5.x the settings UI no longer exposes a `headerUnit` field. Instead each
        // `*Page` (here `AboutPage.onViewCreated`) populates a shared "unit manager" by repeatedly
        // calling `<this>.getManager()` (an obfuscated no-arg getter returning the manager type)
        // followed by `manager.add(unit)` (a one-arg `void` call), and finishing with a no-arg
        // `void` commit. We derive these obfuscated members from the bytecode itself (so we never
        // hardcode the rename-churned names), then inject one get-manager + add pair for the
        // Wanned Menu entry right before the FIRST get-manager — making it the first unit added.
        addSettingsEntryMethod.apply {
            val pageClass = definingClass

            // The get-manager call: first `invoke-virtual {this}` on a method declared by the page
            // class that takes no parameters and returns a reference type (the unit manager). This
            // is the start of the add section, so we inject right here to land the entry first.
            val getManagerIndex = indexOfFirstInstruction {
                opcode == Opcode.INVOKE_VIRTUAL &&
                    getReference<MethodReference>()?.let { ref ->
                        ref.definingClass == pageClass &&
                            ref.parameterTypes.isEmpty() &&
                            ref.returnType.startsWith("L")
                    } == true
            }
            val getManager = getInstruction(getManagerIndex)
            val managerType = getManager.getReference<MethodReference>()!!.returnType

            // The first add-unit call: first `invoke-virtual` on the manager type taking a single
            // parameter (the unit) and returning void.
            val addEntryIndex = indexOfFirstInstruction(getManagerIndex) {
                opcode == Opcode.INVOKE_VIRTUAL &&
                    getReference<MethodReference>()?.let { ref ->
                        ref.definingClass == managerType &&
                            ref.parameterTypes.size == 1 &&
                            ref.returnType == "V"
                    } == true
            }
            val addEntry = getInstruction(addEntryIndex)

            // `this` is the receiver of the get-manager we inject in front of.
            val thisRegister = getInstruction<FiveRegisterInstruction>(getManagerIndex).registerC

            // The first add's two operands (its manager and unit registers) are written by the
            // original get-manager + field-load that immediately follow our injection point, so
            // they are dead going in and safe to reuse as scratch without disturbing `this`.
            val firstAdd = getInstruction<FiveRegisterInstruction>(addEntryIndex)
            val managerRegister = firstAdd.registerC
            val entryRegister = firstAdd.registerD

            // If createSettingsEntry returns null (e.g. a future ExposeItem signature change it
            // can't satisfy), skip the add so the host page still renders its own rows instead of
            // failing to build the unit list.
            addInstructionsWithLabels(
                getManagerIndex,
                """
                    const-string v$entryRegister, "$settingsButtonClass"
                    const-string v$managerRegister, "$settingsButtonInfoClass"
                    invoke-static {v$entryRegister, v$managerRegister}, $createSettingsEntryMethodDescriptor
                    move-result-object v$entryRegister
                    if-eqz v$entryRegister, :revanced_skip_entry
                    check-cast v$entryRegister, ${settingsEntryMethod.immutableClassDef.type}
                    invoke-virtual {v$thisRegister}, ${getManager.getReference<MethodReference>()}
                    move-result-object v$managerRegister
                    invoke-virtual {v$managerRegister, v$entryRegister}, ${addEntry.getReference<MethodReference>()}
                """,
                ExternalLabel("revanced_skip_entry", getInstruction(getManagerIndex)),
            )
        }

        // Initialize the settings menu once the replaced setting entry is clicked.
        adPersonalizationActivityOnCreateMethod.apply {
            val initializeSettingsIndex = indexOfFirstInstruction(Opcode.INVOKE_SUPER) + 1

            val thisRegister = getInstruction<FiveRegisterInstruction>(initializeSettingsIndex - 1).registerC
            val usableRegister = implementation!!.registerCount - parameters.size - 2

            addInstructionsWithLabels(
                initializeSettingsIndex,
                """
                    invoke-static { v$thisRegister }, $initializeSettingsMethodDescriptor
                    move-result v$usableRegister
                    if-eqz v$usableRegister, :do_not_open
                    return-void
                """,
                ExternalLabel("do_not_open", getInstruction(initializeSettingsIndex)),
            )
        }
    }
}
