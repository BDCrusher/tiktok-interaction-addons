package app.soundaddon.patches

import app.morphe.patcher.patch.*
import app.bdcrusher.patches.settingsHubPatch
import app.bdcrusher.patches.wrapHostMethod
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.util.smali.ExternalLabel
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.iface.instruction.*
import com.android.tools.smali.dexlib2.iface.reference.*
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod

private const val B = "Lapp/soundaddon/runtime/NativeBridge;"
private const val R = "Lapp/soundaddon/runtime/SoundRuntime;"
private const val ENTRY = "Lapp/soundaddon/runtime/SoundSettings;"
private const val COVER = "Lcom/ss/android/ugc/aweme/feed/assem/music/VideoMusicCoverAssem;"
private const val PARAMS = "Lcom/ss/android/ugc/aweme/feed/model/VideoItemParams;"
private const val MUSIC = "Lcom/ss/android/ugc/aweme/music/model/Music;"
private const val HUSH = "Lapp/morphe/extension/tiktok/settings/preference/TikTokPreferenceFragment;"
private const val EDGE_ABILITY = "Lcom/ss/android/ugc/aweme/feed/longvideo/edgespeedup/EdgeSpeedupAbility;"
private const val DISPATCH_ACTIVITY = "LX/03Oz;"
private const val FAVORITES = "LX/1Ahj;"
private const val FAVORITES_CONSUMER = "LX/1AhW;"
private const val DISC_TOUCH = "LX/07wx;"
private fun BytecodePatchContext.find(type: String, name: String, params: List<String>): MutableMethod =
    mutableClassDefByOrNull(type)?.methods?.singleOrNull { it.name == name && it.parameterTypes.map(CharSequence::toString) == params }
        ?: throw PatchException("Sound actions add-on: unsupported $type->$name; requires original TikTok 48.4.2 and compatible HushFeed Settings (targeted against 0.91.0).")
private fun MutableMethod.calls(type: String, name: String) = implementation!!.instructions.any {
    ((it as? ReferenceInstruction)?.reference as? MethodReference)?.let { ref -> ref.definingClass == type && ref.name == name } == true
}
private fun BytecodePatchContext.body(name: String, registers: Int, code: String) {
    val clazz = mutableClassDefBy(B)
    val old = clazz.methods.single { it.name == name }
    val next = MutableMethod(ImmutableMethod(B, old.name, old.parameters, old.returnType, old.accessFlags,
        old.annotations, old.hiddenApiRestrictions, MutableMethodImplementation(registers)))
    next.addInstructions(0, code.trimIndent()); clazz.methods.remove(old); clazz.methods.add(next)
}

