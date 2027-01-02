package com.droiddeck.launcher.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droiddeck.launcher.HomeLibrary
import com.droiddeck.launcher.R
import com.droiddeck.launcher.frontend.GameRemoval

private const val NAMES_SHOWN = 8

/** Whether the library can let go of [entry] with its files untouched. A store's game leaves by uninstalling, so not here. */
internal fun canLeaveLibrary(entry: LibraryEntry): Boolean =
    entry.app != null || entry.game?.let { it.gameFiles != null && GameRemoval.kind(it) == GameRemoval.Kind.SHORTCUT } == true

/** The key a game's own page hides it by. */
internal fun hideKeyOf(entry: LibraryEntry): String = entry.game?.let { hideKey(it) } ?: entry.item?.key ?: entry.favoriteKey

internal fun pickedNames(entries: List<LibraryEntry>): String =
    entries.take(NAMES_SHOWN).joinToString(", ") { it.title } + if (entries.size > NAMES_SHOWN) "… (+${entries.size - NAMES_SHOWN})" else ""

@Composable
internal fun BoxScope.PickMark(on: Boolean) {
    val pal = LocalPalette.current
    if (on) Box(Modifier.matchParentSize().background(pal.signal.copy(alpha = 0.22f), RoundedCornerShape(10.dp)).border(2.dp, pal.signal, RoundedCornerShape(10.dp)))
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp)
            .background(if (on) pal.signal else Color.Black.copy(alpha = 0.55f), CircleShape).border(2.dp, if (on) pal.signal else Color.White.copy(alpha = 0.8f), CircleShape),
    ) { if (on) Icon(Icons.Filled.Check, null, tint = pal.onSignal, modifier = Modifier.size(14.dp)) }
}

/** What to do with the picked games, under the grid so it stays in reach while scrolling. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LibraryPickBar(
    chosen: List<LibraryEntry>, allShown: Boolean, a: FrontEndActions, first: FocusRequester, onAll: (Boolean) -> Unit, onDone: () -> Unit,
) {
    val ctx = LocalContext.current
    val some = chosen.isNotEmpty()
    val keys = chosen.map { it.favoriteKey }.toSet()
    val hidden = some && chosen.all { LibraryHidden.isHidden(it) }
    val favorite = some && keys.all { it in LibraryFavorites.keys }
    val leaving = chosen.filter(::canLeaveLibrary)
    val hideFailed = stringResource(R.string.game_hide_failed)
    var tagging by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("library-picks"),
    ) {
        Text(
            stringResource(R.string.soundtracks_selected, chosen.size), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.align(Alignment.CenterVertically).padding(horizontal = 4.dp),
        )
        SecondaryButton(
            stringResource(if (allShown) R.string.soundtracks_deselect_all else R.string.soundtracks_select_all), compact = true,
            modifier = Modifier.focusRequester(first),
        ) { onAll(!allShown) }
        SecondaryButton(stringResource(R.string.library_tags), enabled = some, compact = true) { tagging = true }
        SecondaryButton(stringResource(if (hidden) R.string.game_unhide else R.string.common_hide), enabled = some, compact = true) {
            if (!LibraryHidden.set(ctx, chosen.associate { hideKeyOf(it) to it.game }, !hidden)) Toast.makeText(ctx, hideFailed, Toast.LENGTH_LONG).show()
            onDone()
        }
        SecondaryButton(stringResource(if (favorite) R.string.fm_favorite_remove else R.string.fm_favorite_add), enabled = some, compact = true) {
            LibraryFavorites.set(ctx, keys, !favorite)
            onDone()
        }
        SecondaryButton(
            stringResource(R.string.library_remove) + if (leaving.isEmpty()) "" else " (${leaving.size})", enabled = leaving.isNotEmpty(), compact = true,
        ) { removing = true }
        SecondaryButton(stringResource(R.string.common_close), compact = true, onClick = onDone)
    }
    if (tagging && some) TagPickerDialog(keys) { tagging = false }
    if (removing) ConfirmDialog(
        title = stringResource(R.string.library_remove) + " (${leaving.size})",
        text = pickedNames(leaving) + "\n\n" + stringResource(R.string.library_remove_many),
        confirm = stringResource(R.string.library_remove),
        onConfirm = {
            leaving.mapNotNull { it.app }.forEach { HomeLibrary.set(ctx, it, false) }
            leaving.mapNotNull { it.game }.takeIf { it.isNotEmpty() }?.let(a.onAddedGamesRemoved)
            onDone()
        },
        onDismiss = { removing = false },
    )
}
