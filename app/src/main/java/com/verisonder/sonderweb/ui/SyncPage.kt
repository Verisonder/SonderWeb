package com.verisonder.sonderweb.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.browser.Vpn
import org.mozilla.geckoview.IPProtectionController.ProxyState
import com.verisonder.sonderweb.sync.FxSync
import com.verisonder.sonderweb.sync.SavedPassword

/** Starts signing in: turns Firefox Sync on and opens Mozilla's sign-in page in a tab. */
internal fun startSignIn(ui: UiState) {
    FxSync.turn(true)
    FxSync.signIn { url ->
        ui.panel = Panel.None
        Browser.newTab(url, isPrivate = false)
    }
}

/** Opens a page of Mozilla's (managing your account) in a tab. */
private fun openInTab(ui: UiState, url: String) {
    ui.panel = Panel.None
    Browser.newTab(url, isPrivate = false)
}

/**
 * The top of Settings in SonderWeb Sync: signed out, "Sign in"; signed in, your account's
 * picture, name and email, opening Account and sync.
 */
@Composable
internal fun AccountCard(ui: UiState, onOpen: () -> Unit) {
    val p = LocalPalette.current
    val signedIn = FxSync.signedIn
    Row(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 14.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(p.field)
            .clickable { if (signedIn) onOpen() else startSignIn(ui) }
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(if (signedIn) FxSync.avatar else null, 56)
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            if (signedIn) {
                Text(
                    FxSync.displayName?.takeIf { it.isNotBlank() } ?: "Mozilla account",
                    color = p.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (FxSync.needsSignIn) "Sign in again to keep syncing" else FxSync.email.orEmpty(),
                    color = if (FxSync.needsSignIn) p.danger else p.faint,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text("Sign in", color = p.text, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Text("Sync bookmarks, history, open tabs, passwords, addresses and cards with Firefox on your other devices.", color = p.faint, fontSize = 14.sp)
            }
        }
    }
}

/** Your account's picture, or a round person mark when there's none. */
@Composable
private fun Avatar(picture: android.graphics.Bitmap?, size: Int) {
    val image = remember(picture) { picture?.asImageBitmap() }
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF00B3F4), Color(0xFF9059FF)))),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(image, "Your account's picture", Modifier.size(size.dp), contentScale = ContentScale.Crop)
        } else {
            Icon(Icons.Outlined.Person, null, tint = Color.White, modifier = Modifier.size((size * 0.58f).dp))
        }
    }
}

