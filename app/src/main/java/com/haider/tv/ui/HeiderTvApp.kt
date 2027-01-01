package com.haider.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.haider.tv.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class TvSection(val label: String, val icon: ImageVector) {
    CATALOGO("Catálogo y TV", Icons.Default.Tv),
    EXCURSION("Excursión", Icons.Default.Explore),
    MI_LISTA("Mi lista", Icons.Default.Bookmark),
    CUENTA("Mi Cuenta", Icons.Default.AccountCircle),
    LISTAS_M3U("Listas M3U", Icons.Default.PlaylistAdd),
    BLOQUEO("Bloqueo", Icons.Default.Lock),
    CONFIGURACION("Configuración", Icons.Default.Settings)
}

@Composable
fun HeiderTvApp(exoPlayer: ExoPlayer) {
    val context = LocalContext.current
    val store = remember { HaiderPrefsStore(context) }
    val scope = rememberCoroutineScope()

    var currentSection by remember { mutableStateOf(TvSection.CATALOGO) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }

    var entries by remember { mutableStateOf<List<MediaEntry>>(emptyList()) }
    var sources by remember { mutableStateOf(store.loadM3uSources()) }
    var favorites by remember { mutableStateOf(store.loadFavorites()) }
    var history by remember { mutableStateOf(store.loadHistory()) }
    var statusMessage by remember { mutableStateOf("Listo · HAIDER TV 25 OFICIAL") }

    var activeMedia by remember { mutableStateOf<MediaEntry?>(null) }
    var isFullscreenPlayer by remember { mutableStateOf(false) }
    var lastTapEntryId by remember { mutableStateOf<String?>(null) }
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }

    var aspectMode by remember { mutableStateOf(store.getAspectMode()) }
    var audioLang by remember { mutableStateOf(store.getAudioLang()) }
    var subtitlesEnabled by remember { mutableStateOf(store.getSubtitlesEnabled()) }
    var subtitleLang by remember { mutableStateOf(store.getSubtitleLang()) }
    var subtitleSize by remember { mutableStateOf(store.getSubtitleSize()) }
    var subtitleStyle by remember { mutableStateOf(store.getSubtitleStyle()) }

    var isM3uUnlocked by remember { mutableStateOf(!store.isPinConfigured()) }
    var pinInput by remember { mutableStateOf("") }
    var newSourceInput by remember { mutableStateOf("") }

    var userIdInput by remember { mutableStateOf(store.getSessionUserId()) }
    var emailInput by remember { mutableStateOf(store.getSessionEmail()) }

    fun launchFromBeginning(item: MediaEntry) {
        activeMedia = item
        isFullscreenPlayer = true
        val updatedHistory = (listOf(item.title) + history.filterNot { it == item.title }).take(30)
        history = updatedHistory
        store.saveHistory(updatedHistory)
        exoPlayer.stop()
        exoPlayer.setMediaItem(MediaItem.fromUri(item.url))
        exoPlayer.prepare()
        exoPlayer.seekTo(0L)
        exoPlayer.playWhenReady = true
    }

    fun handleItemTap(item: MediaEntry) {
        val now = System.currentTimeMillis()
        if (lastTapEntryId == item.id && (now - lastTapTimeMs) <= 650L) {
            lastTapEntryId = null
            launchFromBeginning(item)
        } else {
            lastTapEntryId = item.id
            lastTapTimeMs = now
            activeMedia = item
            statusMessage = "Pulsa de nuevo para iniciar desde el principio: ${item.title}"
        }
    }

    LaunchedEffect(sources) {
        if (sources.isEmpty()) {
            entries = emptyList()
            return@LaunchedEffect
        }
        statusMessage = "Cargando listas M3U..."
        val loaded = withContext(Dispatchers.IO) {
            sources.flatMap { src ->
                runCatching { M3uParser.fetchAndParse(src) }.getOrElse { emptyList() }
            }
        }
        entries = loaded.distinctBy { it.id }
        statusMessage = "${entries.size} elementos cargados"
    }

    BackHandler(enabled = isFullscreenPlayer) {
        isFullscreenPlayer = false
        exoPlayer.pause()
    }

    if (isFullscreenPlayer && activeMedia != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                        resizeMode = when (aspectMode) {
                            "16:9" -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                            "4:3" -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
                            "Normal" -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            else -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activeMedia?.title ?: "",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .background(GlassPanel.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
                IconButton(
                    onClick = {
                        isFullscreenPlayer = false
                        exoPlayer.pause()
                    },
                    modifier = Modifier.background(GlassPanel.copy(alpha = 0.85f), CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Atrás", tint = Color.White)
                }
            }
        }
        return
    }

    val isSearching = searchQuery.isNotBlank() || isSearchFocused
    val searchBorderColor by animateColorAsState(
        targetValue = if (isSearching) ExcursionHighlight else AccentBlue.copy(alpha = 0.35f),
        animationSpec = tween(durationMillis = 220),
        label = "searchHighlight"
    )

    val filteredEntries = remember(entries, searchQuery, currentSection) {
        val base = when (currentSection) {
            TvSection.EXCURSION -> entries.filter {
                it.group.contains("excurs", ignoreCase = true) || it.title.contains("excurs", ignoreCase = true)
            }
            else -> entries
        }
        if (searchQuery.isBlank()) base
        else base.filter {
            it.title.contains(searchQuery, ignoreCase = true) || it.group.contains(searchQuery, ignoreCase = true)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBackgroundBrush)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Columna 1: Menú lateral
        Column(
            modifier = Modifier
                .width(210.dp)
                .fillMaxHeight()
                .background(GlassPanel, RoundedCornerShape(14.dp))
                .border(1.dp, AccentBlue.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_haider_tv_25_oficial),
                    contentDescription = "HAIDER TV 25 OFICIAL",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "HAIDER TV 25",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            TvSection.entries.forEach { section ->
                val selected = section == currentSection
                val itemColor = when {
                    section == TvSection.EXCURSION && selected -> ExcursionHighlight
                    selected -> AccentBlue
                    else -> Color.Transparent
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) itemColor.copy(alpha = 0.22f) else Color.Transparent)
                        .border(
                            width = if (selected) 1.5.dp else 0.dp,
                            color = if (selected) itemColor else Color.Transparent,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            currentSection = section
                            if (section == TvSection.LISTAS_M3U && store.isPinConfigured()) {
                                isM3uUnlocked = false
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = section.icon,
                        contentDescription = section.label,
                        tint = if (section == TvSection.EXCURSION) ExcursionHighlight else if (selected) AccentBlue else Color.LightGray,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = section.label,
                        color = if (selected) Color.White else Color.LightGray,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Columna 2: Panel central
        Column(
            modifier = Modifier
                .weight(1.45f)
                .fillMaxHeight()
                .background(GlassPanel, RoundedCornerShape(14.dp))
                .border(1.dp, AccentBlue.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = { Text("Buscar con el control...", color = Color.Gray) },
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = if (isSearching) ExcursionHighlight else AccentBlue
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = searchBorderColor,
                    unfocusedBorderColor = searchBorderColor,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = AccentGreen
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isSearchFocused = it.isFocused }
            )

            Text(text = statusMessage, color = AccentGreen, fontSize = 12.sp)

            when (currentSection) {
                TvSection.CATALOGO, TvSection.EXCURSION -> {
                    val headerColor = if (currentSection == TvSection.EXCURSION) ExcursionHighlight else AccentBlue
                    Text(
                        text = if (currentSection == TvSection.EXCURSION) "EXCURSIÓN" else "REPRODUCTOR Y CATÁLOGO",
                        color = headerColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Toca dos veces o pulsa OK dos veces para iniciar desde el principio.",
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                    if (activeMedia != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1219)),
                            border = BorderStroke(1.dp, if (currentSection == TvSection.EXCURSION) ExcursionHighlight else AccentBlue)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(activeMedia!!.title, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(activeMedia!!.group, color = Color.Gray, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { launchFromBeginning(activeMedia!!) },
                                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color.Black)
                                    ) {
                                        Text("Iniciar desde el principio")
                                    }
                                    Button(
                                        onClick = {
                                            val next = if (favorites.contains(activeMedia!!.id)) {
                                                favorites - activeMedia!!.id
                                            } else {
                                                favorites + activeMedia!!.id
                                            }
                                            favorites = next
                                            store.saveFavorites(next)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue, contentColor = Color.Black)
                                    ) {
                                        Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (favorites.contains(activeMedia!!.id)) "Quitar favorito" else "Favorito")
                                    }
                                }
                            }
                        }
                    }
                }

                TvSection.MI_LISTA -> {
                    Text("MI LISTA · HISTORIAL Y FAVORITOS", color = AccentBlue, fontWeight = FontWeight.Bold)
                    Text("Total historial: ${history.size} · Favoritos: ${favorites.size}", color = Color.LightGray, fontSize = 12.sp)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(history) { title ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0E1219), RoundedCornerShape(8.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                TvSection.CUENTA -> {
                    Text("MI CUENTA", color = AccentBlue, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = userIdInput,
                        onValueChange = { userIdInput = it },
                        label = { Text("ID de cuenta") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Correo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                store.saveSession(userIdInput, emailInput)
                                statusMessage = "Sesión guardada"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color.Black)
                        ) { Text("Guardar") }
                        Button(
                            onClick = {
                                store.clearSession()
                                userIdInput = "INVITADO-25"
                                emailInput = ""
                                statusMessage = "Sesión cerrada"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LiveRed, contentColor = Color.White)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Salir")
                        }
                    }
                }

                TvSection.LISTAS_M3U -> {
                    Text("GESTIÓN DE LISTAS M3U", color = AccentBlue, fontWeight = FontWeight.Bold)
                    if (!isM3uUnlocked) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it },
                            label = { Text("Clave de acceso M3U") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (store.verifyPin(pinInput)) {
                                    isM3uUnlocked = true
                                    pinInput = ""
                                    statusMessage = "Gestión M3U desbloqueada"
                                } else {
                                    statusMessage = "Clave incorrecta"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue, contentColor = Color.Black)
                        ) { Text("Desbloquear") }
                    } else {
                        OutlinedTextField(
                            value = newSourceInput,
                            onValueChange = { newSourceInput = it },
                            label = { Text("URL o contenido M3U") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val trimmed = newSourceInput.trim()
                                if (trimmed.isNotEmpty()) {
                                    val updated = (sources + trimmed).distinct()
                                    sources = updated
                                    store.saveM3uSources(updated)
                                    newSourceInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color.Black)
                        ) { Text("Agregar lista") }
                        sources.forEach { src ->
                            Text(src, color = Color.LightGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                TvSection.BLOQUEO -> {
                    Text("BLOQUEO CON CLAVE", color = AccentBlue, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        label = { Text("Nueva clave para M3U") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (pinInput.length >= 4) {
                                store.setPin(pinInput)
                                pinInput = ""
                                isM3uUnlocked = false
                                statusMessage = "Clave guardada"
                            } else {
                                statusMessage = "Usa al menos 4 caracteres"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue, contentColor = Color.Black)
                    ) { Text("Guardar clave") }
                }

                TvSection.CONFIGURACION -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Text("CONFIGURACIÓN GLOBAL DE REPRODUCCIÓN", color = AccentBlue, fontWeight = FontWeight.Bold)
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("Pantalla completa", "Normal", "16:9", "4:3")) { mode ->
                                    Button(
                                        onClick = {
                                            aspectMode = mode
                                            store.savePlaybackPrefs(mode, audioLang, subtitlesEnabled, subtitleLang, subtitleSize, subtitleStyle)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (aspectMode == mode) AccentBlue else Color(0xFF0E1219),
                                            contentColor = if (aspectMode == mode) Color.Black else Color.White
                                        )
                                    ) { Text(mode) }
                                }
                            }
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("Español", "Portugués", "Inglés")) { lang ->
                                    Button(
                                        onClick = {
                                            audioLang = lang
                                            store.savePlaybackPrefs(aspectMode, lang, subtitlesEnabled, subtitleLang, subtitleSize, subtitleStyle)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (audioLang == lang) AccentGreen else Color(0xFF0E1219),
                                            contentColor = if (audioLang == lang) Color.Black else Color.White
                                        )
                                    ) { Text(lang) }
                                }
                            }
                        }
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Subtítulos", color = Color.White, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = subtitlesEnabled,
                                    onCheckedChange = {
                                        subtitlesEnabled = it
                                        store.savePlaybackPrefs(aspectMode, audioLang, it, subtitleLang, subtitleSize, subtitleStyle)
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = AccentBlue)
                                )
                            }
                        }
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1219)),
                                border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_haider_tv_25_oficial),
                                        contentDescription = "Logotipo HAIDER TV 25 OFICIAL",
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Fit
                                    )
                                    Column {
                                        Text(
                                            text = "HAIDER TV 25 OFICIAL",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Esta aplicación fue creada por Haider Herrera.",
                                            color = Color.LightGray,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Columna 3: Lista de canales / catálogo
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(GlassPanel, RoundedCornerShape(14.dp))
                .border(1.dp, AccentBlue.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                .padding(10.dp)
        ) {
            Text(
                text = "LISTA (${filteredEntries.size})",
                color = if (currentSection == TvSection.EXCURSION) ExcursionHighlight else AccentGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filteredEntries, key = { it.id }) { item ->
                    val isSelected = activeMedia?.id == item.id
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) AccentBlue.copy(alpha = 0.2f) else Color(0xFF0E1219))
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) AccentBlue else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { handleItemTap(item) }
                            .padding(10.dp)
                    ) {
                        Text(item.title, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(item.group, color = Color.Gray, fontSize = 11.sp)
                            if (!item.isSeries) {
                                Text("EN VIVO", color = LiveRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
