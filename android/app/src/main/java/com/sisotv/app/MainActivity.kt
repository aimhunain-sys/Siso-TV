package com.sisotv.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

private val Black = Color(0xFF090909)
private val Panel = Color(0xFF191919)
private val Red = Color(0xFFE50914)
private val White = Color(0xFFF5F5F5)
private val Muted = Color(0xFFAAAAAA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (FirebaseApp.getApps(this).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApiKey("AIzaSyBDH1QCqvrjPLk3X-KWDZEGaDyu1JfzwbA")
                .setApplicationId("1:304246969267:android:REPLACE_ANDROID_APP_ID")
                .setProjectId("myotap-34f6e")
                .setStorageBucket("myotap-34f6e.firebasestorage.app")
                .build()
            // Firebase Android app registration is required before native Firebase can initialize.
            // Replace the placeholder application ID with the Android app ID from Firebase Console.
            runCatching { FirebaseApp.initializeApp(this, options) }
        }
        setContent { SisoTvApp() }
    }
}

data class Show(
    val id: String = "",
    val title: String = "",
    val desc: String = "",
    val posterUrl: String = "",
    val videoUrl: String = "",
    val tag: String = "LATEST",
    val premium: Boolean = false
)

@Composable
fun SisoTvApp() {
    val auth = remember { runCatching { FirebaseAuth.getInstance() }.getOrNull() }
    val db = remember { runCatching { FirebaseFirestore.getInstance() }.getOrNull() }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Sign in to continue") }
    var signedIn by remember { mutableStateOf(auth?.currentUser != null) }
    var shows by remember { mutableStateOf(listOf(
        Show("demo1", "Raat Ke Raaz", "Mohabbat, raaz aur ek aisa faisla jo sab kuch badal de.", tag = "LATEST"),
        Show("demo2", "Dil Ki Dastaan", "Ek dil, do raaste aur ankahee kahani.", tag = "TRENDING"),
        Show("demo3", "Ishq Ka Safar", "Romance aur suspense se bhari kahani.", tag = "WEB SERIES")
    )) }

    LaunchedEffect(signedIn) {
        if (signedIn && db != null) {
            db.collection("series").get()
                .addOnSuccessListener { result ->
                    if (!result.isEmpty) shows = result.documents.mapNotNull { doc ->
                        doc.toObject(Show::class.java)?.copy(id = doc.id)
                    }
                }
                .addOnFailureListener { message = it.localizedMessage ?: "Could not load titles" }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Red, background = Black, surface = Panel,
        onBackground = White, onSurface = White
    )) {
        Column(Modifier.fillMaxSize().background(Black).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("SISO ", color = White, fontSize = 28.sp, fontWeight = FontWeight.Black)
                Text("TV", color = Red, fontSize = 28.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Text(if (signedIn) "ACCOUNT" else "GUEST", color = Muted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(22.dp))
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
                    if (auth == null) { message = "Firebase Android app setup is still required."; return@Button }
                    if (email.isBlank() || password.length < 6) { message = "Enter a valid email and 6+ character password."; return@Button }
                    auth.signInWithEmailAndPassword(email.trim(), password)
                        .addOnSuccessListener { signedIn = true; message = "Welcome back" }
                        .addOnFailureListener { message = it.localizedMessage ?: "Sign-in failed" }
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Red)) {
                    Text("SIGN IN")
                }
                TextButton(onClick = {
                    if (auth == null) { message = "Firebase Android app setup is still required."; return@TextButton }
                    if (email.isBlank() || password.length < 6) { message = "Enter email and a 6+ character password."; return@TextButton }
                    auth.createUserWithEmailAndPassword(email.trim(), password)
                        .addOnSuccessListener { signedIn = true; message = "Account created" }
                        .addOnFailureListener { message = it.localizedMessage ?: "Sign-up failed" }
                }, modifier = Modifier.fillMaxWidth()) { Text("CREATE ACCOUNT", color = White) }
            } else {
                Text("Discover", color = White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Latest releases and SISO originals", color = Muted)
                Spacer(Modifier.height(16.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(shows) { show ->
                        Column(
                            Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp))
                                .clickable { message = if (show.premium) "Premium access will be enabled with subscriptions." else "Select a video source to start playback." }
                                .padding(16.dp)
                        ) {
                            Text(show.tag, color = Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(show.title, color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text(show.desc, color = Muted, fontSize = 13.sp)
                            if (show.premium) Text("PREMIUM", color = Red, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(message, color = Muted, fontSize = 12.sp)
                TextButton(onClick = { auth?.signOut(); signedIn = false; message = "Signed out" }) { Text("SIGN OUT", color = Red) }
            }
        }
    }
}