@Suppress("unused")
val soundButtonActionsPatch = bytecodePatch(
    name = "Sound button actions",
    description = "Hold the music disc to open Save sound to TikTok, using the Favorites hold delay. Configure under BDCrusher's Settings. Requires compatible HushFeed Settings. Experimental; device validation pending.",
    default = false,
) {
    category("Interaction")
    compatibleWith(Compatibility(name = "TikTok", packageName = "com.zhiliaoapp.musically", appIconColor = 0xFE2C55,
        signatures = setOf("9041803e91bcb814b4b4399fb5c85a91640b755e5e8ba76813814bf4cf2ab5ba"),
        targets = listOf(AppTarget(version = "48.4.2", versionCodes = mapOf(SupportedAbi.ARM64_V8A to 2024804020,
            SupportedAbi.ARMEABI_V7A to 2024804020), isExperimental = true, minSdk = 23))))
    extendWith("extensions/sound.mpe")
    dependsOn(settingsHubPatch)
    execute {
        if (packageMetadata.versionName != "48.4.2" || packageMetadata.versionCode != "2024804020")
            throw PatchException("Sound button actions supports original TikTok 48.4.2 (2024804020) only.")
        val cover = find(COVER, "j2", listOf("Ljava/lang/Object;"))
        if (cover.calls(R, "bindDisc"))
            throw PatchException("Sound actions add-on is already applied or selected twice. Use the original APK.")
        if (listOf("LLLJ","LLLJIL").any { field -> classDefBy(COVER).fields.none {
                it.name == field && it.type == "Landroid/widget/FrameLayout;" } })
            throw PatchException("Music disc binding fingerprint failed")
        if (cover.returnType != "V" || !cover.calls("Lcom/ss/android/ugc/aweme/feed/model/Aweme;", "getMusic") ||
            !cover.calls("LX/0qww;", "LIZJ") || !cover.calls(COVER, "pv"))
            throw PatchException("Music disc lifecycle fingerprint failed")
        val created = find(COVER, "onViewCreated", listOf("Landroid/view/View;"))
        if (created.implementation!!.instructions.none {
            it.opcode == Opcode.NEW_INSTANCE && ((it as? ReferenceInstruction)?.reference as? TypeReference)?.type == DISC_TOUCH
        } || !created.calls("Landroid/view/View;", "setOnTouchListener"))
            throw PatchException("Music disc touch listener fingerprint failed")
        body("disc", 1, """
            check-cast p0, $COVER
            iget-object p0, p0, $COVER->LLLJ:Landroid/widget/FrameLayout;
            return-object p0
        """)
        body("alternateDisc", 1, """
            check-cast p0, $COVER
            iget-object p0, p0, $COVER->LLLJIL:Landroid/widget/FrameLayout;
            return-object p0
        """)
        val bound=find("Lcom/bytedance/assem/arch/reused/ReusedAssem;","getItem",emptyList())
        if(bound.returnType!="Ljava/lang/Object;" || bound.implementation!!.instructions.none {
                ((it as? ReferenceInstruction)?.reference as? FieldReference)?.name=="cellProxy"
            }) throw PatchException("Music current bound-data fingerprint failed")
        body("boundParams", 1, """
            check-cast p0, Lcom/bytedance/assem/arch/reused/ReusedAssem;
            invoke-virtual {p0}, Lcom/bytedance/assem/arch/reused/ReusedAssem;->getItem()Ljava/lang/Object;
            move-result-object p0
            return-object p0
        """)
        body("track", 1, """
            check-cast p0, $PARAMS
            invoke-virtual {p0}, $PARAMS->getAweme()Lcom/ss/android/ugc/aweme/feed/model/Aweme;
            move-result-object p0
            invoke-virtual {p0}, Lcom/ss/android/ugc/aweme/feed/model/Aweme;->getAid()Ljava/lang/String;
            move-result-object p0
            return-object p0
        """)
        body("music", 1, """
            check-cast p0, $PARAMS
            invoke-virtual {p0}, $PARAMS->getAweme()Lcom/ss/android/ugc/aweme/feed/model/Aweme;
            move-result-object p0
            invoke-virtual {p0}, Lcom/ss/android/ugc/aweme/feed/model/Aweme;->getMusic()$MUSIC
            move-result-object p0
            return-object p0
        """)
        body("musicId", 1, """
            check-cast p0, $MUSIC
            invoke-virtual {p0}, $MUSIC->getIdStr()Ljava/lang/String;
            move-result-object p0
            return-object p0
        """)
        if(classDefBy(FAVORITES).fields.none {it.name=="LLLII" && it.type=="Landroid/view/View;"})
            throw PatchException("Native Favorites popup width fingerprint failed")
        body("favoritesRoot",1,"""
            check-cast p0, $FAVORITES
            iget-object p0, p0, $FAVORITES->LLLII:Landroid/view/View;
            return-object p0
        """)
        val delayFlag = "LX/09Ij;"
        val quickFavoriteTouch = find(
            "Lcom/ss/android/ugc/aweme/feed/favorite/VideoFavoriteAssem;",
            "Uu",
            listOf("Lwta/a;")
        )
        val favoriteListener = find("LX/0CA0;", "onTouch", listOf("Landroid/view/View;", "Landroid/view/MotionEvent;"))
        if (!quickFavoriteTouch.calls(delayFlag, "LJ") ||
            !quickFavoriteTouch.calls("Lcom/ss/android/ugc/aweme/favorites/service/IFavoriteService;", "LJJIJLIJ") ||
            quickFavoriteTouch.implementation!!.instructions.none {
                (it as? WideLiteralInstruction)?.wideLiteral == 500L
            } || favoriteListener.implementation!!.instructions.none {
                (it as? WideLiteralInstruction)?.wideLiteral == 200L
            }) throw PatchException("Native Favorites hold-delay fingerprint failed")
        body("holdDelayMillis", 2, """
            invoke-static {}, $delayFlag->LJ()Z
            move-result v0
            if-eqz v0, :standard_hold
            const-wide/16 v0, 500
            return-wide v0
            :standard_hold
            const-wide/16 v0, 200
            return-wide v0
        """)
        val collectVm = "Lcom/ss/android/ugc/aweme/music/v2/viewmodel/MusicCollectViewModel;"
        val assemVm = "Lcom/bytedance/assem/arch/viewModel/AssemViewModel;"
        val viewModel = "LX/00GP;"
        val lifecycleOwner = "LX/00HB;"
        val initializer = "LX/0eoQ;"
        val account = "Lcom/ss/android/ugc/aweme/IAccountUserService;"
        val accountService = "LX/03sV;"
        val login = "LX/19aB;"
        val task = "LX/1AJV;"
        val collector = "LY/AgS3S0501000_32_I1;"
        val continuation = "LX/0421;"
        val source = "Lcom/ss/android/ugc/aweme/music/model/MusicCollectSource;"
        val attribution = "Lcom/ss/android/ugc/aweme/model/PublishAttributionData;"
        val attributionFactory = "LX/0AZx;"
        val function = "Lkotlin/jvm/functions/Function1;"
        val callback = "Lapp/soundaddon/runtime/SoundSaveCompletion;"
        val job = "Lkotlinx/coroutines/JobSupport;"
        val scope = "LX/036B;"
        val scopeAccessor = "LX/00GS;"
        val viewModelScope = "LX/020O;"
        val launcher = "LX/043V;"
        val launched = "LX/0440;"
        val jobParent = "LX/042k;"
        val coroutineStart = "LX/043b;"
        val completionHandle = "LX/03WN;"
        val clearMethod = "clear${'$'}lifecycle_viewmodel_release"
        val nativeCollect = classDefBy(collectVm)
        val initialize = find(initializer, "LIZ", listOf(assemVm, lifecycleOwner))
        val collect = find(task, "invokeSuspend", listOf("Ljava/lang/Object;"))
        if (nativeCollect.superclass != assemVm || classDefBy(assemVm).superclass != viewModel ||
            nativeCollect.fields.none { it.name == "LL" && it.type == "Ljava/lang/String;" && it.accessFlags and 1 != 0 } ||
            nativeCollect.fields.none { it.name == "LLJJJIL" && it.type == MUSIC && it.accessFlags and 1 != 0 } ||
            initialize.returnType != "V" ||
            !initialize.calls(lifecycleOwner, "getLifecycle") ||
            !initialize.calls(assemVm, "setLifecycleRef") || !initialize.calls(assemVm, "initialize") ||
            !collect.calls("LX/03mW;", "collect") || !collect.calls(collector, "<init>") ||
            !find(collector, "emit\$1", listOf(collector, "Ljava/lang/Object;", continuation)).calls(MUSIC, "setCollectStatus"))
            throw PatchException("Native TikTok sound-save lifecycle fingerprint failed")
        if (find(accountService, "LJFF", emptyList()).returnType != account ||
            find(account, "isLogin", emptyList()).returnType != "Z" ||
            !find(login, "LIZIZ", listOf("Landroid/app/Activity;", "Ljava/lang/String;")).calls("LX/04mS;", "LIZIZ"))
            throw PatchException("Native TikTok sound-save sign-in fingerprint failed")
        val taskConstructor = find(task, "<init>", listOf(collectVm, "I", "Ljava/lang/Integer;", attribution, MUSIC, "Ljava/lang/Long;", continuation))
        if (taskConstructor.accessFlags and 1 == 0 ||
            find(attributionFactory, "LIZ", listOf("Ljava/lang/String;")).returnType != attribution ||
            find(scopeAccessor, "LIZ", listOf(viewModel)).returnType != viewModelScope || scope !in classDefBy(viewModelScope).interfaces ||
            find(launcher, "LIZLLL", listOf(scope, "Lkotlin/coroutines/CoroutineContext;", coroutineStart, "Lkotlin/jvm/functions/Function2;", "I")).returnType != launched ||
            classDefBy(launched).superclass != jobParent || classDefBy(jobParent).superclass != job ||
            find(job, "LIZLLL", listOf(function)).returnType != completionHandle ||
            find(viewModel, clearMethod, emptyList()).returnType != "V")
            throw PatchException("Native TikTok sound-save job fingerprint failed")
        mutableClassDefBy(callback).interfaces.add(function)
        body("isCollected", 1, """
            check-cast p0, $MUSIC
            invoke-virtual {p0}, $MUSIC->isCollected()Z
            move-result p0
            return p0
        """)
        body("clearSave", 1, """
            check-cast p0, $viewModel
            invoke-virtual {p0}, $viewModel->$clearMethod()V
            return-void
        """)
        body("completionValue", 1, """
            sget-object v0, Lkotlin/Unit;->LIZ:Lkotlin/Unit;
            return-object v0
        """)
        // The constructor alone does not install the state dispatcher. Prepare the VM before
        // launching TikTok's add operation, then clear it after its native job completes.
        body("collect", 5, """
            invoke-static {}, $accountService->LJFF()$account
            move-result-object v0
            invoke-interface {v0}, $account->isLogin()Z
            move-result v0
            if-nez v0, :save
            const-string v0, "music_page"
            invoke-static {p0, v0}, $login->LIZIZ(Landroid/app/Activity;Ljava/lang/String;)V
            return-void

            :save
            check-cast p1, $MUSIC
            invoke-virtual {p1}, $MUSIC->isCollected()Z
            move-result v0
            if-eqz v0, :prepare
            invoke-static {p0}, $R->alreadySaved(Landroid/app/Activity;)V
            return-void

            :prepare
            new-instance v1, $collectVm
            invoke-direct {v1}, $collectVm-><init>()V
            invoke-static {p0, p1, v1}, $R->startSave(Landroid/app/Activity;Ljava/lang/Object;Ljava/lang/Object;)V
            return-void
        """)
        body("launchSave", 15, """
            check-cast p1, $MUSIC
            move-object v1, p2
            check-cast v1, $collectVm
            move-object v9, p0
            check-cast v9, $lifecycleOwner
            invoke-static {v1, v9}, $initializer->LIZ($assemVm$lifecycleOwner)V
            invoke-virtual {p1}, $MUSIC->getIdStr()Ljava/lang/String;
            move-result-object v8
            iput-object v8, v1, $collectVm->LL:Ljava/lang/String;
            iput-object p1, v1, $collectVm->LLJJJIL:$MUSIC

            const/4 v2, 0x1
            sget-object v3, $source->SINGLE_SONG:$source
            invoke-virtual {v3}, $source->getWireValue()I
            move-result v3
            invoke-static {v3}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;
            move-result-object v3
            const/4 v7, 0x0
            invoke-static {v7}, $attributionFactory->LIZ(Ljava/lang/String;)$attribution
            move-result-object v4
            move-object v5, p1
            invoke-static {}, Ljava/lang/System;->currentTimeMillis()J
            move-result-wide v10
            const-wide/16 v8, 1000
            div-long/2addr v10, v8
            invoke-static {v10, v11}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;
            move-result-object v6
            new-instance v0, $task
            invoke-direct/range {v0 .. v7}, $task-><init>(${collectVm}ILjava/lang/Integer;$attribution${MUSIC}Ljava/lang/Long;$continuation)V
            invoke-static {v1}, $scopeAccessor->LIZ($viewModel)$viewModelScope
            move-result-object v8
            const/4 v9, 0x3
            invoke-static {v8, v7, v7, v0, v9}, $launcher->LIZLLL(${scope}Lkotlin/coroutines/CoroutineContext;${coroutineStart}Lkotlin/jvm/functions/Function2;I)$launched
            move-result-object v8
            check-cast v8, $job
            new-instance v9, $callback
            invoke-direct {v9, p0, p1, v1}, $callback-><init>(Landroid/app/Activity;Ljava/lang/Object;Ljava/lang/Object;)V
            invoke-virtual {v8, v9}, $job->LIZLLL($function)$completionHandle
            return-void
        """)
        val coverClass=mutableClassDefBy(COVER)
        wrapHostMethod(coverClass,cover,"bdcrusherNativeBind",0,"""
            invoke-direct/range {p0 .. p1}, $COVER->bdcrusherNativeBind(Ljava/lang/Object;)V
            invoke-static/range {p0 .. p1}, $R->bindDisc(Ljava/lang/Object;Ljava/lang/Object;)V
            return-void
        """)
        val unbind=find(COVER,"unBind",emptyList())
        if (unbind.returnType!="V" || !unbind.calls(COVER,"pv"))
            throw PatchException("Music disc unbind lifecycle fingerprint failed")
        unbind.addInstructions(0,"invoke-static/range {p0 .. p0}, $R->unbindDisc(Ljava/lang/Object;)V")
        val discTouch=find(DISC_TOUCH, "onTouch", listOf("Landroid/view/View;", "Landroid/view/MotionEvent;"))
        wrapHostMethod(mutableClassDefBy(DISC_TOUCH),discTouch,"bdcrusherNativeDiscTouch",2,"""
            invoke-direct/range {p0 .. p2}, $DISC_TOUCH->bdcrusherNativeDiscTouch(Landroid/view/View;Landroid/view/MotionEvent;)Z
            move-result v0
            invoke-static/range {p1 .. p2}, $R->touch(Landroid/view/View;Landroid/view/MotionEvent;)Z
            move-result v1
            or-int/2addr v0, v1
            return v0
        """)
        // Find the real native listener by its ability, event signature and 300 ms timer, not a guessed name.
        val candidates=mutableListOf<Pair<String,String>>()
        classDefForEach { clazz ->
            if(clazz.fields.none { it.type==EDGE_ABILITY }) return@classDefForEach
            for(method in clazz.methods) {
                val code=method.implementation?.instructions?.toList() ?: continue
                if(method.name!="onTouch" || method.parameterTypes!=listOf("Landroid/view/View;","Landroid/view/MotionEvent;")
                    || method.returnType!="Z") continue
                val hasEligibility=code.any { ((it as? ReferenceInstruction)?.reference as? MethodReference)?.let { ref ->
                    ref.definingClass==EDGE_ABILITY && ref.parameterTypes==listOf("F","F") && ref.returnType=="Z"
                }==true }
                val hasTimer=code.any { (it as? WideLiteralInstruction)?.wideLiteral==300L } && code.any {
                    ((it as? ReferenceInstruction)?.reference as? MethodReference)?.let { ref ->
                        (ref.definingClass == "Landroid/os/Handler;" && ref.name == "postDelayed" &&
                            ref.parameterTypes == listOf("Ljava/lang/Runnable;", "J") && ref.returnType == "Z") ||
                            // Long-press controls routes the same native timer through RailHold.
                            (ref.definingClass == "Lapp/morphe/extension/tiktok/interaction/RailHold;" &&
                                ref.name == "holdPosted" && ref.returnType == "Z" &&
                                ref.parameterTypes == listOf("Landroid/os/Handler;", "Ljava/lang/Runnable;", "J"))
                    } == true
                }
                if(hasEligibility && hasTimer) candidates+=clazz.type to method.name
            }
        }
        if(candidates.size!=1) throw PatchException("Sound disc priority: expected one native edge-speed timer listener, found ${candidates.size}")
        val edge=find(candidates.single().first,"onTouch",listOf("Landroid/view/View;","Landroid/view/MotionEvent;"))
        if(edge.implementation!!.registerCount<4 || edge.calls(R,"skipEdgeTouch"))
            throw PatchException("Unsupported or already-patched sound disc priority hook")
        edge.addInstructionsWithLabels(0,"""
            invoke-static/range {p1 .. p2}, $R->skipEdgeTouch(Landroid/view/View;Landroid/view/MotionEvent;)Z
            move-result v0
            if-eqz v0, :stock_edge_touch
            const/4 v0, 0x0
            return v0
        """,ExternalLabel("stock_edge_touch",edge.getInstruction(0)))
        // MainActivity and DetailActivity share this native window dispatcher. Route only a
        // bound disc hit before feed parents/custom dispatch can schedule any long-press timer.
        val dispatchClass=classDefBy(DISPATCH_ACTIVITY)
        if(dispatchClass.superclass!="Lcom/bytedance/ies/foundation/activity/BaseActivity;"
            || classDefBy("Lcom/ss/android/ugc/aweme/detail/ui/DetailActivity;").superclass!=DISPATCH_ACTIVITY)
            throw PatchException("Sound window dispatch ancestry fingerprint failed")
        val dispatch=find(DISPATCH_ACTIVITY,"dispatchTouchEvent",listOf("Landroid/view/MotionEvent;"))
        if(dispatch.returnType!="Z" || dispatch.implementation!!.registerCount<3
            || !dispatch.calls("Landroid/app/Activity;","dispatchTouchEvent")
            || !dispatch.calls("LX/055M;","dispatchTouchEvent") || dispatch.calls(R,"dispatchDiscTouch"))
            throw PatchException("Sound window dispatch fingerprint failed or add-on already applied")
        dispatch.addInstructionsWithLabels(0,"""
            invoke-static/range {p0 .. p1}, $R->dispatchDiscTouch(Landroid/app/Activity;Landroid/view/MotionEvent;)Z
            move-result v0
            if-eqz v0, :stock_window_dispatch
            const/4 v0, 0x1
            return v0
        """,ExternalLabel("stock_window_dispatch",dispatch.getInstruction(0)))
    }
    finalize {
        if (classDefByOrNull(HUSH) == null) throw PatchException("Sound actions add-on requires compatible HushFeed Settings selected in the same run.")
        // Wrap only after execute-time upstream fingerprints have inspected their original body.
        val created=find(COVER,"onViewCreated",listOf("Landroid/view/View;"))
        wrapHostMethod(mutableClassDefBy(COVER),created,"bdcrusherNativeViewsCreated",0,"""
            invoke-direct/range {p0 .. p1}, $COVER->bdcrusherNativeViewsCreated(Landroid/view/View;)V
            invoke-static/range {p0 .. p0}, $R->viewsCreated(Ljava/lang/Object;)V
            return-void
        """)
        // Observe the inlined popup immediately after content installation, whether stock
        // or Collections-enhanced, in either source order.
        val owner = mutableClassDefBy(FAVORITES_CONSUMER)
        val favorites = owner.methods.singleOrNull { it.name == "bdcrusherRenderResponse" }
            ?: find(owner.type,"accept",listOf("Ljava/lang/Object;"))
        val content = favorites.implementation!!.instructions.withIndex().singleOrNull {
            val ref = ((it.value as? ReferenceInstruction)?.reference as? MethodReference)
            (ref?.definingClass == "LX/02JV;" && ref.name == "setContentView" && ref.parameterTypes == listOf("Landroid/view/View;")) ||
                (ref?.definingClass == "Lapp/collectionsaddon/runtime/CollectionsRuntime;" && ref.name == "install")
        } ?: throw PatchException("Sound native Favorites inlined content fingerprint failed")
        val call = content.value as? FiveRegisterInstruction
            ?: throw PatchException("Sound native Favorites content calling convention changed")
        if (call.registerCount != 2 || call.registerC != 10 || call.registerD != 9) throw PatchException("Sound native Favorites content registers changed")
        favorites.addInstructions(content.index + 1,"invoke-static {v10}, $R->observeFavorites(Ljava/lang/Object;)V")
        // Resolve all compile-only public UI contracts now, after every source has merged.
        for (type in listOf(ENTRY, R, "Lapp/soundaddon/runtime/SoundRuntime${'$'}Binding;")) {
            val clazz = classDefByOrNull(type) ?: continue
            for (own in clazz.methods) for (insn in own.implementation?.instructions ?: emptyList()) {
                val ref = ((insn as? ReferenceInstruction)?.reference as? MethodReference) ?: continue
                if (!ref.definingClass.startsWith("Lapp/morphe/")) continue
                val target = find(ref.definingClass, ref.name, ref.parameterTypes.map(CharSequence::toString))
                if (target.returnType != ref.returnType || target.accessFlags and 1 == 0)
                    throw PatchException("Unsupported public HushFeed UI contract: $ref")
            }
        }
        // Shared settings registers the native category under HushFeedâ€™s App group.
    }
}
