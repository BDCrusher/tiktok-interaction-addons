package app.bdcrusher.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.*
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.morphe.patcher.util.proxy.mutableTypes.MutableField
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.smali.ExternalLabel
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.iface.instruction.*
import com.android.tools.smali.dexlib2.iface.reference.*
import com.android.tools.smali.dexlib2.immutable.ImmutableField
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod

private const val UI = "Lapp/morphe/extension/tiktok/settings/preference/"
private const val SECTION = "${UI}TikTokPreferenceFragment\$Section;"
private const val GROUP = "${UI}SettingsHomePage\$Group;"
private const val ICON = "${UI}SettingsMenuPreference\$Icon;"
private const val MENU = "${UI}SettingsMenuPreference;"
private const val HUB = "Lapp/bdcrusher/runtime/SettingsHub;"
private const val CATEGORY = "Landroid/preference/PreferenceCategory;"
private const val SCREEN = "Landroid/preference/PreferenceScreen;"
private const val CONTEXT = "Landroid/content/Context;"
private const val OWN_SECTION = "$SECTION->BDCRUSHER:$SECTION"

private fun MutableClass.settingsMethod(name: String, result: String, vararg arguments: String): MutableMethod =
    methods.singleOrNull {
        it.name == name && it.returnType == result &&
            it.parameterTypes.map(CharSequence::toString) == arguments.toList()
    } ?: throw PatchException("Unsupported HushFeed 0.91.0 settings method: $type->$name")

private fun Instruction.settingsReference() = (this as? ReferenceInstruction)?.reference

/** Unnamed dependency: injected once, not a third selectable patch. */
internal val settingsHubPatch = bytecodePatch {
    extendWith("extensions/settings.mpe")
    execute {
        if (packageMetadata.versionName != "48.4.2" || packageMetadata.versionCode != "2024804020")
            throw PatchException("TikTok Interaction Add-ons requires original TikTok 48.4.2 (2024804020).")
        val native="LX/0l3R;"
        val haptic=classDefByOrNull(native) ?: throw PatchException("Native Favorites feedback class missing")
        if(haptic.methods.none {it.name=="<init>" && it.parameterTypes==listOf("Landroid/content/Context;")}
            || haptic.methods.none {it.name=="LIZ" && it.parameterTypes==listOf("I") && it.returnType=="V"})
            throw PatchException("Native Favorites feedback fingerprint failed")
        val type="Lapp/bdcrusher/runtime/NativeUiBridge;"
        val clazz=mutableClassDefBy(type); val old=clazz.methods.single{it.name=="haptic"}
        val method=MutableMethod(ImmutableMethod(type,old.name,old.parameters,old.returnType,old.accessFlags,
            old.annotations,old.hiddenApiRestrictions,MutableMethodImplementation(3)))
        method.addInstructions(0,"""
            new-instance v0, $native
            invoke-direct {v0, p0}, $native-><init>(Landroid/content/Context;)V
            const/4 v1, 0x0
            invoke-virtual {v0, v1}, $native->LIZ(I)V
            return-void
        """.trimIndent())
        clazz.methods.remove(old); clazz.methods.add(method)
    }

    finalize {
        val section = mutableClassDefByOrNull(SECTION)
            ?: throw PatchException("BDCrusher's Settings requires compatible HushFeed Settings selected in the same run.")
        val group = mutableClassDefByOrNull(GROUP)
            ?: throw PatchException("HushFeed settings groups are missing.")
        val index = mutableClassDefByOrNull("${UI}SettingsPageIndex;")
            ?: throw PatchException("HushFeed settings index is missing.")
        val reset = mutableClassDefByOrNull("${UI}SettingsPageReset;")
            ?: throw PatchException("HushFeed settings reset is missing.")
        installSection(section)
        appendToAppGroup(group)
        index.settingsMethod("createCategory", CATEGORY, CONTEXT, SCREEN, SECTION).apply {
            val code = implementation ?: throw PatchException("Missing HushFeed category factory")
            if (code.registerCount != 4 || accessFlags and AccessFlags.STATIC.value == 0)
                throw PatchException("Unsupported HushFeed category factory registers")
            addInstructionsWithLabels(0, """
                sget-object v0, $OWN_SECTION
                if-ne p2, v0, :stock
                invoke-static {p0, p1}, $HUB->createCategory($CONTEXT$SCREEN)$CATEGORY
                move-result-object v0
                return-object v0
            """, ExternalLabel("stock", code.instructions.first()))
        }
        reset.settingsMethod("reset", "V", "Landroid/app/Activity;", MENU, SECTION).apply {
            val code = implementation ?: throw PatchException("Missing HushFeed page reset")
            if (code.registerCount != 8 || accessFlags and AccessFlags.STATIC.value == 0)
                throw PatchException("Unsupported HushFeed page reset registers")
            addInstructionsWithLabels(0, """
                sget-object v0, $OWN_SECTION
                if-ne p2, v0, :stock
                invoke-static {p0, p1}, $HUB->reset(${CONTEXT}Landroid/preference/PreferenceGroup;)V
                return-void
            """, ExternalLabel("stock", code.instructions.first()))
        }

        for (type in listOf(HUB, "Lapp/bdcrusher/runtime/PopupStyle;")) {
            for (method in classDefBy(type).methods) for (insn in method.implementation?.instructions ?: emptyList()) {
                val ref = insn.settingsReference() as? MethodReference ?: continue
                if (!ref.definingClass.startsWith("Lapp/morphe/")) continue
                val owner = classDefByOrNull(ref.definingClass)
                val target = owner?.methods?.singleOrNull {
                    it.name == ref.name && it.parameterTypes.map(CharSequence::toString) ==
                        ref.parameterTypes.map(CharSequence::toString) && it.returnType == ref.returnType
                }
                if (owner == null || owner.accessFlags and AccessFlags.PUBLIC.value == 0 ||
                    target == null || target.accessFlags and AccessFlags.PUBLIC.value == 0)
                    throw PatchException("Unsupported public HushFeed settings contract: $ref")
            }
        }
    }
}

