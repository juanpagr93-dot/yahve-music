package com.yahvemusic.app

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.Executor
import kotlinx.coroutines.launch

private val Ink = Color(0xFF090909)
private val Panel = Color(0xFF171717)
private val Gold = Color(0xFFD6B15E)
private val Muted = Color(0xFFAAA7A0)
private val Paper = Color(0xFFF7F3E9)

class MainActivity : ComponentActivity() {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController by mutableStateOf<MediaController?>(null)
    private var playbackState by mutableStateOf("Conecta una fuente autorizada para reproducir")
    private lateinit var favoritesStore: FavoritesStore
    private lateinit var playlistsStore: PlaylistsStore
    private var favoriteEpisodes by mutableStateOf<List<PodcastEpisode>>(emptyList())
    private var playlists by mutableStateOf<List<MusicPlaylist>>(emptyList())

    private val mainExecutor = Executor { command -> runOnUiThread(command) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        favoritesStore = FavoritesStore(applicationContext)
        playlistsStore = PlaylistsStore(applicationContext)
        favoriteEpisodes = favoritesStore.getAll()
        playlists = playlistsStore.getAll()
        connectPlaybackService()
        setContent {
            YahveMusicApp(
                player = mediaController,
                playbackState = playbackState,
                onPlayPause = {
                    val player = mediaController
                    if (player != null && player.mediaItemCount > 0) {
                        if (player.isPlaying) player.pause() else player.play()
                    }
                },
                favoriteEpisodes = favoriteEpisodes,
                playlists = playlists,
                onCreatePlaylist = { name -> playlists = playlistsStore.create(name) },
                onAddFavoritesToPlaylist = { id -> playlists = playlistsStore.addEpisodes(id, favoriteEpisodes) },
                onDeletePlaylist = { id -> playlists = playlistsStore.delete(id) },
                onPlayPlaylist = { playlist -> playlist.episodes.firstOrNull()?.let { episode ->
                    mediaController?.let { controller ->
                        val item = MediaItem.Builder().setUri(episode.audioUrl)
                            .setMediaMetadata(MediaMetadata.Builder().setTitle(episode.title)
                                .setArtist("YAHVÉ MUSIC · " + playlist.name).build()).build()
                        controller.setMediaItem(item); controller.prepare(); controller.play()
                    }
                } },
                onToggleFavorite = { episode ->
                    favoriteEpisodes = favoritesStore.toggle(episode)
                },
                onPlayEpisode = { episode ->
                    mediaController?.let { controller ->
                        val item = MediaItem.Builder()
                            .setUri(episode.audioUrl)
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(episode.title)
                                    .setArtist("YAHVÉ MUSIC · Podcasts")
                                    .build()
                            )
                            .build()
                        controller.setMediaItem(item)
                        controller.prepare()
                        controller.play()
                    }
                }
            )
        }
    }

    private fun connectPlaybackService() {
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                mediaController = future.get()
                mediaController?.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        playbackState = if (isPlaying) "Reproduciendo" else "En pausa"
                    }

                    override fun onPlaybackStateChanged(state: Int) {
                        playbackState = when (state) {
                            Player.STATE_BUFFERING -> "Cargando audio…"
                            Player.STATE_READY -> if (mediaController?.isPlaying == true) "Reproduciendo" else "Listo para reproducir"
                            Player.STATE_ENDED -> "Reproducción finalizada"
                            else -> "Conecta una fuente autorizada para reproducir"
                        }
                    }
                })
            } catch (_: Exception) {
                playbackState = "No se pudo conectar el reproductor"
            }
        }, mainExecutor)
    }

    override fun onDestroy() {
        controllerFuture?.let(MediaController::releaseFuture)
        mediaController = null
        super.onDestroy()
    }
}

