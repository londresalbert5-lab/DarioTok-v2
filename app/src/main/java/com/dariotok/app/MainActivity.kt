package com.dariotok.app

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.ClipData
import android.app.RecoverableSecurityException
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.IntentSenderRequest
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import org.json.JSONArray
import org.json.JSONObject

internal data class Clip(val id: Long, val uri: Uri, val name: String, val duration: Long, val folder: String)
private enum class Page { FEED, FAVORITES, CAMERA, EDITOR, SETTINGS, PLAYLIST }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        setContent { DarioTokApp() }
    }
}

@Composable
private fun DarioTokApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("dtk", Context.MODE_PRIVATE) }
    var clips by remember { mutableStateOf(emptyList<Clip>()) }
    var granted by remember { mutableStateOf(hasVideoPermission(context)) }
    var page by remember { mutableStateOf(Page.FEED) }
    var favoritePlaybackId by remember { mutableStateOf<Long?>(null) }
    var activePlaylistName by remember { mutableStateOf<String?>(null) }
    var playlists by remember { mutableStateOf(readPlaylists(prefs)) }
    var playlistClip by remember { mutableStateOf<Clip?>(null) }
    var newPlaylistName by remember { mutableStateOf("") }
    var favorites by remember { mutableStateOf(readSet(prefs, "favorites")) }
    var hiddenFolders by remember { mutableStateOf(readSet(prefs, "hidden")) }
    var theme by remember { mutableStateOf(prefs.getString("theme", "dark") ?: "dark") }
    var showFolders by remember { mutableStateOf(false) }
    var showNoteFor by remember { mutableStateOf<Clip?>(null) }
    var noteText by remember { mutableStateOf("") }
    var menuClip by remember { mutableStateOf<Clip?>(null) }
    var pendingDeleteClip by remember { mutableStateOf<Clip?>(null) }
    var deleteMessage by remember { mutableStateOf<String?>(null) }
    var splashVisible by remember { mutableStateOf(true) }
    var splashStarted by remember { mutableStateOf(false) }
    val splashAlpha by animateFloatAsState(targetValue = if (splashStarted) 1f else 0f, animationSpec = tween(850), label = "dtkSplashAlpha")
    val splashScale by animateFloatAsState(targetValue = if (splashStarted) 1f else 0.82f, animationSpec = tween(850), label = "dtkSplashScale")
    LaunchedEffect(Unit) { splashStarted = true; kotlinx.coroutines.delay(1200); splashVisible = false }

    val legacyDeletePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permissionGranted ->
        val clip = pendingDeleteClip
        if (permissionGranted && clip != null) {
            try {
                val deleted = context.contentResolver.delete(clip.uri, null, null)
                if (deleted > 0) {
                    prefs.edit().remove("note_${clip.id}").remove("views_${clip.id}").apply()
                    favorites = favorites - clip.id.toString()
                    prefs.edit().putString("favorites", JSONArray(favorites.toList()).toString()).apply()
                    playlists = playlists.mapValues { (_, ids) -> ids - clip.id.toString() }
                    savePlaylists(prefs, playlists)
                    clips = loadClips(context)
                } else deleteMessage = "O vídeo não foi apagado."
            } catch (e: Exception) {
                deleteMessage = "Não foi possível apagar o vídeo: ${e.localizedMessage ?: "erro desconhecido"}"
            }
        } else deleteMessage = "A permissão de armazenamento foi recusada. O vídeo não foi apagado."
        pendingDeleteClip = null
    }

    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val clip = pendingDeleteClip
        pendingDeleteClip = null
        if (result.resultCode == android.app.Activity.RESULT_OK && clip != null) {
            if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                val deleted = try { context.contentResolver.delete(clip.uri, null, null) } catch (_: Exception) { 0 }
                if (deleted <= 0) { deleteMessage = "O vídeo não foi apagado."; return@rememberLauncherForActivityResult }
            }
            prefs.edit().remove("note_${clip.id}").remove("views_${clip.id}").apply()
            favorites = favorites - clip.id.toString()
            prefs.edit().putString("favorites", JSONArray(favorites.toList()).toString()).apply()
            playlists = playlists.mapValues { (_, ids) -> ids - clip.id.toString() }
            savePlaylists(prefs, playlists)
            clips = loadClips(context)
        } else if (result.resultCode != android.app.Activity.RESULT_OK) {
            deleteMessage = "A eliminação foi cancelada. O vídeo continua no telemóvel."
        }
    }

    val permissions = when {
        Build.VERSION.SDK_INT >= 34 -> arrayOf(Manifest.permission.READ_MEDIA_VIDEO, "android.permission.READ_MEDIA_VISUAL_USER_SELECTED")
        Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_VIDEO)
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        granted = hasVideoPermission(context)
        if (granted) clips = loadClips(context)
    }
    LaunchedEffect(Unit) { if (granted) clips = loadClips(context) else launcher.launch(permissions) }

    val light = theme == "light" || (theme == "auto" && (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_NO)
    val bg = if (light) Color.White else Color.Black
    val fg = if (light) Color.Black else Color.White
    MaterialTheme(colorScheme = if (light) lightColorScheme() else darkColorScheme()) {
        Surface(Modifier.fillMaxSize(), color = bg) {
            if (splashVisible) {
                Box(Modifier.fillMaxSize().background(bg), contentAlignment = Alignment.Center) {
                    Text("DTk", color = fg, fontSize = 54.sp, fontWeight = FontWeight.Black, modifier = Modifier.graphicsLayer(alpha = splashAlpha, scaleX = splashScale, scaleY = splashScale))
                }
            } else Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Box(Modifier.weight(1f)) {
                    when (page) {
                        Page.FEED -> if (!granted) {
                            Box(Modifier.fillMaxSize().background(bg).padding(24.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Permite o acesso aos vídeos para usar o DarioTok.", color = fg)
                                    Spacer(Modifier.height(12.dp))
                                    Button(onClick = { launcher.launch(permissions) }) { Text("Permitir acesso") }
                                }
                            }
                        } else FeedScreen(visibleClips(clips, hiddenFolders), null, favorites, onFavorite = { clip ->
                            favorites = toggle(favorites, clip.id.toString())
                            prefs.edit().putString("favorites", JSONArray(favorites.toList()).toString()).apply()
                        }, onComment = { showNoteFor = it; noteText = prefs.getString("note_${it.id}", "") ?: "" }, onMenu = { menuClip = it }, fg = fg)
                        Page.FAVORITES -> {
                            val favoriteClips = clips.filter { it.id.toString() in favorites }
                            if (favoritePlaybackId == null || favoriteClips.isEmpty()) VideoList(favoriteClips, fg, onSelect = { favoritePlaybackId = it.id })
                            else FeedScreen(favoriteClips, favoritePlaybackId, favorites, onFavorite = { clip ->
                                favorites = toggle(favorites, clip.id.toString())
                                prefs.edit().putString("favorites", JSONArray(favorites.toList()).toString()).apply()
                            }, onComment = { showNoteFor = it; noteText = prefs.getString("note_${it.id}", "") ?: "" }, onMenu = { menuClip = it }, fg = fg, favoritesMode = true, onExit = { favoritePlaybackId = null })
                        }
                        Page.CAMERA -> Placeholder("Câmara", fg)
                        Page.EDITOR -> Placeholder("Editor de vídeos", fg)
                        Page.SETTINGS -> SettingsScreen(theme, { theme = it; prefs.edit().putString("theme", it).apply() }, hiddenFolders, clips.map { it.folder }.distinct().sorted(), { showFolders = true }, fg, playlists, onCreatePlaylist = { name ->
                            if (name.isNotBlank() && name !in playlists) {
                                playlists = playlists + (name to emptySet())
                                savePlaylists(prefs, playlists)
                            }
                        }, onPlayPlaylist = { name -> activePlaylistName = name; page = Page.PLAYLIST })
                        Page.PLAYLIST -> {
                            val ids = playlists[activePlaylistName].orEmpty()
                            val playlistClips = clips.filter { it.id.toString() in ids }
                            FeedScreen(playlistClips, null, favorites, onFavorite = { clip ->
                                favorites = toggle(favorites, clip.id.toString())
                                prefs.edit().putString("favorites", JSONArray(favorites.toList()).toString()).apply()
                            }, onComment = { showNoteFor = it; noteText = prefs.getString("note_${it.id}", "") ?: "" }, onMenu = { menuClip = it }, fg = fg, favoritesMode = true, onExit = { activePlaylistName = null; page = Page.SETTINGS })
                        }
                    }
                }
                BottomBar(page, fg, bg) { page = it }
            }
        }
    }

    if (showFolders) AlertDialog(onDismissRequest = { showFolders = false }, title = { Text("Pastas ocultas") }, text = {
        LazyColumn { items(clips.map { it.folder }.distinct().sorted()) { folder ->
            Row(Modifier.fillMaxWidth().clickable {
                hiddenFolders = hiddenFolders.toMutableSet().also { if (!it.add(folder)) it.remove(folder) }
                prefs.edit().putString("hidden", JSONArray(hiddenFolders.toList()).toString()).apply()
            }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = folder in hiddenFolders, onCheckedChange = {
                    hiddenFolders = hiddenFolders.toMutableSet().also { set -> if (!set.add(folder)) set.remove(folder) }
                    prefs.edit().putString("hidden", JSONArray(hiddenFolders.toList()).toString()).apply()
                })
                Text(folder.ifBlank { "Armazenamento principal" })
            }
        } }
    }, confirmButton = { TextButton(onClick = { showFolders = false }) { Text("Fechar") } })

    showNoteFor?.let { clip ->
        AlertDialog(onDismissRequest = { showNoteFor = null }, title = { Text("Anotação") }, text = {
            OutlinedTextField(value = noteText, onValueChange = { noteText = it }, label = { Text("Comentário pessoal") }, minLines = 3)
        }, confirmButton = { TextButton(onClick = { prefs.edit().putString("note_${clip.id}", noteText).apply(); showNoteFor = null }) { Text("Guardar") } }, dismissButton = { TextButton(onClick = { showNoteFor = null }) { Text("Cancelar") } })
    }
    menuClip?.let { clip ->
        AlertDialog(onDismissRequest = { menuClip = null }, title = { Text(clip.name) }, text = { Column {
            Text("Apagar este vídeo do telemóvel? Esta acção pode ser irreversível.")
            TextButton(onClick = { menuClip = null; playlistClip = clip }) { Text("Adicionar à playlist") }
            if (page == Page.PLAYLIST && activePlaylistName != null) {
                TextButton(onClick = {
                    val name = activePlaylistName!!
                    playlists = playlists.toMutableMap().also { it[name] = it[name].orEmpty() - clip.id.toString() }
                    savePlaylists(prefs, playlists)
                    menuClip = null
                }) { Text("Remover desta playlist") }
            }
        } }, confirmButton = {
            TextButton(onClick = {
                menuClip = null
                pendingDeleteClip = clip
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val request = MediaStore.createDeleteRequest(context.contentResolver, listOf(clip.uri))
                        deleteLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
                    } else if (Build.VERSION.SDK_INT < 29 && ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                        legacyDeletePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        val deleted = context.contentResolver.delete(clip.uri, null, null)
                        if (deleted > 0) {
                            prefs.edit().remove("note_${clip.id}").remove("views_${clip.id}").apply()
                            favorites = favorites - clip.id.toString()
                            prefs.edit().putString("favorites", JSONArray(favorites.toList()).toString()).apply()
                            playlists = playlists.mapValues { (_, ids) -> ids - clip.id.toString() }
                            savePlaylists(prefs, playlists)
                            clips = loadClips(context)
                        } else deleteMessage = "O vídeo não foi apagado."
                        pendingDeleteClip = null
                    }
                } catch (e: RecoverableSecurityException) {
                    if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                        deleteLauncher.launch(IntentSenderRequest.Builder(e.userAction.actionIntent.intentSender).build())
                    } else { pendingDeleteClip = null; deleteMessage = "Não foi possível pedir autorização para apagar." }
                } catch (e: Exception) {
                    pendingDeleteClip = null
                    deleteMessage = "Não foi possível apagar o vídeo: ${e.localizedMessage ?: "erro desconhecido"}"
                }
            }) { Text("Apagar") }
        }, dismissButton = { TextButton(onClick = { menuClip = null }) { Text("Cancelar") } })
    }
    deleteMessage?.let { message ->
        AlertDialog(onDismissRequest = { deleteMessage = null }, title = { Text("Eliminar vídeo") }, text = { Text(message) }, confirmButton = { TextButton(onClick = { deleteMessage = null }) { Text("OK") } })
    }
    playlistClip?.let { clip ->
        AlertDialog(onDismissRequest = { playlistClip = null; newPlaylistName = "" }, title = { Text("Adicionar à playlist") }, text = {
            Column {
                if (playlists.isEmpty()) Text("Ainda não existem playlists. Crie uma abaixo.")
                playlists.keys.sorted().forEach { name ->
                    TextButton(onClick = {
                        val updated = playlists.toMutableMap()
                        updated[name] = updated[name].orEmpty() + clip.id.toString()
                        playlists = updated
                        savePlaylists(prefs, playlists)
                        playlistClip = null
                        newPlaylistName = ""
                    }, modifier = Modifier.fillMaxWidth()) { Text(name) }
                }
                OutlinedTextField(value = newPlaylistName, onValueChange = { newPlaylistName = it }, label = { Text("Nova playlist") }, singleLine = true)
            }
        }, confirmButton = { TextButton(onClick = {
            val name = newPlaylistName.trim()
            if (name.isNotEmpty()) {
                val updated = playlists.toMutableMap()
                updated[name] = updated[name].orEmpty() + clip.id.toString()
                playlists = updated
                savePlaylists(prefs, playlists)
                playlistClip = null
                newPlaylistName = ""
            }
        }) { Text("Criar e adicionar") } }, dismissButton = { TextButton(onClick = { playlistClip = null; newPlaylistName = "" }) { Text("Cancelar") } })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FeedScreen(clips: List<Clip>, startClipId: Long?, favorites: Set<String>, onFavorite: (Clip) -> Unit, onComment: (Clip) -> Unit, onMenu: (Clip) -> Unit, fg: Color, favoritesMode: Boolean = false, onExit: () -> Unit = {}) {
    if (clips.isEmpty()) { Box(Modifier.fillMaxSize().background(Color.Black), Alignment.Center) { Text("Nenhum vídeo até 10 minutos", color = fg) }; return }
    val pager = rememberPagerState(pageCount = { clips.size })
    LaunchedEffect(startClipId) {
        val target = clips.indexOfFirst { it.id == startClipId }
        if (target >= 0 && pager.currentPage != target) pager.scrollToPage(target)
    }
    VerticalPager(state = pager, modifier = Modifier.fillMaxSize()) { index ->
        val clip = clips[index]
        val context = LocalContext.current
        if (index != pager.currentPage) {
            Box(Modifier.fillMaxSize().background(Color.Black))
            return@VerticalPager
        }
        val lifecycleOwner = LocalLifecycleOwner.current
        var viewCount by remember(clip.id) { mutableIntStateOf(context.getSharedPreferences("dtk", Context.MODE_PRIVATE).getInt("views_${clip.id}", 0)) }
        val player = remember(clip.id) {
            ExoPlayer.Builder(context).build().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
                setMediaItem(MediaItem.fromUri(clip.uri)); repeatMode = Player.REPEAT_MODE_ONE; prepare(); playWhenReady = false
            }
        }
        DisposableEffect(player) { onDispose { player.release() } }
        LaunchedEffect(player, pager.currentPage) {
            if (index == pager.currentPage) {
                player.play()
                val key = "views_${clip.id}"
                val count = context.getSharedPreferences("dtk", Context.MODE_PRIVATE).getInt(key, 0) + 1
                context.getSharedPreferences("dtk", Context.MODE_PRIVATE).edit().putInt(key, count).apply()
                viewCount = count
            } else player.pause()
        }
        DisposableEffect(player) {
            val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) player.pause()
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && index == pager.currentPage) player.play()
            }
            val lifecycle = lifecycleOwner.lifecycle
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(factory = { PlayerView(it).apply {
                this.player = player
                useController = false
                setOnClickListener { if (player.isPlaying) player.pause() else player.play() }
            } }, update = { view ->
                view.player = player
                view.setOnClickListener { if (player.isPlaying) player.pause() else player.play() }
            }, modifier = Modifier.fillMaxSize())
            if (favoritesMode) IconButton(onClick = onExit, modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Voltar aos favoritos", tint = Color.White)
            }
            Column(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp, bottom = 30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = { onFavorite(clip) }) { Icon(if (clip.id.toString() in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (clip.id.toString() in favorites) Color.Red else Color.White, modifier = Modifier.size(32.dp)) }
                    Text("Favorito", color = Color.White, fontSize = 10.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = { onComment(clip) }) { Icon(Icons.Default.Comment, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
                    Text("Anotar", color = Color.White, fontSize = 10.sp)
                }
                IconButton(onClick = { val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply { type = "video/*"; putExtra(android.content.Intent.EXTRA_STREAM, clip.uri); clipData = ClipData.newUri(context.contentResolver, clip.name, clip.uri); addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }; context.startActivity(android.content.Intent.createChooser(send, "Partilhar vídeo")) }) { Icon(Icons.Default.Share, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
                IconButton(onClick = { onMenu(clip) }) { Icon(Icons.Default.MoreVert, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
            }
            Column(Modifier.align(Alignment.BottomStart).padding(16.dp).fillMaxWidth(0.78f)) {
                Text(clip.name, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 2)
                Text("${formatDuration(clip.duration)} · $viewCount visualizações", color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun VideoList(clips: List<Clip>, fg: Color, onSelect: (Clip) -> Unit) {
    Column(Modifier.fillMaxSize().background(if (fg == Color.White) Color.Black else Color.White).padding(16.dp)) {
        Text("Favoritos", color = fg, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        LazyColumn { items(clips) { clip -> Text(clip.name, color = fg, modifier = Modifier.fillMaxWidth().clickable { onSelect(clip) }.padding(vertical = 14.dp)) } }
    }
}
@Composable private fun Placeholder(label: String, fg: Color) { Box(Modifier.fillMaxSize().background(Color.Black), Alignment.Center) { Text(label, color = fg) } }

@Composable
private fun SettingsScreen(theme: String, onTheme: (String) -> Unit, hidden: Set<String>, folders: List<String>, onFolders: () -> Unit, fg: Color, playlists: Map<String, Set<String>>, onCreatePlaylist: (String) -> Unit, onPlayPlaylist: (String) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).background(if (fg == Color.White) Color.Black else Color.White).padding(20.dp)) {
        Text("Definições", color = fg, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp)); Text("Tema", color = fg, fontWeight = FontWeight.SemiBold)
        listOf("dark" to "Escuro", "light" to "Claro", "auto" to "Automático").forEach { (value, label) ->
            Row(Modifier.fillMaxWidth().clickable { onTheme(value) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { RadioButton(selected = theme == value, onClick = { onTheme(value) }); Text(label, color = fg) }
        }
        Spacer(Modifier.height(18.dp)); Text("Pastas ocultas", color = fg, fontWeight = FontWeight.SemiBold)
        Text("${hidden.size} pasta(s) ocultada(s) do feed", color = fg.copy(alpha = .7f), modifier = Modifier.padding(vertical = 8.dp))
        Button(onClick = onFolders) { Text("Gerir pastas") }
        Spacer(Modifier.height(20.dp)); Text("Playlists", color = fg, fontWeight = FontWeight.SemiBold)
        var playlistName by remember { mutableStateOf("") }
        OutlinedTextField(value = playlistName, onValueChange = { playlistName = it }, label = { Text("Nome da playlist") }, singleLine = true)
        Button(onClick = { onCreatePlaylist(playlistName.trim()); playlistName = "" }, enabled = playlistName.trim().isNotEmpty()) { Text("Criar playlist") }
        playlists.keys.sorted().forEach { name ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("$name (${playlists[name].orEmpty().size})", color = fg, modifier = Modifier.weight(1f))
                TextButton(onClick = { onPlayPlaylist(name) }) { Text("Reproduzir") }
            }
        }
        Spacer(Modifier.height(20.dp)); Text("DarioTok · DTk", color = fg.copy(alpha = .65f))
    }
}

@Composable
private fun BottomBar(page: Page, fg: Color, bg: Color, onPage: (Page) -> Unit) {
    NavigationBar(containerColor = bg, contentColor = fg) {
        val items = listOf(Page.FEED to Icons.Default.Home, Page.FAVORITES to Icons.Default.Favorite, Page.CAMERA to Icons.Default.CameraAlt, Page.EDITOR to Icons.Default.Edit, Page.SETTINGS to Icons.Default.Settings)
        items.forEach { (target, icon) ->
            NavigationBarItem(selected = page == target, onClick = { onPage(target) }, icon = { Icon(icon, null) }, label = { Text(when (target) { Page.FEED -> "Vídeos"; Page.FAVORITES -> "Favoritos"; Page.CAMERA -> "Câmara"; Page.EDITOR -> "Editor"; Page.SETTINGS -> "Definições"; Page.PLAYLIST -> "Playlist" }, fontSize = 9.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = fg, unselectedIconColor = fg.copy(alpha = .55f), selectedTextColor = fg, unselectedTextColor = fg.copy(alpha = .55f), indicatorColor = bg))
        }
    }
}

private fun hasVideoPermission(context: Context): Boolean {
    val p = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
    if (ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED) return true
    return Build.VERSION.SDK_INT >= 34 && ContextCompat.checkSelfPermission(context, "android.permission.READ_MEDIA_VISUAL_USER_SELECTED") == PackageManager.PERMISSION_GRANTED
}

private fun readPlaylists(prefs: android.content.SharedPreferences): Map<String, Set<String>> = try {
    val json = JSONObject(prefs.getString("playlists", "{}") ?: "{}")
    buildMap {
        val keys = json.keys()
        while (keys.hasNext()) {
            val name = keys.next()
            val arr = json.optJSONArray(name) ?: JSONArray()
            put(name, (0 until arr.length()).map { arr.getString(it) }.toSet())
        }
    }
} catch (_: Exception) { emptyMap() }

private fun savePlaylists(prefs: android.content.SharedPreferences, playlists: Map<String, Set<String>>) {
    val json = JSONObject()
    playlists.forEach { (name, ids) -> json.put(name, JSONArray(ids.toList())) }
    prefs.edit().putString("playlists", json.toString()).apply()
}

private fun readSet(prefs: android.content.SharedPreferences, key: String): Set<String> = try {
    val arr = JSONArray(prefs.getString(key, "[]")); (0 until arr.length()).map { arr.getString(it) }.toSet()
} catch (_: Exception) { emptySet() }

private fun loadClips(context: Context): List<Clip> {
    val result = mutableListOf<Clip>()
    val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    val folderColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Video.Media.RELATIVE_PATH else MediaStore.Video.Media.DATA
    val projection = arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME, MediaStore.Video.Media.DURATION, folderColumn)
    val selection = "${MediaStore.Video.Media.DURATION} > 0 AND ${MediaStore.Video.Media.DURATION} <= ?"
    val args = arrayOf(MAX_DURATION_MS.toString())
    val sort = "${MediaStore.Video.Media.DATE_ADDED} DESC"
    try {
        context.contentResolver.query(collection, projection, selection, args, sort)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val folderCol = cursor.getColumnIndexOrThrow(folderColumn)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol); val uri = ContentUris.withAppendedId(collection, id)
                val duration = cursor.getLong(durCol)
                if (isDurationAllowed(duration)) {
                    val rawFolder = cursor.getString(folderCol).orEmpty()
                    val folder = folderOf(rawFolder, Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                    result += Clip(id, uri, cursor.getString(nameCol) ?: "Vídeo", duration, folder)
                }
            }
        }
    } catch (_: Exception) { }
    return result
}
