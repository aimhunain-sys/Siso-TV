package com.sisotv.app

import android.os.Bundle
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import android.view.ViewGroup
import androidx.activity.result.ActivityResult
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.GoogleAuthProvider

private val Black = Color(0xFF090909)
private val Panel = Color(0xFF191919)
private val Red = Color(0xFFE50914)
private val White = Color(0xFFF5F5F5)
private val Muted = Color(0xFFAAAAAA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SisoTvApp() }
    }
}

data class Episode(
    val id: String = "",
    val title: String = "",
    val videoUrl: String = "",
    val episodeNumber: Long = 0,
    val premium: Boolean = false
)

data class Show(
    val id: String = "",
    val title: String = "",
    val desc: String = "",
    val posterUrl: String = "",
    val videoUrl: String = "",
    val tag: String = "LATEST",
    val premium: Boolean = false
)

data class WatchProgress(
    val id: String = "", val seriesId: String = "", val seriesTitle: String = "",
    val episodeTitle: String = "", val posterUrl: String = "", val videoUrl: String = "",
    val positionMs: Long = 0, val durationMs: Long = 0, val updatedAt: Long = 0
)

data class SupportMessage(
    val id: String = "", val senderUid: String = "", val senderRole: String = "user",
    val text: String = "", val createdAt: Long = 0
)

data class SupportThread(
    val uid: String = "", val email: String = "", val lastMessage: String = "",
    val updatedAt: Long = 0
)