@Composable
private fun YahveMusicApp(
    player: Player?,
    playbackState: String,
    onPlayPause: () -> Unit,
    onPlayEpisode: (PodcastEpisode) -> Unit,
    favoriteEpisodes: List<PodcastEpisode>,
    playlists: List<MusicPlaylist>,
    onCreatePlaylist: (String) -> Unit,
    onAddFavoritesToPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlayPlaylist: (MusicPlaylist) -> Unit,
    onToggleFavorite: (PodcastEpisode) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
                ) {
                    Spacer(Modifier.height(26.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_yahve_music),
                            contentDescription = "Logotipo de YAHVÉ MUSIC",
                            modifier = Modifier.size(58.dp)
                        )
                        Column(modifier = Modifier.weight(1f).padding(start = 13.dp)) {
                            Text("YAHVÉ", color = Gold, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                            Text("M U S I C", color = Paper, fontSize = 10.sp, letterSpacing = 4.sp)
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    when (selectedTab) {
                        0 -> HomeScreen(
                            favorites = favoriteEpisodes,
                            onPlayEpisode = onPlayEpisode,
                            onToggleFavorite = onToggleFavorite
                        )
                        1 -> ExploreScreen(
                            onPlayEpisode = onPlayEpisode,
                            favorites = favoriteEpisodes,
                            onToggleFavorite = onToggleFavorite
                        )
                        2 -> LibraryScreen(
                            favorites = favoriteEpisodes,
                            playlists = playlists,
                            onCreatePlaylist = onCreatePlaylist,
                            onAddFavoritesToPlaylist = onAddFavoritesToPlaylist,
                            onDeletePlaylist = onDeletePlaylist,
                            onPlayPlaylist = onPlayPlaylist,
                            onPlayEpisode = onPlayEpisode,
                            onRemoveFavorite = onToggleFavorite
                        )
                        3 -> PodcastsScreen(
                            onPlayEpisode = onPlayEpisode,
                            favorites = favoriteEpisodes,
                            onToggleFavorite = onToggleFavorite
                        )
                        4 -> YouTubeScreen()
                        else -> BibleScreen()
                    }
                }
                MiniPlayer(
                    player = player,
                    playbackState = playbackState,
                    onPlayPause = onPlayPause
                )
                NavigationBar(containerColor = Panel, contentColor = Gold) {
                    val items = listOf("Inicio", "Explorar", "Biblioteca", "Podcasts", "YouTube", "Biblia")
                    val icons = listOf(Icons.Default.Home, Icons.Default.Search, Icons.Default.LibraryMusic, Icons.Default.Podcasts, Icons.Default.PlayArrow, Icons.Default.MenuBook)
                    items.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(icons[index], contentDescription = label) },
                            label = { Text(label, fontSize = 10.sp) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    favorites: List<PodcastEpisode>,
    onPlayEpisode: (PodcastEpisode) -> Unit,
    onToggleFavorite: (PodcastEpisode) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var featuredMusic by remember { mutableStateOf<List<PodcastEpisode>>(emptyList()) }
    var featuredPodcasts by remember { mutableStateOf<List<PodcastDirectoryEntry>>(emptyList()) }
    var musicStatus by remember { mutableStateOf("Preparando recomendaciones musicales…") }
    var podcastStatus by remember { mutableStateOf("Buscando podcasts para ti…") }
    var recommendationsLoading by remember { mutableStateOf(false) }
    var refreshRecommendations by remember { mutableIntStateOf(0) }
    val musicRepository = remember { OpenMusicCatalogRepository() }
    val podcastRepository = remember { PodcastDirectoryRepository() }

    LaunchedEffect(refreshRecommendations) {
        recommendationsLoading = true
        musicStatus = "Buscando música con licencia abierta…"
        podcastStatus = "Consultando podcasts disponibles…"
        kotlinx.coroutines.coroutineScope {
            launch {
                try {
                    featuredMusic = musicRepository.search("gospel worship")
                    musicStatus = if (featuredMusic.isEmpty()) "No hay música disponible en este momento. Prueba Explorar." else "${featuredMusic.size} recomendaciones musicales"
                } catch (_: Exception) {
                    musicStatus = "No se pudo cargar la música. Intenta actualizar."
                }
            }
            launch {
                try {
                    featuredPodcasts = podcastRepository.search("podcast cristiano español").take(8)
                    podcastStatus = if (featuredPodcasts.isEmpty()) "No encontramos podcasts en este momento." else "${featuredPodcasts.size} podcasts recomendados"
                } catch (_: Exception) {
                    podcastStatus = "No se pudieron cargar los podcasts. Intenta actualizar."
                }
            }
        }
        recommendationsLoading = false
    }
    var updateStatus by remember { mutableStateOf("Comprobando actualizaciones…") }
    var updateUrl by remember { mutableStateOf<String?>(null) }
    var latestVersion by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    suspend fun checkForUpdate() {
        checking = true
        updateStatus = "Buscando la última versión…"
        try {
            val installedVersion = context.packageManager
                .getPackageInfo(context.packageName, 0).versionName ?: "0.0.0"
            val release = UpdateRepository().latestRelease()
            latestVersion = release.version
            updateUrl = release.apkUrl
            val installed = installedVersion.split(".").mapNotNull { it.toIntOrNull() }
            val latest = release.version.split(".").mapNotNull { it.toIntOrNull() }
            val newer = (0 until maxOf(installed.size, latest.size)).firstNotNullOfOrNull { i ->
                val a = installed.getOrElse(i) { 0 }
                val b = latest.getOrElse(i) { 0 }
                if (a == b) null else b > a
            } ?: false
            updateStatus = if (newer) {
                "Nueva versión ${release.version} disponible (instalada: $installedVersion)."
            } else {
                "Tienes la versión más reciente: $installedVersion."
            }
            if (!newer) updateUrl = null
        } catch (error: Exception) {
            updateStatus = error.message ?: "No se pudo comprobar la actualización."
            updateUrl = null
        } finally {
            checking = false
        }
    }

    LaunchedEffect(Unit) { checkForUpdate() }

    Text("MÚSICA QUE EDIFICA", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
    Spacer(Modifier.height(10.dp))
    Text("Adora.\nConecta.\nPermanece.", color = Paper, fontSize = 34.sp, lineHeight = 39.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(22.dp))
    Box(
        modifier = Modifier.fillMaxWidth().height(170.dp).background(
            brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF3A2D16), Color(0xFF17130D))),
            shape = RoundedCornerShape(22.dp)
        ).padding(20.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Column {
            Text("YAHVÉ MUSIC", color = Gold, fontSize = 11.sp, letterSpacing = 2.sp)
            Text("Un espacio para\nadorar", color = Paper, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
    }
    Spacer(Modifier.height(25.dp))
    SectionTitle("Explora por momento")
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CategoryTile("Adoración", "Momentos íntimos", Modifier.weight(1f))
        CategoryTile("Alabanza", "Celebra tu fe", Modifier.weight(1f))
    }
    Spacer(Modifier.height(12.dp))
    CategoryTile("Instrumental", "Música para orar y meditar", Modifier.fillMaxWidth())
    Spacer(Modifier.height(18.dp))
    Text("Tu próximo momento de adoración comienza aquí.", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(22.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            SectionTitle("Recomendado para ti")
            Text("Música y podcasts seleccionados automáticamente", color = Muted, fontSize = 11.sp)
        }
        Button(
            onClick = { refreshRecommendations++ },
            enabled = !recommendationsLoading,
            colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Gold),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 7.dp)
        ) {
            if (recommendationsLoading) CircularProgressIndicator(modifier = Modifier.size(15.dp), color = Gold, strokeWidth = 2.dp)
            else Text("Actualizar", fontSize = 11.sp)
        }
    }
    Spacer(Modifier.height(15.dp))
    SectionTitle("Música para escuchar")
    Spacer(Modifier.height(5.dp))
    Text(musicStatus, color = Muted, fontSize = 10.sp)
    if (featuredMusic.isNotEmpty()) {
        featuredMusic.take(5).forEach { track ->
            Spacer(Modifier.height(8.dp))
            PodcastEpisodeTile(
                episode = track,
                isFavorite = favorites.any { it.audioUrl == track.audioUrl },
                onClick = { onPlayEpisode(track) },
                onToggleFavorite = { onToggleFavorite(track) }
            )
        }
    }
    Spacer(Modifier.height(18.dp))
    SectionTitle("Podcasts recomendados")
    Spacer(Modifier.height(5.dp))
    Text(podcastStatus, color = Muted, fontSize = 10.sp)
    featuredPodcasts.forEach { podcast ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
                .background(Panel, RoundedCornerShape(13.dp)).padding(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (podcast.artworkUrl.isNotBlank()) {
                AsyncImage(
                    model = podcast.artworkUrl,
                    contentDescription = "Portada de ${podcast.title}",
                    modifier = Modifier.size(58.dp)
                )
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(podcast.title, color = Paper, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                Text(podcast.author, color = Muted, fontSize = 10.sp, maxLines = 1)
            }
            Button(
                onClick = {
                    val target = podcast.storeUrl.ifBlank { podcast.feedUrl }
                    if (target.isNotBlank()) context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                },
                enabled = podcast.storeUrl.isNotBlank() || podcast.feedUrl.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) { Text("Abrir", fontSize = 10.sp) }
        }
    }
    Spacer(Modifier.height(7.dp))
    Text("La música procede de Internet Archive y se filtra por licencias abiertas compatibles. Los podcasts se consultan en el directorio de Apple Podcasts y se abren en su fuente oficial.", color = Muted, fontSize = 10.sp)
    Spacer(Modifier.height(22.dp))
    SectionTitle("Actualizaciones")
    Spacer(Modifier.height(7.dp))
    Text(updateStatus, color = if (updateUrl != null) Gold else Muted, fontSize = 12.sp)
    Spacer(Modifier.height(8.dp))
    val availableDownloadUrl = updateUrl
    if (availableDownloadUrl != null) {
        Button(
            onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(availableDownloadUrl)))
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)
        ) { Text("Descargar actualización ${latestVersion ?: ""}") }
    }
    Button(
        onClick = { scope.launch { checkForUpdate() } },
        enabled = !checking,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Paper)
    ) {
        if (checking) CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Gold, strokeWidth = 2.dp)
        else Text("Comprobar actualizaciones")
    }
}