/** Append the enum value before Java caches the enum universe for its EnumMap/EnumSet. */
private fun installSection(section: MutableClass) {
    val ordinal = 15
    val enumFlags = AccessFlags.STATIC.value or AccessFlags.FINAL.value or AccessFlags.ENUM.value
    if (section.superclass != "Ljava/lang/Enum;" || section.fields.count { it.accessFlags and enumFlags == enumFlags } != ordinal ||
        section.fields.any { it.name == "BDCRUSHER" })
        throw PatchException("Unsupported HushFeed section enum or add-on selected twice")
    val constructor = section.settingsMethod("<init>", "V", "Ljava/lang/String;", "I",
        "Ljava/lang/String;", "Ljava/lang/String;", ICON)
    val init = section.settingsMethod("<clinit>", "V")
    val values = section.settingsMethod("\$values", "[$SECTION")
    val initCode = init.implementation!!.instructions
    val at = initCode.indexOfFirst {
        (it.settingsReference() as? MethodReference)?.let { ref ->
            ref.definingClass == SECTION && ref.name == values.name && ref.returnType == values.returnType
        } == true
    }
    val valueCode = values.implementation!!.instructions
    val first = valueCode.firstOrNull() as? NarrowLiteralInstruction
    if (at < 1 || init.implementation!!.registerCount != 12 ||
        initCode[at - 1].settingsReference().toString() != "$SECTION->BACKUP:$SECTION" ||
        values.implementation!!.registerCount != 3 || first?.narrowLiteral != ordinal ||
        (first as? OneRegisterInstruction)?.registerA != 0 ||
        valueCode.size != 2 + ordinal * 3 + 1 ||
        valueCode.last().opcode != Opcode.RETURN_OBJECT ||
        (valueCode.last() as? OneRegisterInstruction)?.registerA != 0)
        throw PatchException("Unsupported HushFeed section enum initializer")

    section.fields.add(MutableField(ImmutableField(SECTION, "BDCRUSHER", SECTION,
        enumFlags, null, emptySet(), emptySet())))
    init.addInstructions(at, """
        new-instance v0, $SECTION
        const-string v1, "BDCRUSHER"
        const/16 v2, $ordinal
        const-string v3, "BDCrusher's Settings"
        const-string v4, "Favorites and sound controls"
        sget-object v5, $ICON->LAYOUT:$ICON
        invoke-direct/range {v0 .. v5}, $SECTION-><init>(${constructor.parameterTypes.joinToString("")})V
        sput-object v0, $OWN_SECTION
    """)
    values.replaceInstruction(0, "const/16 v0, ${ordinal + 1}")
    values.addInstructions(valueCode.lastIndex, """
        sget-object v1, $OWN_SECTION
        const/16 v2, $ordinal
        aput-object v1, v0, v2
    """)
}

/** The host's category rows, grid tiles and chips all share this group ordering. */
private fun appendToAppGroup(group: MutableClass) {
    val init = group.settingsMethod("<clinit>", "V")
    val code = init.implementation!!.instructions
    val app = code.indexOfFirst { (it.settingsReference() as? StringReference)?.string == "APP" }
    val array = app - 9
    val newArray = code.getOrNull(array) as? TwoRegisterInstruction
    val ctor = code.getOrNull(app + 2) as? FiveRegisterInstruction
    if (init.implementation!!.registerCount != 9 || newArray?.opcode != Opcode.NEW_ARRAY ||
        newArray.registerA != 2 || newArray.registerB != 7 ||
        newArray.settingsReference().toString() != "[$SECTION" ||
        code.getOrNull(array + 1)?.settingsReference().toString() != "$SECTION->BEHAVIOR:$SECTION" ||
        code.getOrNull(app - 2)?.settingsReference().toString() != "$SECTION->BACKUP:$SECTION" ||
        ctor?.registerCount != 5 || ctor.registerE != 7 || ctor.registerG != 2 ||
        ctor.settingsReference().toString() != "$GROUP-><init>(Ljava/lang/String;ILjava/lang/String;[$SECTION)V")
        throw PatchException("Unsupported HushFeed App group enum initializer")

    init.addInstructions(app, """
        sget-object v3, $OWN_SECTION
        aput-object v3, v2, v7
    """)
    init.replaceInstruction(array, "new-array v2, v3, [$SECTION")
    init.addInstructions(array, "const/4 v3, 0x5")
}
