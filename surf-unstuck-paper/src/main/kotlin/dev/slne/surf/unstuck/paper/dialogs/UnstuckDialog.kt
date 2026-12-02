@file:Suppress("UnstableApiUsage")
@file:OptIn(NmsUseWithCaution::class)

package dev.slne.surf.unstuck.paper.dialogs

import com.github.shynixn.mccoroutine.folia.launch
import com.github.shynixn.mccoroutine.folia.regionDispatcher
import dev.slne.surf.api.paper.dialog.base
import dev.slne.surf.api.paper.dialog.builder.actionButton
import dev.slne.surf.api.paper.dialog.clearDialogs
import dev.slne.surf.api.paper.dialog.dialog
import dev.slne.surf.api.paper.dialog.type
import dev.slne.surf.api.paper.nms.NmsUseWithCaution
import dev.slne.surf.core.api.SurfCoreApi
import dev.slne.surf.core.api.i18n.SurfTranslationsApi
import dev.slne.surf.core.api.paper.util.surfPlayer
import dev.slne.surf.unstuck.core.client.service.UnstuckService
import dev.slne.surf.unstuck.core.common.usage.UnstuckUsage
import dev.slne.surf.unstuck.core.common.util.WorldLocation
import dev.slne.surf.unstuck.paper.commands.usedUnstuckCache
import dev.slne.surf.unstuck.paper.permission.PermissionRegistry
import dev.slne.surf.unstuck.paper.plugin
import dev.slne.surf.unstuck.paper.utils.canBuildAtOwnLocation
import io.papermc.paper.registry.data.dialog.DialogBase
import kotlinx.coroutines.withContext
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.text.event.ClickCallback
import net.kyori.adventure.text.event.ClickEvent
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.entity.Player
import java.time.ZonedDateTime

private fun translate(language: String, key: String, vararg placeholders: Pair<String, Any?>) =
    SurfTranslationsApi.translate(language, key, *placeholders)

fun createUnstuckDialog(language: String) = dialog {
    base {
        title(translate(language, "unstuck.dialog.title"))
        afterAction(DialogBase.DialogAfterAction.WAIT_FOR_RESPONSE)

        body {
            plainMessage(translate(language, "unstuck.dialog.body"), 400)
        }
    }

    type {
        confirmation(confirmAction(language), cancelAction(language))
    }
}

private fun createNotice(language: String, usage: UnstuckUsage) = dialog {
    val resultKey = usage.result?.let(::noticeKey)

    base {
        title(translate(language, "unstuck.dialog.title"))
        afterAction(DialogBase.DialogAfterAction.NONE)

        body {
            if (resultKey != null) {
                plainMessage(translate(language, resultKey), 400)
            }
        }
    }

    type {
        notice {
            label(translate(language, "unstuck.notice.close-button"))
            tooltip(translate(language, "unstuck.notice.close-hover"))

            action {
                playerCallback {
                    it.clearDialogs()
                }
            }
        }
    }
}

private fun noticeKey(result: UnstuckUsage.DbResult) = when (result) {
    UnstuckUsage.DbResult.SUCCESS -> "unstuck.notice.success"
    UnstuckUsage.DbResult.FAILED_CAN_BUILD -> "unstuck.notice.failed-can-build"
}

private fun alertKey(result: UnstuckUsage.DbResult) = when (result) {
    UnstuckUsage.DbResult.SUCCESS -> "unstuck.alert.success"
    UnstuckUsage.DbResult.FAILED_CAN_BUILD -> "unstuck.alert.failed-can-build"
}

private fun confirmAction(language: String) = actionButton {
    label(translate(language, "unstuck.dialog.confirm-button"))
    tooltip(translate(language, "unstuck.dialog.confirm-hover"))

    action {
        playerCallback { player ->
            plugin.launch {
                val server = player.surfPlayer.currentServer?.name ?: "unknown"

                val location = player.location
                val spawnLocation = player.world.spawnLocation

                val usage = UnstuckUsage(
                    uuid = player.uniqueId,
                    executedAt = ZonedDateTime.now(),
                    server = server,
                    location = WorldLocation(
                        worldUuid = location.world.uid,
                        x = location.x,
                        y = location.y,
                        z = location.z
                    )
                )

                if (player.canBuildAtOwnLocation()) {
                    logWithResult(player, usage, UnstuckUsage.DbResult.FAILED_CAN_BUILD)
                    return@launch
                }

                withContext(plugin.regionDispatcher(spawnLocation)) {
                    player.teleportAsync(spawnLocation)
                    logWithResult(player, usage, UnstuckUsage.DbResult.SUCCESS)

                    usedUnstuckCache.put(player.uniqueId, ZonedDateTime.now())
                }
            }
        }
    }
}

private fun logWithResult(player: Player, usage: UnstuckUsage, result: UnstuckUsage.DbResult) {
    usage.result = result

    plugin.launch {
        UnstuckService.createUsage(usage)
    }

    val x = usage.location.x.round1()
    val y = usage.location.y.round1()
    val z = usage.location.z.round1()
    val coordinates = "$x, $y, $z"
    val worldName = Bukkit.getWorld(usage.location.worldUuid)?.name

    val teleportClick = ClickEvent.callback({
        val staff = it as? Player ?: return@callback
        staff.teleportAsync(
            Location(
                Bukkit.getWorld(usage.location.worldUuid) ?: return@callback,
                usage.location.x,
                usage.location.y,
                usage.location.z
            )
        )
    }, ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build())

    // Same receivers as Bukkit.broadcast(…, ALERT) before: team members with the permission and the console.
    val receivers: List<Audience> =
        Bukkit.getOnlinePlayers().filter { it.hasPermission(PermissionRegistry.ALERT) } + Bukkit.getConsoleSender()

    for (receiver in receivers) {
        val language = SurfCoreApi.language(receiver)
        val alert = translate(
            language,
            alertKey(result),
            "player" to player.name,
            "coordinates" to coordinates,
        ).hoverEvent(
            translate(
                language,
                "unstuck.alert.hover",
                "coordinates" to coordinates,
                "world" to worldName.toString(),
            )
        ).clickEvent(teleportClick)

        receiver.sendMessage(alert)
    }

    player.showDialog(createNotice(SurfCoreApi.language(player), usage))
}

private fun cancelAction(language: String) = actionButton {
    label(translate(language, "unstuck.dialog.cancel-button"))
    tooltip(translate(language, "unstuck.dialog.cancel-hover"))

    action {
        playerCallback { player ->
            player.clearDialogs(true)
        }
    }
}

private fun Double.round1(): Double = kotlin.math.round(this * 10) / 10