@Composable
private fun ExploreScreen(
    onPlayEpisode: (PodcastEpisode) -> Unit,
    favorites: List<PodcastEpisode>,
    onToggleFavorite: (PodcastEpisode) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<PodcastEpisode>>(emptyList()) }
    var status by remember { mutableStateOf("Busca himnos, adoración, gospel o el nombre de un artista.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val repository = remember { OpenMusicCatalogRepository() }

    SectionTitle("Catálogo musical")
    Spacer(Modifier.height(8.dp))
    Text("Busca música de distintos géneros, épocas e idiomas. Se reproducen grabaciones con licencias abiertas compatibles.", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(12.dp))
    Text("Explora por género y estilo", color = Muted, fontSize = 11.sp)
    Spacer(Modifier.height(7.dp))
    val broadCategories = listOf(
        "Pop y rock", "Jazz y blues", "Música clásica",
        "Gospel e himnos", "Instrumental", "Música del mundo"
    )
    broadCategories.chunked(3).forEach { categoryRow ->
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
            categoryRow.forEach { category ->
                Button(
                    onClick = { query = category },
                    modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 5.dp, vertical = 7.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Paper)
                ) { Text(category, fontSize = 10.sp, maxLines = 2) }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Canción, artista o estilo") },
        placeholder = { Text("Ej. hymns, worship, gospel") },
        singleLine = true
    )
    Spacer(Modifier.height(8.dp))
    Button(
        onClick = {
            scope.launch {
                loading = true
                status = "Buscando audios y verificando licencias…"
                results = emptyList()
                try {
                    results = repository.search(query)
                    status = if (results.isEmpty()) {
                        "No se encontraron audios compatibles con licencia abierta. Prueba otra búsqueda."
                    } else {
                        "Se encontraron ${results.size} audios con licencia abierta identificada."
                    }
                } catch (error: Exception) {
                    status = error.message ?: "No se pudo consultar el catálogo."
                } finally {
                    loading = false
                }
            }
        },
        enabled = query.trim().length >= 2 && !loading,
        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)
    ) {
        if (loading) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Ink, strokeWidth = 2.dp)
        else Text("Buscar música")
    }
    Spacer(Modifier.height(10.dp))
    Text(status, color = Muted, fontSize = 11.sp)
    if (results.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        results.forEach { track ->
            Spacer(Modifier.height(9.dp))
            PodcastEpisodeTile(
                episode = track,
                isFavorite = favorites.any { it.audioUrl == track.audioUrl },
                onClick = { onPlayEpisode(track) },
                onToggleFavorite = { onToggleFavorite(track) }
            )
        }
        Spacer(Modifier.height(8.dp))
        Text("Fuente: Internet Archive. Consulta la ficha y las condiciones de la licencia antes de reutilizar o distribuir una grabación.", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun LibraryScreen(
    favorites: List<PodcastEpisode>,
    playlists: List<MusicPlaylist>,
    onCreatePlaylist: (String) -> Unit,
    onAddFavoritesToPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlayPlaylist: (MusicPlaylist) -> Unit,
    onPlayEpisode: (PodcastEpisode) -> Unit,
    onRemoveFavorite: (PodcastEpisode) -> Unit
) {
    var playlistName by remember { mutableStateOf("") }
    SectionTitle("Tu biblioteca")
    Spacer(Modifier.height(8.dp))
    Text("Tus episodios favoritos se guardan en este dispositivo.", color = Muted)
    Spacer(Modifier.height(18.dp))
    SectionTitle("Listas de reproducción · " + playlists.size)
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(value = playlistName, onValueChange = { playlistName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Nombre de la nueva lista") }, singleLine = true)
    Spacer(Modifier.height(7.dp))
    Button(onClick = { onCreatePlaylist(playlistName); playlistName = "" }, enabled = playlistName.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)) { Text("Crear lista") }
    if (playlists.isEmpty()) {
        Spacer(Modifier.height(8.dp))
        Text("Crea tu primera lista para organizar tus episodios.", color = Muted, fontSize = 12.sp)
    } else {
        playlists.forEach { playlist ->
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(playlist.name, color = Paper, fontWeight = FontWeight.SemiBold)
                    Text("${playlist.episodes.size} episodios", color = Muted, fontSize = 11.sp)
                }
                Button(onClick = { onAddFavoritesToPlaylist(playlist.id) }, enabled = favorites.isNotEmpty(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)) { Text("Añadir favoritos") }
                Button(onClick = { onPlayPlaylist(playlist) }, enabled = playlist.episodes.isNotEmpty(), colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Gold)) { Icon(Icons.Default.PlayArrow, contentDescription = "Reproducir lista") }
                Button(onClick = { onDeletePlaylist(playlist.id) }, colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Muted)) { Text("×") }
            }
        }
    }
    Spacer(Modifier.height(20.dp))
    SectionTitle("Favoritos · " + favorites.size)
    if (favorites.isEmpty()) {
        Spacer(Modifier.height(12.dp))
        Text("Todavía no guardas episodios. Entra a Podcasts y toca el corazón de un episodio.", color = Muted, fontSize = 12.sp)
    } else {
        favorites.forEach { episode ->
            Spacer(Modifier.height(9.dp))
            PodcastEpisodeTile(
                episode = episode,
                isFavorite = true,
                onClick = { onPlayEpisode(episode) },
                onToggleFavorite = { onRemoveFavorite(episode) }
            )
        }
    }
}