@Composable
fun SisoTvApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val auth = remember { runCatching { FirebaseAuth.getInstance() }.getOrNull() }
    val db = remember { runCatching { FirebaseFirestore.getInstance() }.getOrNull() }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Sign in to continue") }
    var signedIn by remember { mutableStateOf(auth?.currentUser != null) }
    val googleSignInClient = remember {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(context.getString(com.sisotv.app.R.string.default_web_client_id))
            .requestEmail()
            .build()
        GoogleSignIn.getClient(context, options)
    }
    val googleSignInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result: ActivityResult ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                val credential = GoogleAuthProvider.getCredential(account.idToken, null)
                auth?.signInWithCredential(credential)
                    ?.addOnSuccessListener { signedIn = true; message = "Signed in with Google" }
                    ?.addOnFailureListener { message = it.localizedMessage ?: "Google sign-in failed" }
            } catch (error: ApiException) {
                message = error.localizedMessage ?: "Google sign-in cancelled or failed"
            }
        } else {
            message = "Google sign-in cancelled"
        }
    }
    var selectedTab by remember { mutableStateOf("Home") }
    var query by remember { mutableStateOf("") }
    var savedIds by remember { mutableStateOf(setOf<String>()) }
    var selectedShow by remember { mutableStateOf<Show?>(null) }
    var episodes by remember { mutableStateOf(listOf<Episode>()) }
    var selectedVideoUrl by remember { mutableStateOf<String?>(null) }
    var nowPlayingId by remember { mutableStateOf<String?>(null) }
    var nowPlayingTitle by remember { mutableStateOf("") }
    var resumePositionMs by remember { mutableStateOf(0L) }
    var resumeRequest by remember { mutableStateOf<WatchProgress?>(null) }
    var watchProgress by remember { mutableStateOf(listOf<WatchProgress>()) }
    var loadingEpisodes by remember { mutableStateOf(false) }
    var isAdmin by remember { mutableStateOf(false) }
    var adminTitle by remember { mutableStateOf("") }
    var adminDesc by remember { mutableStateOf("") }
    var adminTag by remember { mutableStateOf("LATEST") }
    var adminPoster by remember { mutableStateOf("") }
    var uploadingPoster by remember { mutableStateOf(false) }
    var adminEpisodeSeriesId by remember { mutableStateOf("") }
    var adminEpisodeTitle by remember { mutableStateOf("") }
    var adminEpisodeUrl by remember { mutableStateOf("") }
    var adminEpisodeNumber by remember { mutableStateOf("1") }
    var adminSeriesPremium by remember { mutableStateOf(false) }
    var adminEpisodePremium by remember { mutableStateOf(false) }
    var editingSeriesId by remember { mutableStateOf<String?>(null) }
    var adminEpisodes by remember { mutableStateOf(listOf<Episode>()) }
    var editingEpisodeId by remember { mutableStateOf<String?>(null) }
    var supportInput by remember { mutableStateOf("") }
    var supportMessages by remember { mutableStateOf(listOf<SupportMessage>()) }
    var supportThreads by remember { mutableStateOf(listOf<SupportThread>()) }
    var selectedSupportUid by remember { mutableStateOf<String?>(null) }
    var sendingSupportMessage by remember { mutableStateOf(false) }
    val posterPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            uploadingPoster = true
            val ref = FirebaseStorage.getInstance().reference.child("posters/${System.currentTimeMillis()}.jpg")
            ref.putFile(uri).continueWithTask { task ->
                if (!task.isSuccessful) throw (task.exception ?: Exception("Poster upload failed"))
                ref.downloadUrl
            }.addOnSuccessListener { url -> adminPoster = url.toString(); message = "Poster uploaded"; uploadingPoster = false }
                .addOnFailureListener { error -> message = error.localizedMessage ?: "Poster upload failed"; uploadingPoster = false }
        }
    }
    var shows by remember { mutableStateOf(listOf(
        Show("demo1", "Raat Ke Raaz", "Mohabbat, raaz aur ek aisa faisla jo sab kuch badal de.", tag = "LATEST"),
        Show("demo2", "Dil Ki Dastaan", "Ek dil, do raaste aur ankahee kahani.", tag = "TRENDING"),
        Show("demo3", "Ishq Ka Safar", "Romance aur suspense se bhari kahani.", tag = "WEB SERIES")
    )) }

    LaunchedEffect(signedIn, auth?.currentUser?.uid) {
        val currentUid = auth?.currentUser?.uid
        if (signedIn && db != null && currentUid != null) {
            db.collection("admins").document(currentUid).get()
                .addOnSuccessListener { isAdmin = it.exists() }
                .addOnFailureListener { isAdmin = false }
        } else isAdmin = false
        if (signedIn && db != null) {
            db.collection("series").get()
                .addOnSuccessListener { result ->
                    if (!result.isEmpty) shows = result.documents.mapNotNull { doc ->
                        doc.toObject(Show::class.java)?.copy(id = doc.id)
                    }
                }
                .addOnFailureListener { message = it.localizedMessage ?: "Could not load titles" }

            val uid = auth?.currentUser?.uid
            if (uid != null) {
                db.collection("users").document(uid).collection("continueWatching").get()
                    .addOnSuccessListener { result -> watchProgress = result.documents.mapNotNull { d -> d.toObject(WatchProgress::class.java)?.copy(id = d.id) }.sortedByDescending { it.updatedAt } }
                db.collection("users").document(uid).collection("myList").get()
                    .addOnSuccessListener { result -> savedIds = result.documents.map { it.id }.toSet() }
                    .addOnFailureListener { message = it.localizedMessage ?: "Could not load My List" }
            }
        } else {
            savedIds = emptySet()
        }
    }

    val supportTargetUid = if (isAdmin) selectedSupportUid else auth?.currentUser?.uid

    DisposableEffect(selectedTab, signedIn, isAdmin, db) {
        if (selectedTab == "Support" && signedIn && isAdmin && db != null) {
            val registration = db.collection("supportThreads").addSnapshotListener { snapshot, error ->
                if (error != null) message = error.localizedMessage ?: "Could not load support inbox"
                else if (snapshot != null) supportThreads = snapshot.documents.map { doc ->
                    SupportThread(doc.id, doc.getString("email") ?: "SISO TV user",
                        doc.getString("lastMessage") ?: "", doc.getLong("updatedAt") ?: 0L)
                }.sortedByDescending { it.updatedAt }
            }
            onDispose { registration.remove() }
        } else onDispose { }
    }

    DisposableEffect(selectedTab, signedIn, supportTargetUid, db) {
        if (selectedTab == "Support" && signedIn && supportTargetUid != null && db != null) {
            val registration = db.collection("supportThreads").document(supportTargetUid)
                .collection("messages").addSnapshotListener { snapshot, error ->
                    if (error != null) message = error.localizedMessage ?: "Could not load chat messages"
                    else if (snapshot != null) supportMessages = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(SupportMessage::class.java)?.copy(id = doc.id)
                    }.sortedBy { it.createdAt }
                }
            onDispose { registration.remove() }
        } else {
            supportMessages = emptyList()
            onDispose { }
        }
    }

    LaunchedEffect(selectedShow?.id) {
        val show = selectedShow
        episodes = emptyList()
        selectedVideoUrl = null
        val resume = resumeRequest?.takeIf { it.seriesId == show?.id }
        if (resume != null) {
            nowPlayingId = resume.id
            nowPlayingTitle = resume.episodeTitle
            resumePositionMs = resume.positionMs.coerceAtLeast(0L)
            selectedVideoUrl = resume.videoUrl
            resumeRequest = null
        } else {
            resumePositionMs = 0L
            nowPlayingId = null
        }
        if (show != null && db != null && !show.id.startsWith("demo")) {
            loadingEpisodes = true
            db.collection("series").document(show.id).collection("episodes").get()
                .addOnSuccessListener { result ->
                    episodes = result.documents.mapNotNull { doc ->
                        doc.toObject(Episode::class.java)?.copy(id = doc.id)
                    }.sortedBy { it.episodeNumber }
                    loadingEpisodes = false
                }
                .addOnFailureListener { loadingEpisodes = false; message = it.localizedMessage ?: "Could not load episodes" }
        }
    }

    fun toggleSaved(show: Show) {
        val uid = auth?.currentUser?.uid
        if (db == null || uid == null) {
            message = "Please sign in to save titles."
            return
        }
        val ref = db.collection("users").document(uid).collection("myList").document(show.id)
        if (show.id in savedIds) {
            ref.delete()
                .addOnSuccessListener { savedIds = savedIds - show.id; message = "Removed from My List" }
                .addOnFailureListener { message = it.localizedMessage ?: "Could not remove title" }
        } else {
            ref.set(mapOf("title" to show.title, "posterUrl" to show.posterUrl, "tag" to show.tag))
                .addOnSuccessListener { savedIds = savedIds + show.id; message = "Added to My List" }
                .addOnFailureListener { message = it.localizedMessage ?: "Could not save title" }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Red, background = Black, surface = Panel,
        onBackground = White, onSurface = White
    )) {
        Column(Modifier.fillMaxSize().background(Black).padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(
                    Brush.linearGradient(listOf(Color(0xFFFF3444), Color(0xFF8B0010)))),
                    contentAlignment = Alignment.Center) {
                    Text("▶", color = White, fontSize = 17.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(9.dp))
                Text("SISO ", color = White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                Text("TV", color = Red, fontSize = 27.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Surface(color = Panel, shape = RoundedCornerShape(20.dp)) {
                    Text(if (signedIn) "MEMBER" else "GUEST", color = Muted, fontSize = 10.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
            if (!signedIn) {
                Text("Your stories. Your screen.", color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(message, color = Muted)
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(password, { password = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(14.dp))
                Button(onClick = {
                    if (auth == null) { message = "Firebase setup is unavailable."; return@Button }
                    if (email.isBlank() || password.length < 6) { message = "Enter a valid email and 6+ character password."; return@Button }
                    auth.signInWithEmailAndPassword(email.trim(), password)
                        .addOnSuccessListener { signedIn = true; message = "Welcome back" }
                        .addOnFailureListener { message = it.localizedMessage ?: "Sign-in failed" }
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text("SIGN IN") }
                TextButton(onClick = {
                    if (auth == null) { message = "Firebase setup is unavailable."; return@TextButton }
                    if (email.isBlank() || password.length < 6) { message = "Enter email and a 6+ character password."; return@TextButton }
                    auth.createUserWithEmailAndPassword(email.trim(), password)
                        .addOnSuccessListener { signedIn = true; message = "Account created" }
                        .addOnFailureListener { message = it.localizedMessage ?: "Sign-up failed" }
                }, modifier = Modifier.fillMaxWidth()) { Text("CREATE ACCOUNT", color = White) }
                OutlinedButton(
                    onClick = { googleSignInLauncher.launch(googleSignInClient.signInIntent) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("CONTINUE WITH GOOGLE", color = White) }
            } else {
                if (selectedShow != null) {
                    TextButton(onClick = { selectedShow = null }) { Text("‹ BACK", color = Red) }
                    Text(selectedShow!!.title, color = White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text(selectedShow!!.desc, color = Muted)
                    Spacer(Modifier.height(12.dp))
                    Text(if (selectedShow!!.premium) "PREMIUM TITLE" else "AVAILABLE", color = Red, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { toggleSaved(selectedShow!!) }, colors = ButtonDefaults.buttonColors(containerColor = Red)) {
                        Text(if (selectedShow!!.id in savedIds) "REMOVE FROM MY LIST" else "ADD TO MY LIST")
                    }
                    Spacer(Modifier.height(12.dp))
                    if (selectedVideoUrl != null) {
                        Text("NOW PLAYING · $nowPlayingTitle", color = Red, fontWeight = FontWeight.Bold)
                        SisoVideoPlayer(selectedVideoUrl!!, resumePositionMs) { position, duration ->
                            val uid = auth?.currentUser?.uid
                            val show = selectedShow
                            val progressId = nowPlayingId
                            if (uid != null && db != null && show != null && progressId != null && duration > 0) {
                                val data = mapOf("seriesId" to show.id, "seriesTitle" to show.title,
                                    "episodeTitle" to nowPlayingTitle, "posterUrl" to show.posterUrl,
                                    "videoUrl" to selectedVideoUrl, "positionMs" to position,
                                    "durationMs" to duration, "updatedAt" to System.currentTimeMillis())
                                db.collection("users").document(uid).collection("continueWatching").document(progressId).set(data)
                            }
                        }
                    } else if (selectedShow!!.videoUrl.isNotBlank()) {
                        Button(onClick = {
                            if (selectedShow!!.premium && !isAdmin) {
                                message = "This title requires an active premium subscription."
                            } else {
                                nowPlayingId = selectedShow!!.id
                                nowPlayingTitle = selectedShow!!.title
                                selectedVideoUrl = selectedShow!!.videoUrl
                            }
                        }, colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text("PLAY") }
                    }
                    Text("Episodes", color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    if (loadingEpisodes) Text("Loading episodes…", color = Muted)
                    if (episodes.isEmpty() && !loadingEpisodes) Text("No episodes added yet.", color = Muted)
                    episodes.forEach { episode ->
                        Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(10.dp)).clickable {
                            if (episode.premium && !isAdmin) message = "This episode requires an active premium subscription."
                            else if (episode.videoUrl.isBlank()) message = "Video source is not available yet."
                            else { nowPlayingId = episode.id; nowPlayingTitle = episode.title; selectedVideoUrl = episode.videoUrl }
                        }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (episode.episodeNumber > 0) "EPISODE ${episode.episodeNumber}" else "EPISODE", color = Red, fontSize = 10.sp)
                                Text(episode.title.ifBlank { "Untitled episode" }, color = White, fontWeight = FontWeight.SemiBold)
                            }
                            Text(if (episode.videoUrl.isBlank()) "SOON" else "▶ PLAY", color = Muted, fontSize = 11.sp)
                        }
                    }
                } else {
                    when (selectedTab) {
                        "Home" -> {
                            Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                Text("STREAM WITHOUT LIMITS", color = Red, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Discover", color = White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                                Text("Stories worth staying up for.", color = Muted, fontSize = 13.sp)
                            }
                            val featured = shows.firstOrNull()
                            if (featured != null) {
                                Box(Modifier.fillMaxWidth().height(218.dp).clip(RoundedCornerShape(22.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF5A1018), Color(0xFF211014), Color(0xFF111111))))
                                    .clickable { selectedShow = featured }) {
                                    if (featured.posterUrl.isNotBlank()) {
                                        AsyncImage(model = featured.posterUrl, contentDescription = featured.title,
                                            modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                    }
                                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                                        listOf(Color(0xEE090909), Color(0x88090909), Color.Transparent))))
                                    Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                                        Surface(color = Red, shape = RoundedCornerShape(5.dp)) {
                                            Text("SISO ORIGINAL", color = White, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(featured.title, color = White, fontSize = 25.sp, fontWeight = FontWeight.Black,
                                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(featured.desc, color = Color(0xFFDDDDDD), fontSize = 11.sp, maxLines = 2,
                                            overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(12.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                            Button(onClick = { selectedShow = featured }, colors = ButtonDefaults.buttonColors(containerColor = Red),
                                                contentPadding = PaddingValues(horizontal = 17.dp, vertical = 8.dp)) {
                                                Text("▶  EXPLORE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(onClick = { toggleSaved(featured) },
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                                                Text(if (featured.id in savedIds) "♥ SAVED" else "+ MY LIST", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Trending now", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.weight(1f))
                                Text("EXPLORE", color = Red, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(10.dp))
                            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(shows.drop(1).ifEmpty { shows }) { item ->
                                    Column(Modifier.width(142.dp).clickable { selectedShow = item }) {
                                        Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(14.dp))
                                            .background(Brush.linearGradient(listOf(Color(0xFF4C1820), Color(0xFF171717))))) {
                                            if (item.posterUrl.isNotBlank()) AsyncImage(model = item.posterUrl, contentDescription = item.title,
                                                modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                            Text("▶", color = White, fontSize = 24.sp, modifier = Modifier.align(Alignment.Center))
                                            if (item.premium) Surface(color = Color(0xFFD5A33A), shape = RoundedCornerShape(5.dp),
                                                modifier = Modifier.align(Alignment.TopEnd).padding(7.dp)) {
                                                Text("VIP", color = Black, fontSize = 9.sp, fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                                            }
                                        }
                                        Spacer(Modifier.height(7.dp))
                                        Text(item.title, color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.tag, color = Muted, fontSize = 10.sp)
                                    }
                                }
                            }
                            if (watchProgress.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                Text("CONTINUE WATCHING", color = Red, fontWeight = FontWeight.Bold)
                                watchProgress.take(5).forEach { progress ->
                                    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(10.dp))
                                        .clickable {
                                            val show = shows.firstOrNull { it.id == progress.seriesId }
                                            if (show != null && progress.videoUrl.isNotBlank()) {
                                                resumeRequest = progress
                                                selectedShow = show
                                                if (selectedShow?.id == show.id) {
                                                    nowPlayingId = progress.id
                                                    nowPlayingTitle = progress.episodeTitle
                                                    resumePositionMs = progress.positionMs.coerceAtLeast(0L)
                                                    selectedVideoUrl = progress.videoUrl
                                                    resumeRequest = null
                                                }
                                            } else message = "This title is no longer available."
                                        }
                                        .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(progress.seriesTitle, color = White, fontWeight = FontWeight.SemiBold)
                                            Text(progress.episodeTitle, color = Muted, fontSize = 12.sp)
                                            val percent = if (progress.durationMs > 0) ((progress.positionMs * 100) / progress.durationMs).toInt().coerceIn(0, 100) else 0
                                            Text("$percent% watched · Open title to continue", color = Red, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                        "Search" -> {
                            Text("Search", color = White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            OutlinedTextField(query, { query = it }, label = { Text("Search series") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        }
                        "My List" -> {
                            Text("My List", color = White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            Text("Your saved titles synced to your account", color = Muted)
                        }
                        "Support" -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Help & Support", color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.weight(1f))
                                if (isAdmin && selectedSupportUid != null) {
                                    TextButton(onClick = { selectedSupportUid = null }) { Text("INBOX", color = Red) }
                                }
                            }
                            if (isAdmin && selectedSupportUid == null) {
                                Text("Select a customer conversation", color = Muted)
                                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(supportThreads, key = { it.uid }) { thread ->
                                        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(10.dp))
                                            .clickable { selectedSupportUid = thread.uid }.padding(14.dp)) {
                                            Text(thread.email, color = White, fontWeight = FontWeight.SemiBold)
                                            Text(thread.lastMessage, color = Muted, fontSize = 13.sp, maxLines = 2)
                                        }
                                    }
                                    if (supportThreads.isEmpty()) item { Text("No support messages yet.", color = Muted) }
                                }
                            } else {
                                Text(if (isAdmin) "Customer conversation" else "Our team usually replies as soon as possible.",
                                    color = Muted, fontSize = 12.sp)
                                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(supportMessages, key = { it.id }) { chat ->
                                        Row(Modifier.fillMaxWidth(),
                                            horizontalArrangement = if (chat.senderRole == "admin") Arrangement.Start else Arrangement.End) {
                                            Column(Modifier.widthIn(max = 290.dp).background(
                                                if (chat.senderRole == "admin") Panel else Color(0xFF382020),
                                                RoundedCornerShape(12.dp)).padding(12.dp)) {
                                                Text(if (chat.senderRole == "admin") "SISO TV SUPPORT" else "YOU",
                                                    color = Red, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                Text(chat.text, color = White)
                                            }
                                        }
                                    }
                                    if (supportMessages.isEmpty()) item {
                                        Text("Assalam-o-Alaikum! SISO TV Support mein khush aamdeed. Apna sawal yahan bhejein.",
                                            color = Muted)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(supportInput, { supportInput = it },
                                        placeholder = { Text("Type your message...") },
                                        modifier = Modifier.weight(1f), maxLines = 3)
                                    Spacer(Modifier.width(8.dp))
                                    Button(enabled = supportInput.isNotBlank() && !sendingSupportMessage &&
                                        supportTargetUid != null && db != null,
                                        onClick = {
                                            val uid = supportTargetUid ?: return@Button
                                            val currentUid = auth?.currentUser?.uid ?: return@Button
                                            val body = supportInput.trim()
                                            if (body.isBlank()) return@Button
                                            sendingSupportMessage = true
                                            val thread = db!!.collection("supportThreads").document(uid)
                                            val role = if (isAdmin) "admin" else "user"
                                            val now = System.currentTimeMillis()
                                            val data = mapOf("senderUid" to currentUid, "senderRole" to role,
                                                "text" to body, "createdAt" to now)
                                            val threadData = mapOf("ownerUid" to uid,
                                                "email" to (if (isAdmin) supportThreads.firstOrNull { it.uid == uid }?.email ?: "SISO TV user"
                                                    else auth.currentUser?.email ?: "SISO TV user"),
                                                "lastMessage" to body, "updatedAt" to now)
                                            thread.set(threadData, com.google.firebase.firestore.SetOptions.merge())
                                                .continueWithTask { task ->
                                                    if (!task.isSuccessful) throw (task.exception ?: Exception("Could not open support thread"))
                                                    thread.collection("messages").add(data)
                                                }.addOnSuccessListener {
                                                    supportInput = ""; sendingSupportMessage = false
                                                }.addOnFailureListener { error ->
                                                    message = error.localizedMessage ?: "Message could not be sent"
                                                    sendingSupportMessage = false
                                                }
                                        }, colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text("SEND") }
                                }
                            }
                        }
                        else -> {
                            Column(
                                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                            ) {
                            Text("Profile", color = White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            Text(auth?.currentUser?.email ?: "SISO TV member", color = Muted)
                            Spacer(Modifier.height(12.dp))
                            if (isAdmin && db != null) {
                                Text("ADMIN PANEL", color = Red, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text(if (editingSeriesId == null) "Add a series" else "Edit series", color = White, fontWeight = FontWeight.SemiBold)
                                OutlinedTextField(adminTitle, { adminTitle = it }, label = { Text("Series title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                OutlinedTextField(adminDesc, { adminDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(adminTag, { adminTag = it }, label = { Text("Category / tag") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                OutlinedTextField(adminPoster, { adminPoster = it }, label = { Text("Poster image URL (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                Button(onClick = { posterPicker.launch("image/*") }, enabled = !uploadingPoster, colors = ButtonDefaults.buttonColors(containerColor = Panel)) { Text(if (uploadingPoster) "UPLOADING POSTER..." else "CHOOSE POSTER FROM GALLERY") }
                                if (adminPoster.isNotBlank()) AsyncImage(model = adminPoster, contentDescription = "Selected poster preview", modifier = Modifier.fillMaxWidth().height(120.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = adminSeriesPremium, onCheckedChange = { adminSeriesPremium = it })
                                    Text("Premium series", color = White)
                                }
                                Button(onClick = {
                                    if (adminTitle.isBlank()) { message = "Series title is required."; return@Button }
                                    val data = mapOf("title" to adminTitle.trim(), "desc" to adminDesc.trim(),
                                        "tag" to adminTag.trim().ifBlank { "LATEST" }, "posterUrl" to adminPoster.trim(),
                                        "videoUrl" to "", "premium" to adminSeriesPremium)
                                    val id = editingSeriesId
                                    if (id == null) {
                                        db.collection("series").add(data).addOnSuccessListener {
                                            message = "Series added"; adminTitle = ""; adminDesc = ""; adminPoster = ""; adminSeriesPremium = false
                                            db.collection("series").get().addOnSuccessListener { result ->
                                                shows = result.documents.mapNotNull { doc -> doc.toObject(Show::class.java)?.copy(id = doc.id) }
                                            }
                                        }.addOnFailureListener { message = it.localizedMessage ?: "Series save failed" }
                                    } else {
                                        db.collection("series").document(id).set(data).addOnSuccessListener {
                                            message = "Series updated"; editingSeriesId = null; adminTitle = ""; adminDesc = ""; adminPoster = ""; adminSeriesPremium = false
                                            db.collection("series").get().addOnSuccessListener { result ->
                                                shows = result.documents.mapNotNull { doc -> doc.toObject(Show::class.java)?.copy(id = doc.id) }
                                            }
                                        }.addOnFailureListener { message = it.localizedMessage ?: "Series update failed" }
                                    }
                                }, colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text(if (editingSeriesId == null) "SAVE SERIES" else "UPDATE SERIES") }
                                Text("Manage series", color = White, fontWeight = FontWeight.SemiBold)
                                shows.filterNot { it.id.startsWith("demo") }.forEach { item ->
                                    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(8.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(item.title, color = White, modifier = Modifier.weight(1f))
                                        TextButton(onClick = {
                                            editingSeriesId = item.id; adminTitle = item.title; adminDesc = item.desc
                                            adminTag = item.tag; adminPoster = item.posterUrl; adminSeriesPremium = item.premium
                                        }) { Text("EDIT", color = Red) }
                                        TextButton(onClick = {
                                            db.collection("series").document(item.id).delete().addOnSuccessListener {
                                                shows = shows.filterNot { it.id == item.id }; message = "Series deleted"
                                            }.addOnFailureListener { message = it.localizedMessage ?: "Delete failed" }
                                        }) { Text("DELETE", color = Red) }
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Text("Add episode", color = White, fontWeight = FontWeight.SemiBold)
                                var seriesMenuExpanded by remember { mutableStateOf(false) }
                                val selectedAdminSeries = shows.firstOrNull { it.id == adminEpisodeSeriesId }
                                Box(Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { seriesMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                                        Text(selectedAdminSeries?.title ?: "SELECT SERIES FOR EPISODES", color = White)
                                    }
                                    DropdownMenu(expanded = seriesMenuExpanded, onDismissRequest = { seriesMenuExpanded = false }) {
                                        shows.filterNot { it.id.startsWith("demo") }.forEach { seriesItem ->
                                            DropdownMenuItem(
                                                text = { Text(seriesItem.title) },
                                                onClick = {
                                                    adminEpisodeSeriesId = seriesItem.id
                                                    adminEpisodes = emptyList()
                                                    editingEpisodeId = null
                                                    adminEpisodeTitle = ""
                                                    adminEpisodeUrl = ""
                                                    adminEpisodePremium = false
                                                    seriesMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(adminEpisodeTitle, { adminEpisodeTitle = it }, label = { Text("Episode title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                OutlinedTextField(adminEpisodeNumber, { adminEpisodeNumber = it }, label = { Text("Episode number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                OutlinedTextField(adminEpisodeUrl, { adminEpisodeUrl = it }, label = { Text("Authorised video URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = adminEpisodePremium, onCheckedChange = { adminEpisodePremium = it })
                                    Text("Premium episode", color = White)
                                }
                                Button(onClick = {
                                    val number = adminEpisodeNumber.toLongOrNull()
                                    if (adminEpisodeSeriesId.isBlank() || adminEpisodeTitle.isBlank() || number == null || adminEpisodeUrl.isBlank()) { message = "Complete all episode fields with a valid number."; return@Button }
                                    val collection = db.collection("series").document(adminEpisodeSeriesId.trim()).collection("episodes")
                                    val data = mapOf("title" to adminEpisodeTitle.trim(), "episodeNumber" to number, "videoUrl" to adminEpisodeUrl.trim(), "premium" to adminEpisodePremium)
                                    val target = editingEpisodeId
                                    if (target == null) {
                                        collection.add(data).addOnSuccessListener {
                                            message = "Episode added"; adminEpisodeTitle = ""; adminEpisodeUrl = ""; adminEpisodePremium = false
                                            collection.get().addOnSuccessListener { result -> adminEpisodes = result.documents.mapNotNull { d -> d.toObject(Episode::class.java)?.copy(id = d.id) }.sortedBy { it.episodeNumber } }
                                        }.addOnFailureListener { message = it.localizedMessage ?: "Episode save failed" }
                                    } else {
                                        collection.document(target).set(data).addOnSuccessListener {
                                            message = "Episode updated"; editingEpisodeId = null; adminEpisodeTitle = ""; adminEpisodeUrl = ""; adminEpisodePremium = false
                                            collection.get().addOnSuccessListener { result -> adminEpisodes = result.documents.mapNotNull { d -> d.toObject(Episode::class.java)?.copy(id = d.id) }.sortedBy { it.episodeNumber } }
                                        }.addOnFailureListener { message = it.localizedMessage ?: "Episode update failed" }
                                    }
                                }, colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text(if (editingEpisodeId == null) "SAVE EPISODE" else "UPDATE EPISODE") }
                                TextButton(onClick = {
                                    if (adminEpisodeSeriesId.isBlank()) { message = "Enter series document ID first."; return@TextButton }
                                    db.collection("series").document(adminEpisodeSeriesId.trim()).collection("episodes").get()
                                        .addOnSuccessListener { result -> adminEpisodes = result.documents.mapNotNull { d -> d.toObject(Episode::class.java)?.copy(id = d.id) }.sortedBy { it.episodeNumber }; message = "Episodes loaded" }
                                        .addOnFailureListener { message = it.localizedMessage ?: "Could not load episodes" }
                                }) { Text("LOAD EPISODES", color = White) }
                                adminEpisodes.forEach { episode ->
                                    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(8.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("EP " + episode.episodeNumber + ": " + episode.title, color = White)
                                            Text(if (episode.premium) "PREMIUM" else "FREE", color = Muted, fontSize = 10.sp)
                                        }
                                        TextButton(onClick = { editingEpisodeId = episode.id; adminEpisodeTitle = episode.title; adminEpisodeNumber = episode.episodeNumber.toString(); adminEpisodeUrl = episode.videoUrl; adminEpisodePremium = episode.premium }) { Text("EDIT", color = Red) }
                                        TextButton(onClick = {
                                            db.collection("series").document(adminEpisodeSeriesId.trim()).collection("episodes").document(episode.id).delete()
                                                .addOnSuccessListener { adminEpisodes = adminEpisodes.filterNot { it.id == episode.id }; message = "Episode deleted" }
                                                .addOnFailureListener { message = it.localizedMessage ?: "Episode delete failed" }
                                        }) { Text("DELETE", color = Red) }
                                    }
                                }
                            } else {
                                Text("Admin tools are not enabled for this account.", color = Muted, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = { selectedSupportUid = null; selectedTab = "Support" }, modifier = Modifier.fillMaxWidth()) {
                                Text("HELP & SUPPORT CHAT", color = White)
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { auth?.signOut(); signedIn = false; selectedTab = "Home"; message = "Signed out" },
                                colors = ButtonDefaults.buttonColors(containerColor = Red)) { Text("SIGN OUT") }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (selectedTab != "Profile") {
                        val visibleShows = shows.filter { show ->
                            val matchesSearch = query.isBlank() || show.title.contains(query, true) || show.tag.contains(query, true)
                            val matchesList = selectedTab != "My List" || show.id in savedIds
                            matchesSearch && matchesList
                        }
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(visibleShows, key = { it.id }) { show ->
                                Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp))
                                    .clickable { selectedShow = show }.padding(16.dp)) {
                                    if (show.posterUrl.isNotBlank()) AsyncImage(model = show.posterUrl, contentDescription = show.title, modifier = Modifier.fillMaxWidth().height(170.dp))
                                    Text(show.tag, color = Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(show.title, color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                    Text(show.desc, color = Muted, fontSize = 13.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (show.premium) Text("PREMIUM", color = Red, fontSize = 11.sp)
                                        Spacer(Modifier.weight(1f))
                                        Text(if (show.id in savedIds) "♥ SAVED" else "VIEW DETAILS", color = Muted, fontSize = 11.sp)
                                    }
                                }
                            }
                            if (visibleShows.isEmpty()) item { Text("No titles found.", color = Muted) }
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    Text(message, color = Muted, fontSize = 11.sp)
                    NavigationBar(containerColor = Panel) {
                        listOf("Home", "Search", "My List", "Profile").forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab; selectedShow = null },
                                icon = {
                                    Icon(when (tab) {
                                        "Home" -> Icons.Filled.Home
                                        "Search" -> Icons.Filled.Search
                                        "My List" -> Icons.Filled.Favorite
                                        else -> Icons.Filled.Person
                                    }, contentDescription = tab)
                                },
                                label = { Text(tab, fontSize = 10.sp) },
                                colors = NavigationBarItemDefaults.colors(selectedIconColor = Red, selectedTextColor = White,
                                    indicatorColor = Color(0xFF382020), unselectedTextColor = Muted)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SisoVideoPlayer(url: String, startPositionMs: Long, onProgress: (Long, Long) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            prepare()
            if (startPositionMs > 0L) seekTo(startPositionMs)
            playWhenReady = true
        }
    }
    LaunchedEffect(player) {
        while (true) {
            if (player.isPlaying && player.duration > 0) onProgress(player.currentPosition.coerceAtLeast(0L), player.duration)
            kotlinx.coroutines.delay(10000)
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
        },
        update = { it.player = player },
        modifier = Modifier.fillMaxWidth().height(220.dp)
    )
}
