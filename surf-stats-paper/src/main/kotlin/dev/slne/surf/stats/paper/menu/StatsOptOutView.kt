package dev.slne.surf.stats.paper.menu

import com.github.shynixn.mccoroutine.folia.launch
import dev.slne.surf.api.core.messages.adventure.playSound
import dev.slne.surf.api.paper.builder.buildItem
import dev.slne.surf.api.paper.builder.buildLore
import dev.slne.surf.api.paper.builder.displayName
import dev.slne.surf.api.paper.inventory.framework.dsl.layout
import dev.slne.surf.api.paper.inventory.framework.dsl.layoutSlot
import dev.slne.surf.api.paper.inventory.framework.dsl.onItemClick
import dev.slne.surf.api.paper.inventory.framework.modifyConfig
import dev.slne.surf.api.paper.inventory.framework.view.*
import dev.slne.surf.api.paper.inventory.framework.view.container.dsl.blockRow
import dev.slne.surf.api.paper.inventory.framework.view.settings.ViewRows
import dev.slne.surf.api.paper.inventory.framework.view.state.get
import dev.slne.surf.api.paper.inventory.framework.view.state.initialState
import dev.slne.surf.api.paper.inventory.framework.view.state.mutableState
import dev.slne.surf.api.paper.inventory.framework.view.state.set
import dev.slne.surf.core.api.SurfCoreApi
import dev.slne.surf.core.api.i18n.SurfTranslationsApi
import dev.slne.surf.stats.api.model.OptOutType
import dev.slne.surf.stats.core.client.service.OptOutStatisticService
import dev.slne.surf.stats.paper.plugin
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.Material
import org.bukkit.Sound
import org.bukkit.entity.Player

const val CATEGORY_NAME_CUSTOM = "minecraft:custom"
const val STAT_NAME_PLAYTIME = "minecraft:play_time"

private val LOCAL_COLOR = TextColor.color(0x00d492)

val statsOptOutView = surfView("optout") {
    val playtimeOptOutStateHolder = mutableState(false)
    val initialStateHolder = initialState<Boolean>("playtime-opt-in")

    settings {
        navigateBackOnOutsideClick(false)
        rows(ViewRows.THREE)
    }

    containerDefaults {
        blockRow(1)
        blockRow(2, exemptColumns = intArrayOf(4))
        blockRow(3)
    }

    onInit {
        layout {
            empty()
            row("    P    ")
            empty()
        }
    }

    onOpen {
        val title = SurfCoreApi.translate(player, "stats.optout.title")
        modifyConfig {
            title(title)
        }
    }

    onFirstRender {
        val initialState = initialStateHolder[this]
        playtimeOptOutStateHolder[this] = initialState

        layoutSlot('P') {
            updateOnClick()

            onRender {
                it.item = playtimeToggleItem(
                    playtimeOptOutStateHolder[it],
                    SurfCoreApi.language(it.player)
                )
            }

            onItemClick {
                val currentState = playtimeOptOutStateHolder[this]
                val newState = !currentState
                playtimeOptOutStateHolder[this] = newState

                player.playClickSound()

                SurfCoreApi.sendTranslated(
                    player,
                    if (newState) "stats.optout.playtime.enabled" else "stats.optout.playtime.disabled"
                )
            }
        }
    }

    onClose {
        val initialState = initialStateHolder[this]
        val state = playtimeOptOutStateHolder[this]

        if (initialState == state) {
            return@onClose
        }

        val type = if (state) OptOutType.IN else OptOutType.OUT
        plugin.launch {
            OptOutStatisticService.toggleOptOut(
                player.uniqueId,
                CATEGORY_NAME_CUSTOM,
                STAT_NAME_PLAYTIME,
                type
            )
        }
    }
}

private fun playtimeToggleItem(currentState: Boolean, language: String) = buildItem(Material.CLOCK) {
    fun text(key: String): Component =
        SurfTranslationsApi.translate(language, "stats.optout.playtime.$key").colorIfAbsent(LOCAL_COLOR)

    displayName(text("name"))

    buildLore {
        emptyLine()
        +text("description-label")
        +text("description-line-1")
        +text("description-line-2")
        emptyLine()
        +text("status-label")
        +text(if (currentState) "status-enabled" else "status-disabled")
        emptyLine()
        +text("click")
    }
}

private fun Player.playClickSound() {
    this.playSound(true) {
        type(Sound.UI_BUTTON_CLICK)
    }
}