@Composable
private fun YouTubeScreen() {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var contentType by remember { mutableStateOf("music") }
    var results by remember { mutableStateOf<List<YouTubeVideo>>(emptyList()) }
    var status by remember { mutableStateOf("Explora canciones y podcasts cristianos desde YouTube.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val repository = remember { YouTubeRepository(BuildConfig.YOUTUBE_API_KEY) }

    fun openVideo(video: YouTubeVideo) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=${video.videoId}"))
        context.startActivity(intent)
    }

    SectionTitle("YouTube")
    Spacer(Modifier.height(8.dp))
    Text("Descubre contenido con resultados reales de YouTube. La reproducción se realiza en el servicio oficial.", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { contentType = "music"; results = emptyList() },
            colors = ButtonDefaults.buttonColors(containerColor = if (contentType == "music") Gold else Panel, contentColor = if (contentType == "music") Ink else Paper),
            modifier = Modifier.weight(1f)) { Text("Canciones") }
        Button(onClick = { contentType = "podcast"; results = emptyList() },
            colors = ButtonDefaults.buttonColors(containerColor = if (contentType == "podcast") Gold else Panel, contentColor = if (contentType == "podcast") Ink else Paper),
            modifier = Modifier.weight(1f)) { Text("Podcasts") }
    }
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
        label = { Text(if (contentType == "music") "Canción, artista o grupo" else "Podcast, predicador o tema") },
        placeholder = { Text(if (contentType == "music") "Ej. Marcos Witt, adoración..." else "Ej. teología bíblica...") },
        singleLine = true
    )
    Spacer(Modifier.height(7.dp))
    Text("Prueba estas búsquedas", color = Muted, fontSize = 10.sp)
    val quickSuggestions = if (contentType == "music") {
        listOf("Adoración en español", "Alabanza cristiana", "Himnos cristianos")
    } else {
        listOf("Podcast de teología", "Estudios bíblicos", "Predicaciones cristianas")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        quickSuggestions.forEach { suggestion ->
            Button(
                onClick = { query = suggestion },
                modifier = Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 5.dp, vertical = 7.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Paper)
            ) { Text(suggestion, fontSize = 9.sp, maxLines = 2) }
        }
    }
    Spacer(Modifier.height(8.dp))
    Button(
        onClick = {
            scope.launch {
                loading = true
                status = "Buscando en YouTube…"
                results = emptyList()
                try {
                    results = repository.search(query.ifBlank { if (contentType == "music") "música cristiana adoración" else "podcast cristiano español" }, contentType)
                    status = if (results.isEmpty()) "No se encontraron resultados." else "${results.size} resultados encontrados."
                } catch (error: Exception) {
                    status = error.message ?: "No se pudo consultar YouTube."
                } finally { loading = false }
            }
        },
        enabled = !loading,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)
    ) {
        if (loading) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Ink, strokeWidth = 2.dp)
        else Text("Buscar contenido")
    }
    Spacer(Modifier.height(8.dp))
    Text(status, color = Muted, fontSize = 11.sp)
    if (results.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        results.forEach { video ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    .background(Panel, RoundedCornerShape(13.dp))
                    .clickable { openVideo(video) }.padding(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(model = video.thumbnailUrl, contentDescription = "Miniatura de ${video.title}",
                    modifier = Modifier.size(width = 112.dp, height = 72.dp))
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(video.title, color = Paper, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 2)
                    Spacer(Modifier.height(4.dp))
                    Text(video.channelTitle, color = Gold, fontSize = 10.sp, maxLines = 1)
                    Text(video.publishedAt, color = Muted, fontSize = 9.sp)
                }
                Icon(Icons.Default.PlayArrow, contentDescription = "Abrir en YouTube", tint = Gold)
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Text("Los resultados usan YouTube Data API. YAHVÉ MUSIC no descarga ni extrae el audio.", color = Muted, fontSize = 10.sp)
}

@Composable
private fun BibleScreen() {
    val context = LocalContext.current
    var reference by remember { mutableStateOf("Juan 3:16") }

    fun openRvr60(passage: String) {
        val url = "https://www.biblegateway.com/passage/?search=" + Uri.encode(passage) + "&version=RVR1960"
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    SectionTitle("Biblia")
    Spacer(Modifier.height(8.dp))
    Text("Reina-Valera 1960 · RVR60", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(10.dp))
    Text("Consulta pasajes y capítulos de la Biblia en español. La lectura se abre en Bible Gateway, que ofrece el texto RVR1960 bajo sus condiciones de uso.", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(16.dp))
    OutlinedTextField(value = reference, onValueChange = { reference = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Libro, capítulo o pasaje") }, placeholder = { Text("Ej. Romanos 8:28-39") }, singleLine = true)
    Spacer(Modifier.height(10.dp))
    Button(onClick = { openRvr60(reference.trim()) }, enabled = reference.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink), modifier = Modifier.fillMaxWidth()) { Text("Leer en Reina-Valera 1960") }
    Spacer(Modifier.height(20.dp))
    SectionTitle("Lecturas sugeridas")
    Spacer(Modifier.height(10.dp))
    listOf("Salmo 23", "Juan 1", "Mateo 5–7", "Romanos 8", "1 Corintios 13").forEach { passage ->
        Button(onClick = { openRvr60(passage) }, modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp), colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Paper)) {
            Text(passage, modifier = Modifier.fillMaxWidth())
        }
    }
    Spacer(Modifier.height(8.dp))
    Text("La aplicación no almacena ni reproduce el texto completo de RVR1960. La lectura depende del servicio externo y de su conexión a Internet.", color = Muted, fontSize = 10.sp)
}

@Composable
private fun PodcastsScreen(
    onPlayEpisode: (PodcastEpisode) -> Unit,
    favorites: List<PodcastEpisode>,
    onToggleFavorite: (PodcastEpisode) -> Unit
) {
    val context = LocalContext.current
    var directoryQuery by remember { mutableStateOf("") }
    var directoryResults by remember { mutableStateOf<List<PodcastDirectoryEntry>>(emptyList()) }
    var directoryStatus by remember { mutableStateOf("Busca podcasts por nombre, autor o tema.") }
    var directoryLoading by remember { mutableStateOf(false) }
    val directoryScope = rememberCoroutineScope()
    val directoryRepository = remember { PodcastDirectoryRepository() }
    var feedUrl by remember { mutableStateOf("") }
    var feedTitle by remember { mutableStateOf("Podcasts") }
    var episodes by remember { mutableStateOf<List<PodcastEpisode>>(emptyList()) }
    var status by remember { mutableStateOf("Pega la dirección RSS de un podcast para consultar sus episodios.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val repository = remember { PodcastRepository() }

    SectionTitle("Descubrir podcasts")
    Spacer(Modifier.height(7.dp))
    Text("Busca programas en el directorio de Apple Podcasts. Cuando exista un feed público, podrás cargar sus episodios aquí.", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(9.dp))
    OutlinedTextField(
        value = directoryQuery,
        onValueChange = { directoryQuery = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Nombre, autor o tema") },
        placeholder = { Text("Ej. historia, ciencia, fe, música") },
        singleLine = true
    )
    Spacer(Modifier.height(7.dp))
    Button(
        onClick = {
            directoryScope.launch {
                directoryLoading = true
                directoryStatus = "Buscando podcasts…"
                directoryResults = emptyList()
                try {
                    directoryResults = directoryRepository.search(directoryQuery)
                    directoryStatus = if (directoryResults.isEmpty()) "No se encontraron podcasts." else "${directoryResults.size} programas encontrados."
                } catch (error: Exception) {
                    directoryStatus = error.message ?: "No se pudo consultar el directorio."
                } finally {
                    directoryLoading = false
                }
            }
        },
        enabled = directoryQuery.trim().length >= 2 && !directoryLoading,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)
    ) {
        if (directoryLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Ink, strokeWidth = 2.dp)
        else Text("Buscar podcasts")
    }
    Spacer(Modifier.height(7.dp))
    Text(directoryStatus, color = Muted, fontSize = 11.sp)
    directoryResults.forEach { podcast ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
                .background(Panel, RoundedCornerShape(12.dp)).padding(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (podcast.artworkUrl.isNotBlank()) {
                AsyncImage(model = podcast.artworkUrl, contentDescription = "Portada de ${podcast.title}", modifier = Modifier.size(58.dp))
            }
            Column(Modifier.weight(1f).padding(start = 9.dp)) {
                Text(podcast.title, color = Paper, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                Text(podcast.author, color = Muted, fontSize = 10.sp, maxLines = 1)
                if (podcast.feedUrl.isBlank()) Text("Sin RSS público disponible", color = Muted, fontSize = 9.sp)
            }
            if (podcast.feedUrl.isNotBlank()) {
                Button(
                    onClick = { feedUrl = podcast.feedUrl },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) { Text("Usar RSS", fontSize = 10.sp) }
            } else if (podcast.storeUrl.isNotBlank()) {
                Button(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(podcast.storeUrl))) },
                    colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Gold),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) { Text("Abrir", fontSize = 10.sp) }
            }
        }
    }
    Spacer(Modifier.height(18.dp))
    SectionTitle("Agregar por RSS")
    Spacer(Modifier.height(8.dp))
    Text("También puedes pegar cualquier feed RSS público. Solo aparecerán episodios con enlace directo de audio.", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = feedUrl,
        onValueChange = { feedUrl = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("URL del feed RSS") },
        placeholder = { Text("https://sitio.com/podcast.xml") },
        singleLine = true
    )
    Spacer(Modifier.height(8.dp))
    Button(
        onClick = {
            scope.launch {
                loading = true
                status = "Consultando fuente RSS…"
                episodes = emptyList()
                try {
                    val feed = repository.load(feedUrl)
                    feedTitle = feed.title
                    episodes = feed.episodes
                    status = if (feed.episodes.isEmpty()) {
                        "La fuente se leyó, pero no contiene episodios con audio compatible."
                    } else {
                        "Se encontraron ${feed.episodes.size} episodios con audio."
                    }
                } catch (error: Exception) {
                    status = error.message ?: "No se pudo leer esta fuente RSS."
                } finally {
                    loading = false
                }
            }
        },
        enabled = feedUrl.isNotBlank() && !loading,
        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink)
    ) {
        if (loading) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Ink, strokeWidth = 2.dp)
        else Text("Cargar episodios")
    }
    Spacer(Modifier.height(10.dp))
    Text(status, color = Muted, fontSize = 11.sp)
    if (episodes.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        SectionTitle(feedTitle)
        episodes.forEach { episode ->
            Spacer(Modifier.height(9.dp))
            PodcastEpisodeTile(
                episode = episode,
                isFavorite = favorites.any { it.audioUrl == episode.audioUrl },
                onClick = { onPlayEpisode(episode) },
                onToggleFavorite = { onToggleFavorite(episode) }
            )
        }
    }
}

