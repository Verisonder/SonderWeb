package com.verisonder.sonderweb.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.verisonder.sonderweb.browser.Browser
import com.verisonder.sonderweb.browser.Tab
import com.verisonder.sonderweb.core.UrlText
import com.verisonder.sonderweb.data.Profiles
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoSession.PermissionDelegate
import org.mozilla.geckoview.GeckoSession.PermissionDelegate.ContentPermission

/**
 * Tap the lock (or the i) in the address: the site's connection, the permissions it was given
 * and its cookies and site data, like other browsers' site panel. Opens from the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteSheet(ui: UiState, tab: Tab) {
    val p = LocalPalette.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: (() -> Unit) -> Unit = { then ->
        scope.launch { state.hide() }.invokeOnCompletion {
            ui.siteInfo = false
            then()
        }
    }
    val host = UrlText.host(tab.url).ifEmpty { tab.url }
    var perms by remember { mutableStateOf<List<ContentPermission>?>(null) }
    var version by remember { mutableStateOf(0) }
    LaunchedEffect(tab.url, version) {
        runCatching {
            Browser.runtime.storageController
                .getPermissions(tab.url, if (tab.isPrivate) null else Profiles.contextId(tab.profile), tab.isPrivate)
                .accept({ list -> perms = list.orEmpty().filter { shown(it.permission) } }, { perms = emptyList() })
        }.onFailure { perms = emptyList() }
    }
    ModalBottomSheet(
        onDismissRequest = { ui.siteInfo = false },
        sheetState = state,
        containerColor = p.bar,
        contentColor = p.text,
        dragHandle = null,
    ) {
        Column(Modifier.navigationBarsPadding().padding(vertical = 8.dp)) {
            Text(
                host,
                color = p.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
            )
            Text(
                tab.url,
                color = p.faint,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 8.dp),
            )

            // The connection.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (tab.secure) Icons.Outlined.Lock else Icons.Outlined.Info,
                    null,
                    tint = if (tab.secure) p.mute else p.danger,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (tab.secure) "Connection is secure" else "Connection is not secure",
                        color = p.text,
                        fontSize = 15.sp,
                    )
                    val sub = if (tab.secure) {
                        tab.certIssuer?.let { "Verified by $it" }
                    } else {
                        "What you send or see here could be read or changed on the way."
                    }
                    if (sub != null) Text(sub, color = p.faint, fontSize = 13.sp)
                }
            }

            // Permissions the site has (allowed, blocked or asking).
            Text(
                "Permissions",
                color = p.faint,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 4.dp),
            )
            val list = perms
            when {
                list == null -> Unit
                list.isEmpty() -> Text(
                    "This site hasn't asked for anything. Camera and microphone are asked each time.",
                    color = p.faint,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                else -> list.forEach { perm ->
                    PermissionRow(perm) { value ->
                        runCatching { Browser.runtime.storageController.setPermission(perm, value) }
                        version++
                    }
                }
            }

            // Cookies and site data: the same as ⋮ › Shred site data (private tabs forget everything anyway).
            if (!tab.isPrivate) {
                Spacer(Modifier.height(6.dp))
                MenuRow(ShredIcon, "Clear cookies and site data") {
                    val site = Browser.siteOf(tab.url)
                    close { ui.shred = site }
                }
            }
        }
    }
}

/** The permissions worth showing: the ones a site asks you about (not the quiet ones we answer ourselves). */
private fun shown(permission: Int): Boolean = when (permission) {
    PermissionDelegate.PERMISSION_GEOLOCATION,
    PermissionDelegate.PERMISSION_MEDIA_KEY_SYSTEM_ACCESS,
    PermissionDelegate.PERMISSION_STORAGE_ACCESS,
    PermissionDelegate.PERMISSION_LOCAL_NETWORK_ACCESS,
    PermissionDelegate.PERMISSION_LOCAL_DEVICE_ACCESS,
    PermissionDelegate.PERMISSION_XR,
    PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE -> true
    else -> false
}

private fun label(perm: ContentPermission): String = when (perm.permission) {
    PermissionDelegate.PERMISSION_GEOLOCATION -> "Location"
    PermissionDelegate.PERMISSION_MEDIA_KEY_SYSTEM_ACCESS -> "Protected (DRM) content"
    PermissionDelegate.PERMISSION_STORAGE_ACCESS ->
        "Cookies on " + UrlText.host(perm.thirdPartyOrigin).ifEmpty { "other sites" }
    PermissionDelegate.PERMISSION_LOCAL_NETWORK_ACCESS,
    PermissionDelegate.PERMISSION_LOCAL_DEVICE_ACCESS -> "Devices on your network"
    PermissionDelegate.PERMISSION_XR -> "Virtual reality"
    PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE -> "Play sound by itself"
    else -> "Permission"
}

/** One permission: tap its value to go Allowed → Blocked → Ask → Allowed. */
@Composable
private fun PermissionRow(perm: ContentPermission, onChange: (Int) -> Unit) {
    val p = LocalPalette.current
    val (text, next) = when (perm.value) {
        ContentPermission.VALUE_ALLOW -> "Allowed" to ContentPermission.VALUE_DENY
        ContentPermission.VALUE_DENY -> "Blocked" to ContentPermission.VALUE_PROMPT
        else -> "Ask" to ContentPermission.VALUE_ALLOW
    }
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label(perm), color = p.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(
            text,
            color = if (perm.value == ContentPermission.VALUE_ALLOW) p.onAccent else p.text,
            fontSize = 14.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (perm.value == ContentPermission.VALUE_ALLOW) p.accent else p.field)
                .clickable { onChange(next) }
                .padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}