/** Settings › Account and sync: your account, syncing, this phone's name, what to sync, passwords. */
@Composable
internal fun SyncPage(ui: UiState) {
    var signingOut by remember { mutableStateOf(false) }
    var showPasswords by remember { mutableStateOf(false) }
    var showAddresses by remember { mutableStateOf(false) }
    var showCards by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }

    if (!FxSync.signedIn) {
        AccountCard(ui) {}
        Hint(
            "Your bookmarks, history, open tabs, passwords, addresses and cards come over from Firefox, and what you " +
                "add here goes to your other devices. It's all encrypted on this phone first: Mozilla can't read it. SonderWeb Sync signs in as Firefox for Android.",
        )
    } else {
        // Your account at the top, as on the main page.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(FxSync.avatar, 64)
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                val p = LocalPalette.current
                Text(
                    FxSync.displayName?.takeIf { it.isNotBlank() } ?: "Mozilla account",
                    color = p.text,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(FxSync.email.orEmpty(), color = p.faint, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Group {
            if (FxSync.needsSignIn) {
                ActionRow("Sign in again", "Your account asks you to sign in again to keep syncing") { startSignIn(ui) }
            }
            ActionRow("Manage account", "Change your password, manage data collection, or delete your account") {
                FxSync.manageAccount { openInTab(ui, it) }
            }
            ActionRow(
                "Sync now",
                when {
                    FxSync.syncing -> "Syncing…"
                    FxSync.lastSynced > 0 -> "Last synced " + DateUtils.getRelativeTimeSpanString(
                        FxSync.lastSynced,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS,
                    )
                    else -> "Not synced yet"
                },
            ) { FxSync.sync() }
            ActionRow("Device name", FxSync.deviceName) { renaming = true }
            ActionRow("Sign out", "Everything stays on this phone", danger = true) { signingOut = true }
        }
        FxSync.problem?.let { Hint(it) }

        VpnGroup(ui)

        GroupTitle("Choose what to sync")
        Group {
            Toggle("Bookmarks", null, FxSync.syncBookmarks) { FxSync.changeSyncBookmarks(it) }
            Toggle("History", null, FxSync.syncHistory) { FxSync.changeSyncHistory(it) }
            Toggle("Open tabs", "See your other devices' tabs (Tabs › From other devices)", FxSync.syncTabs) {
                FxSync.changeSyncTabs(it)
            }
            Toggle("Passwords", null, FxSync.syncPasswords) { FxSync.changeSyncPasswords(it) }
            Toggle("Addresses", null, FxSync.syncAddresses) { FxSync.changeSyncAddresses(it) }
            Toggle("Payment cards", null, FxSync.syncCards) { FxSync.changeSyncCards(it) }
        }
        Hint("SonderWeb syncs when you open and leave it, after changes, and every 15 minutes while it's open.")
    }

    GroupTitle("Passwords")
    Group {
        Toggle(
            "Save and fill passwords",
            "Offers to save the passwords you sign in with, and fills them in",
            FxSync.enabled && FxSync.fillPasswords,
        ) { FxSync.changeFillPasswords(it) }
        if (FxSync.enabled) {
            ActionRow(
                "Saved passwords",
                when (FxSync.passwordCount) {
                    0 -> "None yet"
                    1 -> "1 saved"
                    else -> "${FxSync.passwordCount} saved"
                },
            ) { showPasswords = true }
        }
    }

    GroupTitle("Addresses")
    Group {
        Toggle(
            "Save and fill addresses",
            "Offers to save the addresses you type into forms, and fills them in",
            FxSync.enabled && FxSync.fillAddresses,
        ) { FxSync.changeFillAddresses(it) }
        if (FxSync.enabled) {
            ActionRow("Saved addresses", countText(FxSync.addressCount)) { showAddresses = true }
        }
    }

    GroupTitle("Payment cards")
    Group {
        Toggle(
            "Save and fill payment cards",
            "Offers to save the cards you type into forms, and fills them in",
            FxSync.enabled && FxSync.fillCards,
        ) { FxSync.changeFillCards(it) }
        if (FxSync.enabled) {
            ActionRow("Saved cards", countText(FxSync.cardCount)) { showCards = true }
        }
    }
    Hint("Which forms get filled is up to the engine: it recognises address and card forms by country.")

    if (renaming) {
        val p = LocalPalette.current
        var name by remember { mutableStateOf(FxSync.deviceName) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            containerColor = p.card,
            title = { Text("Device name", color = p.text, fontSize = 18.sp) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(64) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = p.text,
                        unfocusedTextColor = p.text,
                        focusedBorderColor = p.accent,
                        unfocusedBorderColor = p.line,
                        cursorColor = p.accent,
                    ),
                )
            },
            confirmButton = {
                TextButton({
                    renaming = false
                    FxSync.renameDevice(name)
                }) { Text("Save", color = p.accent) }
            },
            dismissButton = { TextButton({ renaming = false }) { Text("Cancel", color = p.text) } },
        )
    }
    if (signingOut) {
        val p = LocalPalette.current
        AlertDialog(
            onDismissRequest = { signingOut = false },
            containerColor = p.card,
            title = { Text("Sign out?", color = p.text, fontSize = 18.sp) },
            text = { Text("Syncing stops. Your bookmarks, history, passwords, addresses and cards stay on this phone.", color = p.mute) },
            confirmButton = {
                TextButton({
                    signingOut = false
                    FxSync.signOut()
                }) { Text("Sign out", color = p.danger) }
            },
            dismissButton = { TextButton({ signingOut = false }) { Text("Cancel", color = p.text) } },
        )
    }
    if (showPasswords) PasswordsDialog { showPasswords = false }
    if (showAddresses) AddressesDialog { showAddresses = false }
    if (showCards) CardsDialog { showCards = false }
}

