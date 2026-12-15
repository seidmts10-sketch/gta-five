package com.seid.gtavlauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import java.io.IOException

private val Bg = Color(0xFF090A0C)
private val Panel = Color(0xFF15171B)
private val Panel2 = Color(0xFF1D2025)
private val Gold = Color(0xFFF4C542)
private val Muted = Color(0xFF9298A2)
private val White = Color(0xFFF4F4F2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LauncherApp() }
    }
}

@Composable
private fun LauncherApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var tab by remember { mutableStateOf("HOME") }
    var modsRoot by remember { mutableStateOf<DocumentFile?>(null) }
    var currentFolder by remember { mutableStateOf<DocumentFile?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                // SAF grants access only to the folder explicitly selected by the user.
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
                val selected = DocumentFile.fromTreeUri(context, uri)
                modsRoot = selected
                currentFolder = selected
                message = "Mods folder selected"
            } catch (_: SecurityException) {
                message = "Could not access this folder"
            }
        }
    }

    val importPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { sourceUri ->
        if (sourceUri != null) {
            val targetDir = currentFolder
            if (targetDir == null) {
                message = "Choose your Mods folder first"
            } else {
                try {
                    val sourceContext = context
                    val sourceName = sourceUri.lastPathSegment?.substringAfterLast('/') ?: "mod-file"
                    val mime = sourceContext.contentResolver.getType(sourceUri) ?: "application/octet-stream"
                    val cleanName = sourceName.substringAfterLast(':').ifBlank { "mod-file" }
                    val target = targetDir.createFile(mime, cleanName)
                    if (target != null) {
                        sourceContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                            sourceContext.contentResolver.openOutputStream(target.uri)?.use { output ->
                                if (output == null) throw IOException("Cannot write destination")
                                input.copyTo(output)
                            } ?: throw IOException("Cannot open destination")
                        } ?: throw IOException("Cannot read selected file")
                        message = "File imported"
                        refresh++
                    } else {
                        message = "Could not create file in this folder"
                    }
                } catch (e: Exception) {
                    message = "Import failed: ${e.message ?: "unknown error"}"
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Bg, surface = Panel, primary = Gold,
            onPrimary = Color.Black, onBackground = White, onSurface = White
        )
    ) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF101216), contentColor = White) {
                    listOf(
                        Triple("HOME", Icons.Default.Home, "Home"),
                        Triple("MODS", Icons.Default.Folder, "Mods"),
                        Triple("GAMES", Icons.Default.SportsEsports, "Games"),
                        Triple("SETTINGS", Icons.Default.Settings, "Settings")
                    ).forEach { item ->
                        NavigationBarItem(
                            selected = tab == item.first,
                            onClick = { tab = item.first },
                            icon = { Icon(item.second, contentDescription = item.third) },
                            label = { Text(item.third, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Gold,
                                selectedTextColor = Gold,
                                indicatorColor = Color(0xFF302A18),
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            },
            snackbarHost = {
                message?.let { msg ->
                    LaunchedEffect(msg) {
                        kotlinx.coroutines.delay(2600)
                        if (message == msg) message = null
                    }
                    Snackbar(
                        modifier = Modifier.padding(12.dp),
                        containerColor = Panel2,
                        contentColor = White,
                        action = { TextButton(onClick = { message = null }) { Text("OK", color = Gold) } }
                    ) { Text(msg) }
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding)
                    .background(Bg).padding(horizontal = 18.dp)
            ) {
                TopHeader()
                when (tab) {
                    "HOME" -> HomeScreen(onMods = { tab = "MODS" }, onChooseFolder = { folderPicker.launch(null) })
                    "MODS" -> ModsScreen(
                        rootFolder = modsRoot,
                        currentFolder = currentFolder,
                        refresh = refresh,
                        onChooseFolder = { folderPicker.launch(null) },
                        onImport = { importPicker.launch(arrayOf("*/*")) },
                        onCreateFolder = { showCreateDialog = true },
                        onOpenFolder = { currentFolder = it },
                        onBack = {
                            currentFolder = modsRoot
                        },
                        onChanged = { refresh++ },
                        onMessage = { message = it }
                    )
                    "GAMES" -> GamesScreen()
                    else -> SettingsScreen()
                }
            }
        }

        if (showCreateDialog) {
            AlertDialog(
                onDismissRequest = { showCreateDialog = false },
                containerColor = Panel2,
                title = { Text("Create folder", color = White) },
                text = {
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        label = { Text("Folder name") },
                        singleLine = true
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val dir = currentFolder
                        val name = newFolderName.trim()
                        if (name.isNotEmpty() && dir != null) {
                            if (dir.findFile(name) == null && dir.createDirectory(name) != null) {
                                message = "Folder created"
                                refresh++
                            } else message = "Folder already exists or could not be created"
                        } else message = "Choose a folder and enter a name"
                        newFolderName = ""
                        showCreateDialog = false
                    }) { Text("CREATE", color = Gold) }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateDialog = false }) { Text("CANCEL", color = Muted) }
                }
            )
        }
    }
}

@Composable
private fun TopHeader() {
    Row(
        Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("GRAND THEFT AUTO", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("V", color = Gold, fontSize = 27.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.width(7.dp))
                Text("LAUNCHER", color = White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            }
        }
        Box(
            Modifier.size(38.dp).background(Panel2, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Person, contentDescription = null, tint = Gold)
        }
    }
}

