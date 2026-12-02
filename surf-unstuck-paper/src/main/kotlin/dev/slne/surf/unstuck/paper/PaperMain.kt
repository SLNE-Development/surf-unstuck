package dev.slne.surf.unstuck.paper

import com.github.shynixn.mccoroutine.folia.SuspendingJavaPlugin
import dev.slne.surf.api.core.util.logger
import dev.slne.surf.api.paper.event.register
import dev.slne.surf.core.api.SurfCoreApi
import dev.slne.surf.core.api.i18n.TranslationRegistration
import dev.slne.surf.unstuck.core.client.ClientUnstuckInstance
import dev.slne.surf.unstuck.paper.commands.unstuckCommand
import dev.slne.surf.unstuck.paper.listener.PortalListener
import org.bukkit.plugin.java.JavaPlugin

val plugin get() = JavaPlugin.getPlugin(PaperMain::class.java)

private const val TRANSLATION_NAMESPACE = "unstuck"
private val log = logger()

class PaperMain : SuspendingJavaPlugin() {

    override suspend fun onLoadAsync() {
        registerTranslations()
        ClientUnstuckInstance.clientLoader.onLoad()
    }

    private fun registerTranslations() {
        when (val result = SurfCoreApi.registerTranslations(TRANSLATION_NAMESPACE, javaClass.classLoader)) {
            is TranslationRegistration.Registered ->
                result.warnings.forEach { log.atWarning().log("Translation problem: %s", it) }

            else -> log.atSevere().log("Translations of %s not registered: %s", TRANSLATION_NAMESPACE, result)
        }
    }

    override suspend fun onEnableAsync() {
        PortalListener.register()
        unstuckCommand()
    }

    override suspend fun onDisableAsync() {
        ClientUnstuckInstance.clientLoader.onDisable()
    }
}