@Composable
private fun PodcastEpisodeTile(
    episode: PodcastEpisode,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Panel, RoundedCornerShape(15.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(episode.title, color = Paper, fontWeight = FontWeight.SemiBold)
            if (episode.publishedAt.isNotBlank()) {
                Text(episode.publishedAt, color = Muted, fontSize = 10.sp)
            }
            if (episode.description.isNotBlank()) {
                Text(episode.description.take(130), color = Muted, fontSize = 11.sp, maxLines = 2)
            }
        }
        Button(
            onClick = onToggleFavorite,
            colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Gold),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(7.dp)
        ) {
            Icon(
                if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (isFavorite) "Quitar de favoritos" else "Guardar en favoritos"
            )
        }
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = "Reproducir episodio")
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, color = Paper, fontSize = 21.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun CategoryTile(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.background(Panel, RoundedCornerShape(15.dp)).padding(15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(42.dp).background(Color(0xFF302719), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.FavoriteBorder, contentDescription = null, tint = Gold)
        }
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, color = Paper, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun MiniPlayer(
    player: Player?,
    playbackState: String,
    onPlayPause: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().background(Color(0xFF211B10)).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).background(Color(0xFF44351B), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            Text("Y", color = Gold, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text("YAHVÉ MUSIC", color = Paper, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(playbackState, color = Muted, fontSize = 10.sp)
        }
        Button(
            onClick = onPlayPause,
            enabled = player != null && player.mediaItemCount > 0,
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)
        ) {
            Icon(
                if (player?.isPlaying == true) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (player?.isPlaying == true) "Pausar" else "Reproducir",
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
