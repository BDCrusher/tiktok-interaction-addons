package app.collectionsaddon.patches
import app.morphe.patcher.Patcher
import app.morphe.patcher.PatcherConfig
import app.morphe.patcher.dex.DexVerifier
import app.morphe.patcher.dex.NoOpDexVerifier
import app.morphe.patcher.patch.loadPatchesFromJar
import app.morphe.patcher.patch.Patch
import java.net.URLClassLoader
import com.android.tools.smali.dexlib2.Opcodes
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.google.gson.GsonBuilder
import java.security.MessageDigest
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.ByteBuffer
import java.nio.file.Files

/** Local diagnostic: compile output only, never install or distribute the host APK. */
fun main(args: Array<String>) = runBlocking {
    val input = File(args[0]); val hush = File(args[1]); val addon = File(args[2]); val root = File(args[3]).apply { mkdirs() }
    val mode = args[4]; val order = args[5]; val label = args[6]
    require(label.matches(Regex("[A-Za-z0-9_-]+"))) { "Invalid verification label" }
    val loadedHushPatches = loadPatchesFromJar(setOf(hush))
        // External bundles can include patches exclusive to other apps. This diagnostic targets
    // the original global TikTok fixture; do not select patches for another app.
    val hushPatches = loadedHushPatches.filter { patch ->
        patch.compatibility?.any { it.packageName == null || it.packageName == "com.zhiliaoapp.musically" } ?: true
    }.toSet()
    fun loadAddon(): Set<Patch> {
        // Do not accidentally test the main-source classes on this diagnostic's own classpath.
        val loader = object : URLClassLoader(arrayOf(addon.toURI().toURL()), Patch::class.java.classLoader) {
            override fun loadClass(name: String, resolve: Boolean): Class<*> {
                if (!name.startsWith("app.collectionsaddon.patches.") && !name.startsWith("app.soundaddon.patches.") && !name.startsWith("app.bdcrusher.patches.")) return super.loadClass(name, resolve)
                synchronized(getClassLoadingLock(name)) {
                    val clazz = findLoadedClass(name) ?: findClass(name)
                    if (resolve) resolveClass(clazz)
                    return clazz
                }
            }
            override fun getResource(name: String) =
                if (name in setOf("extensions/collections.mpe", "extensions/sound.mpe", "extensions/settings.mpe")) findResource(name) else super.getResource(name)
        }
        val result = linkedSetOf<Patch>()
        if (!mode.startsWith("sound")) {
            val clazz = loader.loadClass("app.collectionsaddon.patches.CollectionsPatchKt")
            result.add(clazz.getMethod("getEnhancedCollectionsPatch").invoke(null) as Patch)
        }
        if (mode.startsWith("sound") || mode.startsWith("both")) {
            val clazz = loader.loadClass("app.soundaddon.patches.SoundPatchKt")
            result.add(clazz.getMethod("getSoundButtonActionsPatch").invoke(null) as Patch)
        }
        return result
    }
    val hushOnly = mode == "hush-only-progress"
    val addonPatches = if (hushOnly) emptySet() else loadAddon()
    if (!hushOnly) check(addonPatches.size == if(mode.startsWith("both")) 2 else 1)
    val coreNames = setOf("Settings", "Long-press controls", "Keep the Favorites tab", "Hide feed save button")
    val extendedNames = coreNames + setOf("AMOLED dark theme", "Remember clear display", "Change app name", "Look like the store app")
    val selectedHush = when (mode) {
        "missing", "sound-missing" -> emptySet()
        "sound-minimal", "collections-minimal" -> hushPatches.filter { it.name == "Settings" }.toSet()
        "defaults", "sound-defaults", "both-defaults" -> hushPatches.filter { it.default }.toSet()
        "both-all" -> hushPatches.filter { it.name != null }.toSet()
        "both-all-no-progress" -> hushPatches.filter { it.name != null && it.name != "Show the progress bar" }.toSet()
        "hush-only-progress" -> hushPatches.filter { it.name in setOf("Settings", "Show the progress bar") }.toSet()
        "amoled" -> hushPatches.filter { it.name in coreNames || it.name == "AMOLED dark theme" }.toSet()
        "extended", "sound-extended", "both-extended" -> hushPatches.filter { it.name in extendedNames }.toSet()
        else -> hushPatches.filter { it.name in coreNames }.toSet()
    }
    if (!hushOnly && mode !in setOf("missing", "defaults", "sound-missing", "sound-minimal", "collections-minimal", "sound-defaults", "both-defaults")) check(selectedHush.mapNotNull { it.name }.containsAll(coreNames))
    if (hushOnly) check(selectedHush.map { it.name }.toSet() == setOf("Settings", "Show the progress bar"))
    if (mode in setOf("extended", "sound-extended", "both-extended")) check(selectedHush.mapNotNull { it.name }.containsAll(extendedNames))
    check(mode in setOf("missing", "sound-missing") || selectedHush.isNotEmpty()) { "No external patches selected" }
    val selected = if (order == "addon-first") addonPatches + selectedHush else selectedHush + addonPatches
    val ordered = if (mode.endsWith("duplicate")) selected + loadAddon() else selected
    val run = Files.createTempDirectory(root.toPath(), "$mode-$order-").toFile().canonicalFile
    val scratch = run.resolve("scratch")
    check(scratch.toPath().startsWith(root.canonicalFile.toPath()) && !scratch.exists())
    println("Verification scratch: $scratch")
    println("Mode $mode / $order. Hush patches: ${selectedHush.map { it.name }.sortedBy { it }}")
    fun hash(file: File) = file.inputStream().use { stream ->
        val digest = MessageDigest.getInstance("SHA-256"); val buffer = ByteArray(65536)
        var count = stream.read(buffer)
        while (count >= 0) { if (count > 0) digest.update(buffer, 0, count); count = stream.read(buffer) }
        digest.digest().joinToString("") { "%02x".format(it) }
    }
    val report = linkedMapOf<String, Any>("selection" to mode, "order" to order,
        "hushPatches" to selectedHush.mapNotNull { it.name }.sorted(), "apkSha256" to hash(input),
        "hushBundleSha256" to hash(hush), "addonSha256" to hash(addon), "androidDeviceTested" to false,
        "addOnPatches" to addonPatches.mapNotNull { it.name }.sorted(),
        "externalPackageFilter" to "com.zhiliaoapp.musically",
        "excludedOtherPackagePatches" to (loadedHushPatches - hushPatches).mapNotNull { it.name }.sorted())
    fun save() {
        val output = root.parentFile.parentFile.resolve("verification/reports").apply { mkdirs() }
        output.resolve("$label-${hush.nameWithoutExtension}-$mode-$order.json").writeText(GsonBuilder().setPrettyPrinting().create().toJson(report))
    }
    // A distinct verifier asks STRIP_FAST to materialize unchanged DEX files too.
    // Keep the complete class/reference audit below the patcher compilation step.
    var compiledDexDirectory: File? = null
    val verifier = object : DexVerifier by NoOpDexVerifier {
        override fun verifyDexDirectory(dexDir: File) {
            NoOpDexVerifier.verifyDexDirectory(dexDir)
            compiledDexDirectory = dexDir
        }
    }
    Patcher(PatcherConfig(input.canonicalFile, temporaryFilesPath = scratch, verifier = verifier)).use { patcher ->
        patcher += ordered
        val results = patcher().toList()
        results.forEach { println("${it.patch.name ?: "internal"}: ${it.exception?.stackTraceToString() ?: "PASS"}") }
        if (mode == "missing" || mode == "sound-missing") {
            check(results.any { result -> generateSequence(result.exception as Throwable?) { it.cause }
                .any { it.message?.contains("requires compatible HushFeed Settings") == true } })
            println("PASS: missing HushFeed settings refused explicitly")
            report["result"] = "PASS: missing dependency rejected"; save()
            return@use
        }
        if (mode.endsWith("duplicate")) {
            check(results.any { result -> generateSequence(result.exception as Throwable?) { it.cause }
                .any { it.message?.contains("already applied or selected twice") == true } })
            report["result"] = "PASS: duplicate add-on rejected"; save()
            println("PASS: duplicate add-on selection refused explicitly")
            return@use
        }
        if (results.any { it.exception != null }) {
            report["result"] = "FAIL: combined patch execution"
            report["failures"] = results.filter { it.exception != null }.map {
                mapOf("patch" to (it.patch.name ?: "internal"), "error" to it.exception!!.stackTraceToString())
            }
            save()
            error("Combined patch execution failed; see verification report")
        }
        val result = patcher.get()
        if (hushOnly) {
            result.dexFiles.forEach { it.stream.close() }
            report["result"] = "PASS: HushFeed progress bar compiled in isolation"
            save()
            return@runBlocking
        }
        val classes = HashMap<String, ClassDef>()
        // Patcher 2 STRIP_FAST returns only changed entries. Audit its complete
        // compiled directory, including untouched original DEX files, so minimal
        // selections receive the same reference/duplicate checks as all-patches.
        result.dexFiles.forEach { it.stream.close() }
        val compiledDex = compiledDexDirectory?.listFiles { file -> file.isFile && file.extension == "dex" }
            ?.sortedBy { it.name } ?: error("Missing complete compiled DEX directory")
        check(compiledDex.isNotEmpty())
        report["dexAuditScope"] = "complete compiled directory (including unchanged originals)"
        for (dex in compiledDex) {
            val bytes = dex.readBytes()
            val parsed = DexBackedDexFile(Opcodes.getDefault(), ByteBuffer.wrap(bytes))
            for (clazz in parsed.classes) check(classes.put(clazz.type, clazz) == null) { "Duplicate class ${clazz.type}" }
            println("Compiled ${dex.name}: ${parsed.classes.size} classes")
        }
        fun resolves(ref: MethodReference, type: String = ref.definingClass): Boolean {
            val clazz = classes[type] ?: return type.startsWith("Ljava/") || type.startsWith("Landroid/")
            if (clazz.methods.any { it.name == ref.name && it.parameterTypes == ref.parameterTypes && it.returnType == ref.returnType }) return true
            if (clazz.interfaces.any { resolves(ref, it) }) return true
            return clazz.superclass?.let { resolves(ref, it) } ?: false
        }
        fun resolvesField(ref: FieldReference, type: String = ref.definingClass): Boolean {
            val clazz = classes[type] ?: return false
            if (clazz.fields.any { it.name == ref.name && it.type == ref.type }) return true
            return clazz.superclass?.let { resolvesField(ref, it) } ?: false
        }
        val own = classes.values.filter { it.type.startsWith("Lapp/collectionsaddon/") || it.type.startsWith("Lapp/soundaddon/") || it.type.startsWith("Lapp/bdcrusher/") }
        check(own.isNotEmpty())
        for (clazz in own) for (method in clazz.methods) for (insn in (method.implementation?.instructions ?: emptyList())) {
            val reference = (insn as? ReferenceInstruction)?.reference
            val field = reference as? FieldReference
            if (field != null && (field.definingClass.startsWith("LX/") || field.definingClass.startsWith("Lcom/ss/") || field.definingClass.startsWith("Lapp/morphe/") || field.definingClass.startsWith("Lapp/bdcrusher/"))) {
                check(resolvesField(field)) { "Unresolved injected field: $field" }
            }
            val ref = reference as? MethodReference ?: continue
            if (ref.definingClass.startsWith("LX/") || ref.definingClass.startsWith("Lapp/morphe/") || ref.definingClass.startsWith("Lapp/bdcrusher/") || ref.definingClass.startsWith("Lapp/collectionsaddon/") || ref.definingClass.startsWith("Lapp/soundaddon/") || ref.definingClass.startsWith("Lcom/bytedance/") || ref.definingClass.startsWith("Lcom/ss/")) {
                check(resolves(ref)) { "Unresolved injected reference: $ref in ${method.definingClass}->${method.name}" }
            }
        }
        if (mode.startsWith("sound")) check(classes.keys.none { it.startsWith("Lapp/collectionsaddon/") })
        if (!mode.startsWith("sound") && !mode.startsWith("both")) check(classes.keys.none { it.startsWith("Lapp/soundaddon/") })
        if (!mode.startsWith("sound")) check(classes["Lapp/collectionsaddon/runtime/NativeCallback;"]!!.interfaces.contains("LX/02rh;"))
        val hostMenu = classes["Lapp/morphe/extension/tiktok/settings/preference/TikTokPreferenceFragment;"]!!.methods.single { it.name == "createMasterMenu" }
        val entryCalls = hostMenu.implementation!!.instructions.count {
            ((it as? ReferenceInstruction)?.reference as? MethodReference)?.definingClass == "Lapp/bdcrusher/runtime/SettingsHub;"
        }
        check(entryCalls == hostMenu.implementation!!.instructions.count { it.opcode == com.android.tools.smali.dexlib2.Opcode.RETURN_VOID })
        val hostResume = classes["Lapp/morphe/extension/tiktok/settings/preference/TikTokPreferenceFragment;"]!!.methods.single { it.name == "onResume" }
        check(hostResume.implementation!!.instructions.count {
            ((it as? ReferenceInstruction)?.reference as? MethodReference)?.let { ref ->
                ref.definingClass == "Lapp/bdcrusher/runtime/SettingsHub;" && ref.name == "refresh"
            } == true
        } == hostResume.implementation!!.instructions.count { it.opcode == com.android.tools.smali.dexlib2.Opcode.RETURN_VOID })
        val settingsClass=classes["Lapp/morphe/extension/tiktok/settings/preference/TikTokPreferenceFragment;"]!!
        check(settingsClass.methods.none { method -> method.implementation?.instructions?.any {
            ((it as? ReferenceInstruction)?.reference as? MethodReference)?.let { ref -> ref.definingClass == "Lapp/soundaddon/runtime/SoundSettings;" && ref.name == "install" } == true
        } == true })
        check(classes.containsKey("Lapp/bdcrusher/runtime/SettingsHub;"))
        fun wrapper(type:String,name:String,native:String,count:Int) {
            val clazz=classes[type] ?: error("Missing wrapped host $type")
            val method=clazz.methods.single {it.name==name}
            val code=method.implementation!!.instructions.toList()
            check(code.map {it.opcode}==listOf(com.android.tools.smali.dexlib2.Opcode.INVOKE_DIRECT_RANGE,
                com.android.tools.smali.dexlib2.Opcode.INVOKE_STATIC_RANGE,com.android.tools.smali.dexlib2.Opcode.RETURN_VOID))
                { "Unsafe argument-preserving wrapper: $type->$name" }
            check(method.implementation!!.registerCount==count)
            check((code[0] as RegisterRangeInstruction).startRegister==0 && (code[0] as RegisterRangeInstruction).registerCount==count)
            check((code[1] as RegisterRangeInstruction).startRegister==0 && (code[1] as RegisterRangeInstruction).registerCount==count)
            check(((code[0] as ReferenceInstruction).reference as MethodReference).name==native)
            check(clazz.methods.single {it.name==native}.accessFlags and 2 != 0)
        }
        val settingsType="Lapp/morphe/extension/tiktok/settings/preference/TikTokPreferenceFragment;"
        val settingsHome="Lapp/morphe/extension/tiktok/settings/preference/SettingsHomePage;"
        val masterCode = hostMenu.implementation!!.instructions.toList()
        check(hostMenu.implementation!!.registerCount == 4)
        check((masterCode[0] as RegisterRangeInstruction).let { it.startRegister==1 && it.registerCount==3 })
        check(((masterCode[0] as ReferenceInstruction).reference as MethodReference).name=="bdcrusherNative_createMasterMenu")
        check(((masterCode[1] as ReferenceInstruction).reference as MethodReference).let {
            it.definingClass == settingsHome && it.name == "settingsAsList"
        })
        check((masterCode[3] as FiveRegisterInstruction).let {
            it.registerCount==4 && it.registerC==1 && it.registerD==2 && it.registerE==3 && it.registerF==0
        })
        check(((masterCode[3] as ReferenceInstruction).reference as MethodReference).let {
            it.definingClass=="Lapp/bdcrusher/runtime/SettingsHub;" && it.name=="install" && it.parameterTypes.last()=="Z"
        })
        wrapper(settingsType,"onResume","bdcrusherNative_onResume",1)
        val home = classes.getValue(settingsHome)
        val listWrapper = home.methods.single { it.name == "showAsList" }.implementation!!
        val listCode = listWrapper.instructions.toList()
        check(listWrapper.registerCount == 3 && listCode.size == 4)
        check((listCode[0] as RegisterRangeInstruction).let { it.startRegister == 1 && it.registerCount == 2 })
        check(((listCode[0] as ReferenceInstruction).reference as MethodReference).name == "bdcrusherNative_showAsList")
        check(((listCode[1] as ReferenceInstruction).reference as FieldReference).let {
            it.definingClass == settingsHome && it.name == "fragment" && it.type == settingsType
        })
        check((listCode[2] as FiveRegisterInstruction).let { it.registerCount == 2 && it.registerC == 0 && it.registerD == 2 })
        check(((listCode[2] as ReferenceInstruction).reference as MethodReference).let {
            it.definingClass == "Lapp/bdcrusher/runtime/SettingsHub;" && it.name == "showAsList"
        })
        check(home.methods.single { it.name == "bdcrusherNative_showAsList" }.accessFlags and 2 != 0)
        wrapper(settingsType,"onActivityCreated","bdcrusherNative_onActivityCreated",2)
        wrapper(settingsType,"onSaveInstanceState","bdcrusherNative_onSaveInstanceState",2)
        report["settingsArgumentsPreserved"]=true
        val menuType="Lapp/morphe/extension/tiktok/settings/preference/SettingsMenuPreference;"
        val menuCtor=classes[menuType]!!.methods.filter {it.name=="<init>"}
        check(menuCtor.any {it.parameterTypes.size==5})
        val hubRefs=classes["Lapp/bdcrusher/runtime/SettingsHub;"]!!.methods.flatMap {method->
            method.implementation?.instructions?.mapNotNull {(it as? ReferenceInstruction)?.reference as? MethodReference}?.toList() ?: emptyList()
        }
        check(hubRefs.any {it.definingClass==menuType && it.name=="<init>" && it.parameterTypes.size==5})
        check(listOf("setExpandable", "setExpanded", "isExpanded").all { name ->
            hubRefs.any { it.definingClass==menuType && it.name==name }
        })
        report["nativeExpandableSettingsBound"]=true
        val realPage = classes.getValue("Lapp/bdcrusher/runtime/SettingsPage;")
        val listAdapter = classes.getValue("Lapp/morphe/extension/tiktok/settings/preference/SettingsListAdapter;")
        check(listAdapter.accessFlags and 1 != 0)
        val pageCalls = realPage.methods.flatMap { method ->
            method.implementation?.instructions?.mapNotNull {
                (it as? ReferenceInstruction)?.reference as? MethodReference
            }?.toList().orEmpty()
        }
        check(pageCalls.any { it.definingClass == listAdapter.type && it.name == "<init>" &&
            it.parameterTypes == listOf("Landroid/widget/ListAdapter;", "Ljava/util/List;") })
        check(pageCalls.any { it.definingClass == listAdapter.type && it.name == "dispose" })
        check(pageCalls.any { it.definingClass.endsWith("/SettingsHeaderPreference;") && it.name == "section" })
        if (!mode.startsWith("sound"))
            check(classes.getValue("Lapp/collectionsaddon/runtime/CollectionSettingsFragment;").superclass == realPage.type)
        if (mode.startsWith("sound") || mode.startsWith("both"))
            check(classes.getValue("Lapp/soundaddon/runtime/SoundSettings\$Page;").superclass == realPage.type)
        report["nativeSettingsPageRendererBound"]=true
        check(hubRefs.none {it.definingClass==menuType && it.name=="setActiveCount"})
        report["fiveArgumentMenuConstructorBound"]=true
        report["removedBadgeApiNotReferenced"]=true
        fun references(type:String,name:String):List<Any> = classes[type]!!.methods.single {it.name==name}
            .implementation!!.instructions.mapNotNull {(it as? ReferenceInstruction)?.reference}.toList()
        val haptic=references("Lapp/bdcrusher/runtime/NativeUiBridge;","haptic").filterIsInstance<MethodReference>()
        check(haptic.any {it.definingClass=="LX/0fYg;" && it.name=="<init>" && it.parameterTypes==listOf("Landroid/content/Context;")})
        check(haptic.any {it.definingClass=="LX/0fYg;" && it.name=="LIZ" && it.parameterTypes==listOf("I")})
        report["nativeFavoritesHapticBound"]=true
        val popupStyle = "Lapp/bdcrusher/runtime/PopupStyle;"
        val glass = classes.getValue("Lapp/morphe/extension/tiktok/feed/GlassSheets;")
        val track = references(popupStyle, "trackGlass").filterIsInstance<MethodReference>().single {
            it.definingClass == glass.type && it.name == "track"
        }
        check(track.parameterTypes == listOf("Landroid/view/View;", "Ljava/lang/String;", "Landroid/view/Window;", "Z"))
        check(glass.accessFlags and 1 != 0 && glass.methods.any {
            it.name == track.name && it.parameterTypes == track.parameterTypes &&
                it.returnType == track.returnType && it.accessFlags and 9 == 9
        })
        val popupOwners = buildList {
            if (!mode.startsWith("sound")) add("Lapp/collectionsaddon/runtime/Panels;")
            if (mode.startsWith("sound") || mode.startsWith("both")) add("Lapp/soundaddon/runtime/SoundRuntime;")
        }
        for (owner in popupOwners) {
            val owners = classes.values.filter { it.type == owner || it.type.startsWith(owner.removeSuffix(";") + "$") }
            check(owners.flatMap { it.methods }.any { method ->
                method.implementation?.instructions?.any {
                    val ref = (it as? ReferenceInstruction)?.reference as? MethodReference
                    ref?.definingClass == popupStyle && ref.name == "trackGlass"
                } == true
            }) { "Missing HushFeed glass registration in $owner" }
        }
        report["nativeGlassRendererBound"] = popupOwners
        if(mode.startsWith("sound") || mode.startsWith("both")) {
            wrapper("Lcom/ss/android/ugc/aweme/feed/assem/music/VideoMusicCoverAssem;","c2","bdcrusherNativeBind",2)
            val guarded=classes.values.flatMap {clazz->clazz.methods.toList()}.filter {method->
                method.implementation?.instructions?.any {
                    ((it as? ReferenceInstruction)?.reference as? MethodReference)?.let {ref->
                        ref.definingClass=="Lapp/soundaddon/runtime/SoundRuntime;" && ref.name=="skipEdgeTouch"
                    }==true
                }==true && !method.definingClass.startsWith("Lapp/")
            }
            check(guarded.size==1) {"Missing/duplicate native sound-disc priority guard"}
            val code=guarded.single().implementation!!.instructions.toList()
            val call=((code.first() as ReferenceInstruction).reference as MethodReference)
            check(call.name=="skipEdgeTouch" && (code.first() as RegisterRangeInstruction).registerCount==2)
            check(code.take(5).map {it.opcode}==listOf(com.android.tools.smali.dexlib2.Opcode.INVOKE_STATIC_RANGE,
                com.android.tools.smali.dexlib2.Opcode.MOVE_RESULT,com.android.tools.smali.dexlib2.Opcode.IF_EQZ,
                com.android.tools.smali.dexlib2.Opcode.CONST_4,com.android.tools.smali.dexlib2.Opcode.RETURN))
            report["soundBindingsArgumentsPreserved"]=true
            report["soundDiscPriorityBeforeNativeTimer"]=true
            report["soundEdgeListener"]=guarded.single().definingClass
            val window=classes["LX/034Z;"]!!.methods.single {it.name=="dispatchTouchEvent"}
            val windowCode=window.implementation!!.instructions.toList()
            check(windowCode.take(5).map {it.opcode}==listOf(com.android.tools.smali.dexlib2.Opcode.INVOKE_STATIC_RANGE,
                com.android.tools.smali.dexlib2.Opcode.MOVE_RESULT,com.android.tools.smali.dexlib2.Opcode.IF_EQZ,
                com.android.tools.smali.dexlib2.Opcode.CONST_4,com.android.tools.smali.dexlib2.Opcode.RETURN))
            check(((windowCode.first() as ReferenceInstruction).reference as MethodReference).let {
                it.definingClass=="Lapp/soundaddon/runtime/SoundRuntime;" && it.name=="dispatchDiscTouch"
            })
            check((windowCode.first() as RegisterRangeInstruction).let {
                it.registerCount==2 && it.startRegister==window.implementation!!.registerCount-2
            })
            val alternate=classes["Lapp/soundaddon/runtime/NativeBridge;"]!!.methods.single {it.name=="alternateDisc"}
            check(alternate.implementation!!.instructions.any {
                ((it as? ReferenceInstruction)?.reference as? FieldReference)?.name=="LLLJIL"
            })
            report["soundWindowDispatchBeforeFeedParents"]=true
            report["soundAlternateDiscBound"]=true
            val created=classes["Lcom/ss/android/ugc/aweme/feed/assem/music/VideoMusicCoverAssem;"]!!.methods.single {it.name=="onViewCreated"}
            val creationCode=created.implementation!!.instructions.toList()
            check(creationCode.map{it.opcode}==listOf(com.android.tools.smali.dexlib2.Opcode.INVOKE_DIRECT_RANGE,
                com.android.tools.smali.dexlib2.Opcode.INVOKE_STATIC_RANGE,com.android.tools.smali.dexlib2.Opcode.RETURN_VOID))
            check(((creationCode[0] as ReferenceInstruction).reference as MethodReference).name=="bdcrusherNativeViewsCreated")
            check(((creationCode[1] as ReferenceInstruction).reference as MethodReference).name=="viewsCreated")
            check((creationCode[1] as RegisterRangeInstruction).registerCount==1)
            report["soundBindBeforeInflationCovered"]=true
            val favorites=classes["LX/1Dli;"]!!.methods.single {it.name==if(mode.startsWith("both")) "bdcrusherRenderResponse" else "accept"}
            val favoriteCode=favorites.implementation!!.instructions.toList()
            val observer=favoriteCode.indexOfFirst {
                ((it as? ReferenceInstruction)?.reference as? MethodReference)?.let {ref->
                    ref.definingClass=="Lapp/soundaddon/runtime/SoundRuntime;" && ref.name=="observeFavorites"
                }==true
            }
            check(observer>0)
            val install=(favoriteCode[observer-1] as ReferenceInstruction).reference as MethodReference
            check(install.name=="setContentView" || install.name=="install")
            check((favoriteCode[observer] as com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction).registerC==10)
            val bridge="Lapp/soundaddon/runtime/NativeBridge;"
            val delay=references(bridge,"holdDelayMillis").filterIsInstance<MethodReference>()
            check(delay.any { it.definingClass=="LX/08nV;" && it.name=="LJ" && it.returnType=="Z" })
            val delayMethod=classes[bridge]!!.methods.single { it.name=="holdDelayMillis" }
            val delays=delayMethod.implementation!!.instructions.filterIsInstance<com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction>().map { it.wideLiteral }.toSet()
            check(delays.containsAll(setOf(200L,500L)))
            val launchRefs=references(bridge,"launchSave").filterIsInstance<MethodReference>()
            check(launchRefs.any { it.definingClass=="LX/09FC;" && it.name=="LIZ" })
            check(launchRefs.any { it.definingClass=="LX/0k0Y;" && it.name=="<init>" })
            check(launchRefs.any { it.definingClass=="LX/03bc;" && it.name=="LIZLLL" })
            check(launchRefs.any { it.definingClass=="Lkotlinx/coroutines/JobSupport;" && it.name=="LIZLLL" })
            check(classes.getValue("Lapp/soundaddon/runtime/SoundSaveCompletion;").interfaces.contains("Lkotlin/jvm/functions/Function1;"))
            val saveRefs=references(bridge,"collect").filterIsInstance<MethodReference>()
            check(saveRefs.any { it.name=="isLogin" } &&
                saveRefs.any { it.definingClass=="LX/0k0i;" && it.name=="LIZIZ" })
            val soundClasses=own.filter { it.type.startsWith("Lapp/soundaddon/") }
            check(soundClasses.none { "SongLookup" in it.type })
            val removedNames=setOf("bindTitle","unbindTitle","destinations","beginLookup","queryMusic","platform","provider","addProviders")
            check(soundClasses.none { clazz -> clazz.methods.any { it.name in removedNames } })
            report["nativeFavoritesHoldDelayVariantsMs"]=listOf(200,500)
            report["tiktokOnlyNativeSaveWithLoginGuard"]=true
            report["nativeFavoritesWidthObservedWithoutReplacingMenu"]=true
        }
        if (!mode.startsWith("sound")) {
            val consumer=classes["LX/1Dli;"]!!.methods.single {it.name=="accept"}
            check(consumer.implementation!!.registerCount==2)
            val native=classes["LX/1Dli;"]!!.methods.single {it.name=="bdcrusherRenderResponse"}
            check(native.accessFlags and 1 != 0 && native.implementation!!.registerCount==31)
            val nativeRefs=native.implementation!!.instructions.mapNotNull {(it as? ReferenceInstruction)?.reference as? MethodReference}.toList()
            check(listOf("count","thresholdForResponse","install").all {name->nativeRefs.count {
                it.definingClass=="Lapp/collectionsaddon/runtime/CollectionsRuntime;" && it.name==name
            }==1})
            report["inlinedCollectionRendererAndStockRetryBound"]=true
        }
        if (selectedHush.any { it.name == "Keep the Favorites tab" }) {
            val sheet = classes.getValue(
                "Lcom/ss/android/ugc/aweme/favorites/business/collection/ChooseCollectionSheetFragment;"
            )
            val setup = sheet.methods.single {
                it.name == "onViewCreated" &&
                    it.parameterTypes == listOf("Landroid/view/View;", "Landroid/os/Bundle;")
            }
            val searchCalls = setup.implementation!!.instructions.count {
                val ref = (it as? ReferenceInstruction)?.reference as? MethodReference
                ref?.definingClass == "Lapp/morphe/extension/tiktok/favorites/CollectionSheetSearch;" &&
                    ref.name == "sheet" && ref.parameterTypes == listOf("Landroid/view/View;")
            }
            check(searchCalls == 1) { "HushFeed collection sheet search hook did not survive compilation" }
            report["hushFeedCollectionSheetSearchPreserved"] = true
            val renderMethod = if (mode.startsWith("sound")) "accept" else "bdcrusherRenderResponse"
            val renderer = references("LX/1Dli;", renderMethod).filterIsInstance<MethodReference>()
            check(renderer.any {
                it.definingClass == "Lapp/morphe/extension/tiktok/favorites/QuickFavoritesDark;" &&
                    it.name == "paint"
            }) { "HushFeed Favorites dark paint hook is missing from the actual popup renderer" }
            report["hushFeedQuickFavoritesDarkPreserved"] = true
            val picker = "Lapp/morphe/extension/tiktok/favorites/CollectionPicker;"
            val pickerCalls = renderer.filter { it.definingClass == picker }.map { it.name }.toSet()
            check(pickerCalls.containsAll(setOf("orderQuick", "count", "moreAt", "openAll"))) {
                "HushFeed picker hooks did not survive: $pickerCalls"
            }
            check(setup.implementation!!.instructions.any {
                val ref = (it as? ReferenceInstruction)?.reference as? MethodReference
                ref?.definingClass == picker && ref.name == "hideCreate"
            }) { "HushFeed hide-create hook is missing from its full collection sheet" }
            report["hushFeedCollectionPickerPreserved"] = true
        }
        report["settingsHub"]="BDCrusher's Settings"
        report["result"] = "PASS: patch execution and compiled DEX/resources"
        report["classCount"] = classes.size; report["ownClassCount"] = own.size
        report["duplicateClasses"] = false; report["unresolvedHostReferences"] = false
        report["settingsEntryHooks"] = entryCalls; save()
        println("PASS: compiled combined DEX, no duplicate classes, injected host references resolve. NOT an Android runtime test.")
    }
}
