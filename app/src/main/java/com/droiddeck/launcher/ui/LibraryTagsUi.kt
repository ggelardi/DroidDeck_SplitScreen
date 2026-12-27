package com.droiddeck.launcher.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droiddeck.launcher.R

/** The game's tags beside its size, and the way to change them: one stop for a controller, however many tags there are. */
@Composable
internal fun TagChips(key: String) {
    val ctx = LocalContext.current
    val pal = LocalPalette.current
    remember { LibraryTags.load(ctx) }
    var picking by remember(key) { mutableStateOf(false) }
    val src = remember { MutableInteractionSource() }
    val hot = rememberHot(src)
    val open = { picking = true }
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag("game-tags").clip(CircleShape).glideBorder(hot, CircleShape, pal.signal)
            .hoverable(src).clickable(interactionSource = src, indication = LocalIndication.current, role = Role.Button, onClick = open)
            .controllerConfirm(onClick = open),
    ) {
        for (tag in sortedTags(LibraryTags.byGame[key].orEmpty())) StatusChip(tag)
        StatusChip(stringResource(R.string.library_tags), Icons.Filled.Add)
    }
    if (picking) TagPickerDialog(key) { picking = false }
}

@Composable
private fun TagPickerDialog(key: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val shown = rememberShown(onDismiss)
    val close = { shown.targetState = false }
    val first = remember { FocusRequester() }
    var query by remember { mutableStateOf("") }
    var managing by remember { mutableStateOf(false) }
    val own = LibraryTags.byGame[key].orEmpty()
    val found = searchTags(LibraryTags.names, query)
    val typed = tagFor(query, LibraryTags.names)
    val fresh = typed?.takeIf { it !in LibraryTags.names }
    val submit = {
        if (typed != null) LibraryTags.add(ctx, key, typed)
        query = ""
    }
    LaunchedEffect(Unit) { focusWithinFrames({ false }) { first } }
    AppDialog(shown, close, "tagPicker", wide = false, maxWidth = 460.dp, scrollable = false) {
        DialogTitleRow(stringResource(R.string.library_tags), onClose = close)
        AdbTextField(
            value = query, onValueChange = { query = it }, label = "", keyboardType = KeyboardType.Text, imeAction = ImeAction.Done,
            placeholder = stringResource(R.string.library_tags_search), compact = true, showLabel = false, onDone = submit,
        )
        // A ticked row would otherwise scroll the list to itself each time it comes into view.
        CompositionLocalProvider(LocalRevealChecked provides false) {
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 340.dp).testTag("tag-list")) {
                if (fresh != null) item(key = "\tnew") {
                    MenuItem(
                        stringResource(R.string.stores_itch_tag_add) + ": " + fresh, checked = false,
                        leading = { Icon(Icons.Filled.Add, null) }, onClick = submit,
                    )
                }
                itemsIndexed(found, key = { _, tag -> tag }) { i, tag ->
                    MenuItem(tag, checked = tag in own, focusRequester = if (i == 0) first else null) { LibraryTags.toggle(ctx, key, tag) }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            SecondaryButton(stringResource(R.string.library_tags_manage), compact = true) { managing = true }
            Spacer(Modifier.weight(1f))
            SecondaryButton(stringResource(R.string.common_ok), compact = true, onClick = close)
        }
    }
    if (managing) ManageTagsDialog { managing = false }
}

@Composable
internal fun ManageTagsRow() {
    var managing by remember { mutableStateOf(false) }
    ActionRow(
        stringResource(R.string.library_tags_manage), stringResource(R.string.library_tags_manage_hint),
        stringResource(R.string.common_edit), onClick = { managing = true },
    )
    if (managing) ManageTagsDialog { managing = false }
}

@Composable
private fun ManageTagsDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    remember { LibraryTags.load(ctx) }
    val shown = rememberShown(onDismiss)
    val close = { shown.targetState = false }
    var query by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<String?>(null) }
    AppDialog(shown, close, "tagManager", wide = false, maxWidth = 460.dp, scrollable = false) {
        DialogTitleRow(stringResource(R.string.library_tags_manage), onClose = close)
        AdbTextField(
            value = query, onValueChange = { query = it }, label = "", keyboardType = KeyboardType.Text, imeAction = ImeAction.Done,
            placeholder = stringResource(R.string.store_search), compact = true, showLabel = false,
        )
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 380.dp).testTag("tag-manager")) {
            itemsIndexed(searchTags(LibraryTags.names, query), key = { _, tag -> tag }) { _, tag ->
                val games = LibraryTags.byGame.values.count { tag in it }
                Row(
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        if (games > 0) "$tag ($games)" else tag, fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                    )
                    SmallIconButton(Icons.Filled.Edit, stringResource(R.string.libraries_rename) + ": " + tag, tint = LocalPalette.current.signal) { renaming = tag }
                    SmallIconButton(Icons.Filled.Delete, stringResource(R.string.common_delete) + ": " + tag, tint = MaterialTheme.colorScheme.error) { deleting = tag }
                }
            }
        }
    }
    renaming?.let { tag ->
        TextEntryDialog(stringResource(R.string.libraries_rename), tag, onDismiss = { renaming = null }) { LibraryTags.rename(ctx, tag, it) }
    }
    deleting?.let { tag ->
        ConfirmDialog(
            title = stringResource(R.string.soundtracks_delete_title, tag), text = stringResource(R.string.library_tags_delete_body),
            confirm = stringResource(R.string.common_delete), onConfirm = { LibraryTags.delete(ctx, tag) }, onDismiss = { deleting = null },
        )
    }
}
