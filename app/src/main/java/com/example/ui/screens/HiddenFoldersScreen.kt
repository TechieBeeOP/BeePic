package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Album
import com.example.model.DesignStyle
import com.example.model.UserSettings
import com.example.ui.components.BeePicDialogSurface
import com.example.ui.components.BeePicIcons
import com.example.ui.components.BeePicSystemBarSync
import com.example.ui.components.BeePicTopBar
import com.example.ui.theme.LocalBeePicColors
import com.example.ui.theme.LocalDesignStyle

@Composable
fun HiddenFoldersScreen(
    hiddenAlbums: List<Album>,
    settings: UserSettings,
    isVaultUnlocked: Boolean,
    hasAllFilesAccess: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onUnhideFolder: (Album) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onBiometricSuccess: () -> Unit,
    onLockNow: () -> Unit
) {
    val extra = LocalBeePicColors.current
    val designStyle = LocalDesignStyle.current
    val iconTint = if (designStyle == DesignStyle.MATERIAL_3) extra.onAccent
    else MaterialTheme.colorScheme.onSurface
    val statusBarDarkIcons = if (designStyle == DesignStyle.MATERIAL_3) {
        extra.accent.luminance() > 0.62f
    } else !extra.isDark

    BeePicSystemBarSync(
        darkStatusBarIcons = statusBarDarkIcons,
        darkNavBarIcons = !extra.isDark
    )

    if (settings.vaultEnabled && !isVaultUnlocked) {
        VaultLockScreen(
            biometricEnabled = settings.biometricEnabled,
            onBack = onBack,
            onVerifyPin = onVerifyPin,
            onBiometricSuccess = onBiometricSuccess
        )
        return
    }

    LaunchedEffect(Unit) { onRefresh() }

    var unhideTarget by remember { mutableStateOf<Album?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BeePicTopBar(
            title = stringResource(R.string.hidden_folders),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(BeePicIcons.ArrowBack, "Back", tint = iconTint)
                }
            },
            actions = {
                if (settings.vaultEnabled) {
                    IconButton(onClick = {
                        onLockNow()
                        onBack()
                    }) {
                        Icon(BeePicIcons.Lock, "Lock Vault", tint = iconTint)
                    }
                }
                IconButton(onClick = onRefresh) {
                    Icon(BeePicIcons.Refresh, "Refresh", tint = iconTint)
                }
            }
        )

        Box(modifier = Modifier.fillMaxSize()) {
            if (hiddenAlbums.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = BeePicIcons.VisibilityOff,
                        contentDescription = null,
                        tint = extra.mutedText.copy(alpha = 0.65f),
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.no_hidden_folders),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (hasAllFilesAccess) {
                            "Long-press any album on the home screen and choose Hide Folder (.nomedia)."
                        } else {
                            "Enable All Files Access in Settings to discover and manage .nomedia folders."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.mutedText,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(settings.albumColumns),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                ) {
                    items(hiddenAlbums, key = { it.bucketId }) { album ->
                        FlatAlbumCard(
                            album = album,
                            onClick = { onAlbumClick(album) },
                            onLongClick = { unhideTarget = album }
                        )
                    }
                }
            }
        }
    }

    unhideTarget?.let { album ->
        Dialog(onDismissRequest = { unhideTarget = null }) {
            BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Icon(BeePicIcons.Visibility, null, tint = extra.accent, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Unhide '${album.name}'?",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "This removes the .nomedia file so the folder reappears in Albums and other gallery apps.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.mutedText
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { unhideTarget = null },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, extra.dialogOutline),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = {
                                onUnhideFolder(album)
                                unhideTarget = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extra.accent,
                                contentColor = extra.onAccent
                            ),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text("Unhide")
                        }
                    }
                }
            }
        }
    }
}