/** Firefox's free built-in VPN: on/off, where to come out, data left, the address bar mark. */
@Composable
private fun VpnGroup(ui: UiState) {
    val ctx = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    LaunchedEffect(FxSync.vpnAllowed) { Vpn.refresh() }

    GroupTitle("VPN")
    Group {
        if (!FxSync.vpnAllowed) {
            ActionRow("Set up the VPN", "Sign in again once to let SonderWeb use your account's VPN") { startSignIn(ui) }
        } else {
            val place = Vpn.country?.let { Vpn.name(it) } ?: "Recommended location"
            Toggle(
                "VPN",
                when {
                    Vpn.busy -> "Turning on…"
                    Vpn.on -> "On · $place"
                    Vpn.wanted && Vpn.state == ProxyState.PAUSED -> "Paused: this month's data is used up"
                    else -> "Hides your IP address from the sites you visit"
                },
                Vpn.wanted,
            ) { Vpn.turn(it) }
            ActionRow("Location", place) { picking = true }
            if (Vpn.allowance > 0) {
                val left = android.text.format.Formatter.formatShortFileSize(ctx, Vpn.remaining.coerceAtLeast(0))
                val all = android.text.format.Formatter.formatShortFileSize(ctx, Vpn.allowance)
                ActionRow("Data this month", "$left of $all left" + (Vpn.resetsAt?.let { " · resets " + Vpn.day(it) } ?: ""))
            }
            Toggle("Show in the address bar", "A small key next to the site while the VPN is on", Vpn.showInBar) {
                Vpn.changeShowInBar(it)
            }
        }
    }
    Vpn.problem?.let { Hint(it) }
    Hint(
        "Firefox's free built-in VPN, with your Mozilla account. It covers SonderWeb's tabs (private ones too), not other apps. " +
            "Mozilla decides the regions it's offered in and the monthly data.",
    )

    if (picking) {
        val p = LocalPalette.current
        AlertDialog(
            onDismissRequest = { picking = false },
            containerColor = p.card,
            title = { Text("VPN location", color = p.text, fontSize = 18.sp) },
            text = {
                LazyColumn(Modifier.heightIn(max = 440.dp).clip(RoundedCornerShape(14.dp))) {
                    item {
                        Choice("Recommended", Vpn.country == null, "The fastest place for you") {
                            Vpn.changeCountry(null)
                            picking = false
                        }
                    }
                    items(Vpn.countries.filter { it.available || it.code == Vpn.country }, key = { it.code }) { c ->
                        Choice(Vpn.name(c.code), Vpn.country == c.code) {
                            Vpn.changeCountry(c.code)
                            picking = false
                        }
                    }
                    if (Vpn.countries.isEmpty()) {
                        item { Text("Loading the places…", color = p.faint, modifier = Modifier.padding(16.dp)) }
                    }
                }
            },
            confirmButton = { TextButton({ picking = false }) { Text("Done", color = p.accent) } },
        )
    }
}

private fun countText(n: Int) = when (n) {
    0 -> "None yet"
    1 -> "1 saved"
    else -> "$n saved"
}

@Composable
private fun ActionRow(title: String, sub: String?, danger: Boolean = false, onClick: (() -> Unit)? = null) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(p.field)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 64.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(title, color = if (danger) p.danger else p.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!sub.isNullOrBlank()) Text(sub, color = p.faint, fontSize = 13.sp)
    }
}

/**
 * The saved passwords: search them, tap one to show its password, copy, edit or delete it, and add
 * one yourself. Changes reach Firefox on your other devices at the next sync.
 */
