package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Album
import com.example.model.DesignStyle
import com.example.ui.components.BeePicIcons
import com.example.ui.components.BeePicSystemBarSync
import com.example.ui.components.BeePicTopBar
import com.example.ui.theme.LocalBeePicColors
import com.example.ui.theme.LocalDesignStyle

@Composable
fun ExcludedFoldersScreen(
    excludedPaths: Set<String>,
    excludedAlbums: List<Album>,
    onBack: () -> Unit,
    onIncludePath: (String) -> Unit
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

    val allPaths = excludedPaths.sortedBy { it.lowercase() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BeePicTopBar(
            title = stringResource(R.string.excluded_folders),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(BeePicIcons.ArrowBack, "Back", tint = iconTint)
                }
            }
        )

        Box(modifier = Modifier.fillMaxSize()) {
            if (allPaths.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = BeePicIcons.FolderOff,
                        contentDescription = null,
                        tint = extra.mutedText.copy(alpha = 0.65f),
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.no_excluded_folders),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Excluded folders are hidden only inside BeePic without adding a .nomedia file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.mutedText,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                ) {
                    items(allPaths, key = { it }) { path ->
                        val album = excludedAlbums.find { it.folderPath == path }
                        val title = album?.name ?: java.io.File(path).name.ifEmpty { path }
                        val count = album?.itemCount

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = BeePicIcons.FolderOff,
                                contentDescription = null,
                                tint = extra.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (count != null) "$title  ·  $count" else title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = path,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = { onIncludePath(path) }) {
                                Icon(
                                    BeePicIcons.Restore,
                                    null,
                                    tint = extra.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Include", color = extra.accent)
                            }
                        }
                        HorizontalDivider(color = extra.divider)
                    }
                }
            }
        }
    }
}