@Composable
private fun HomeScreen(onMods: () -> Unit, onChooseFolder: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            Modifier.fillMaxWidth().height(205.dp)
                .background(
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(Color(0xFF3A321C), Color(0xFF17191D), Color(0xFF0D0F12))
                    ),
                    shape = RoundedCornerShape(22.dp)
                ).padding(20.dp)
        ) {
            Column(Modifier.align(Alignment.BottomStart)) {
                Text("WELCOME TO LOS SANTOS", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(7.dp))
                Text("THE CITY IS YOURS.", color = White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("Your GTA V companion hub", color = Muted, fontSize = 12.sp)
            }
            Text("V", Modifier.align(Alignment.TopEnd), color = Color(0x55F4C542), fontSize = 100.sp, fontWeight = FontWeight.Black)
        }
        Text("QUICK ACCESS", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
        ActionCard(Icons.Default.Folder, "MOD MANAGER", "Organize your mod files and folders", onMods)
        ActionCard(Icons.Default.CreateNewFolder, "SET UP MODS FOLDER", "Choose a folder on your device", onChooseFolder)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InfoTile("VERSION", "1.0.0", Modifier.weight(1f))
            InfoTile("PLATFORM", "ANDROID", Modifier.weight(1f))
        }
        Text(
            "This app manages files you choose. It does not include GTA V game data or guarantee that PC mods work on Android.",
            color = Muted, fontSize = 11.sp, lineHeight = 16.sp
        )
    }
}

@Composable
private fun ActionCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).background(Color(0xFF302A18), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Gold)
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Gold)
    }
}

@Composable
private fun InfoTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(14.dp)).padding(14.dp)) {
        Text(label, color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(5.dp))
        Text(value, color = Gold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
private fun ModsScreen(
    rootFolder: DocumentFile?,
    currentFolder: DocumentFile?,
    refresh: Int,
    onChooseFolder: () -> Unit,
    onImport: () -> Unit,
    onCreateFolder: () -> Unit,
    onOpenFolder: (DocumentFile) -> Unit,
    onBack: () -> Unit,
    onChanged: () -> Unit,
    onMessage: (String) -> Unit
) {
    var renameTarget by remember { mutableStateOf<DocumentFile?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<DocumentFile?>(null) }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("MOD MANAGER", color = White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Text("Manage your selected local folder", color = Muted, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallAction("CHOOSE FOLDER", Icons.Default.FolderOpen, onChooseFolder, Modifier.weight(1f))
            SmallAction("IMPORT FILE", Icons.Default.FileUpload, onImport, Modifier.weight(1f), enabled = currentFolder != null)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallAction("NEW FOLDER", Icons.Default.CreateNewFolder, onCreateFolder, Modifier.weight(1f), enabled = currentFolder != null)
            SmallAction("ROOT", Icons.Default.Home, onBack, Modifier.weight(1f), enabled = rootFolder != null)
        }

        if (currentFolder == null) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FolderOff, contentDescription = null, tint = Gold, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("No Mods folder selected", color = White, fontWeight = FontWeight.Bold)
                    Text("Choose a folder to start managing files.", color = Muted, fontSize = 12.sp)
                }
            }
        } else {
            val children = remember(currentFolder, refresh) {
                try { currentFolder.listFiles().sortedWith(compareBy<DocumentFile>({ !it.isDirectory }, { it.name?.lowercase() ?: "" })) }
                catch (_: Exception) { emptyList() }
            }
            Text("${children.size} ITEMS", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
            if (children.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("This folder is empty. Import a mod file or create a folder.", color = Muted, fontSize = 12.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(bottom = 14.dp)
                ) {
                    items(children, key = { it.uri.toString() }) { file ->
                        Row(
                            Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (file.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                                contentDescription = null, tint = Gold
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(
                                Modifier.weight(1f).clickable(enabled = file.isDirectory) {
                                    onOpenFolder(file)
                                }
                            ) {
                                Text(file.name ?: "Unnamed", color = White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(if (file.isDirectory) "FOLDER" else "${file.length()} BYTES", color = Muted, fontSize = 9.sp)
                            }
                            IconButton(onClick = {
                                renameTarget = file
                                renameValue = file.name ?: ""
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Rename", tint = Muted)
                            }
                            IconButton(onClick = { deleteTarget = file }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFE07878))
                            }
                        }
                    }
                }
            }
        }
    }

    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = Panel2,
            title = { Text("Rename item", color = White) },
            text = {
                OutlinedTextField(value = renameValue, onValueChange = { renameValue = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    val ok = renameTarget?.renameTo(renameValue.trim()) ?: false
                    onMessage(if (ok) "Renamed" else "Rename failed")
                    renameTarget = null
                    onChanged()
                }) { Text("SAVE", color = Gold) }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("CANCEL", color = Muted) } }
        )
    }
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Panel2,
            title = { Text("Delete item?", color = White) },
            text = { Text("This removes the selected item from the chosen folder.", color = Muted) },
            confirmButton = {
                TextButton(onClick = {
                    val ok = deleteTarget?.delete() ?: false
                    onMessage(if (ok) "Deleted" else "Delete failed")
                    deleteTarget = null
                    onChanged()
                }) { Text("DELETE", color = Color(0xFFE07878)) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("CANCEL", color = Muted) } }
        )
    }
}

@Composable
private fun SmallAction(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold, disabledContentColor = Muted)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(title, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GamesScreen() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("GAMES", color = White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Box(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("GRAND THEFT AUTO V", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("Game companion", color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "This launcher does not contain the game, download game files, or launch a GTA V Android port. Compatibility depends on the game build and device.",
                    color = Muted, fontSize = 12.sp, lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun SettingsScreen() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("SETTINGS", color = White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        InfoTile("APPLICATION", "GTAV Premium Launcher", Modifier.fillMaxWidth())
        InfoTile("VERSION", "1.0.0", Modifier.fillMaxWidth())
        InfoTile("DESIGN", "Premium / Dark / Gold", Modifier.fillMaxWidth())
        Text("Folder access is granted by you through Android's system folder picker.", color = Muted, fontSize = 12.sp)
    }
}