@Composable
private fun PasswordsDialog(onClose: () -> Unit) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    var list by remember { mutableStateOf<List<SavedPassword>?>(null) }
    var shown by remember { mutableStateOf<String?>(null) }
    var version by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    // The password being edited, or a blank one being added (id ""); null: none.
    var editing by remember { mutableStateOf<SavedPassword?>(null) }
    LaunchedEffect(version) { FxSync.listPasswords { list = it } }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = p.card,
        title = { Text("Saved passwords", color = p.text, fontSize = 18.sp) },
        text = {
            val l = list
            Column {
                if (l != null && l.size > 1) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text("Search", color = p.faint) },
                        colors = passwordFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                val q = query.trim()
                val found = l?.filter { q.isEmpty() || it.site.contains(q, ignoreCase = true) || it.username.contains(q, ignoreCase = true) }
                when {
                    l == null -> Text("Loading…", color = p.faint)
                    l.isEmpty() -> Text("No saved passwords yet.", color = p.faint)
                    found.isNullOrEmpty() -> Text("Nothing found for \"$q\".", color = p.faint)
                    else -> LazyColumn(Modifier.heightIn(max = 400.dp)) {
                        items(found.orEmpty(), key = { it.id }) { login ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { shown = if (shown == login.id) null else login.id }
                                    .padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(login.site, color = p.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(login.username.ifBlank { "(no username)" }, color = p.faint, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (shown == login.id) {
                                        Text(login.password, color = p.text, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }
                                if (shown == login.id) {
                                    IconButtonSmall(Icons.Outlined.Edit, "Edit", size = 40) { editing = login }
                                }
                                IconButtonSmall(Icons.Outlined.ContentCopy, "Copy password", size = 40) {
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Password", login.password))
                                }
                                Spacer(Modifier.width(2.dp))
                                IconButtonSmall(Icons.Outlined.DeleteOutline, "Delete", size = 40, tint = Color(0xFFE57373)) {
                                    FxSync.deletePassword(login.id) { version++ }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Done", color = p.accent) } },
        dismissButton = {
            TextButton(onClick = { editing = SavedPassword("", "", "", "") }) { Text("Add", color = p.accent) }
        },
    )
    editing?.let { login ->
        PasswordEditDialog(login, onClose = { editing = null }) {
            editing = null
            version++
        }
    }
}

@Composable
private fun passwordFieldColors() = LocalPalette.current.let { p ->
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = p.text,
        unfocusedTextColor = p.text,
        focusedBorderColor = p.accent,
        unfocusedBorderColor = p.line,
        cursorColor = p.accent,
        focusedLabelColor = p.accent,
        unfocusedLabelColor = p.mute,
    )
}

/** Edit a saved password (its site stays), or add one (id ""): site, username, password. */
@Composable
private fun PasswordEditDialog(login: SavedPassword, onClose: () -> Unit, onSaved: () -> Unit) {
    val p = LocalPalette.current
    val adding = login.id.isEmpty()
    var site by remember { mutableStateOf(login.site) }
    var user by remember { mutableStateOf(login.username) }
    var pass by remember { mutableStateOf(login.password) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = p.card,
        title = { Text(if (adding) "Add password" else login.site, color = p.text, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column {
                if (adding) {
                    OutlinedTextField(
                        value = site,
                        onValueChange = { site = it },
                        label = { Text("Site") },
                        placeholder = { Text("example.com", color = p.faint) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        colors = passwordFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                }
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text("Username") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = passwordFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Password") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace),
                    colors = passwordFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = p.danger, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && pass.isNotEmpty() && (!adding || site.isNotBlank()),
                onClick = {
                    saving = true
                    error = null
                    FxSync.savePassword(login.id.ifEmpty { null }, site, user.trim(), pass) { why ->
                        saving = false
                        if (why == null) onSaved() else error = why
                    }
                },
            ) { Text("Save", color = p.accent) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel", color = p.text) } },
    )
}

/**
 * SonderWeb Sync, the first time it opens: asks whether to sign in to Firefox Sync. Asked once;
 * "Not now" leaves it off (Settings › Firefox Sync turns it on any time).
 */
@Composable
internal fun FirstSyncAsk(ui: UiState) {
    var show by remember { mutableStateOf(FxSync.shouldAskFirst()) }
    if (!show) return
    val p = LocalPalette.current
    fun done() {
        show = false
        FxSync.askedFirst()
    }
    AlertDialog(
        onDismissRequest = { done() },
        containerColor = p.card,
        title = { Text("Sign in to Firefox Sync?", color = p.text, fontSize = 18.sp) },
        text = {
            Text(
                "Use your Mozilla account to bring your bookmarks, history, open tabs, passwords, addresses and cards from Firefox, and keep " +
                    "them in step on all your devices. It's all encrypted on this phone first: Mozilla can't read it.",
                color = p.mute,
            )
        },
        confirmButton = {
            TextButton({
                done()
                startSignIn(ui)
            }) { Text("Sign in", color = p.accent) }
        },
        dismissButton = {
            TextButton({ done() }) { Text("Not now", color = p.text) }
        },
    )
}
