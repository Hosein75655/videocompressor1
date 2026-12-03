herepackage ir.hzare.video_compressor

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.abedelazizshe.lightcompressorlibrary.VideoCompressor
import com.abedelazizshe.lightcompressorlibrary.VideoQuality
import com.abedelazizshe.lightcompressorlibrary.config.Configuration
import com.abedelazizshe.lightcompressorlibrary.config.SaveLocation
import com.abedelazizshe.lightcompressorlibrary.config.SharedStorageConfiguration
import kotlinx.coroutines.launch
import java.io.File

val PrimaryGreen = Color(0xFF2E7D32)
val DarkBrown = Color(0xFF4E342E)
val LightBg = Color(0xFFEFEBE9)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = LightBg) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
fun AppRoot() {
    var screenState by remember { mutableStateOf("welcome") }

    AnimatedContent(targetState = screenState, label = "ScreenTransition") { targetScreen ->
        if (targetScreen == "welcome") {
            WelcomeScreen(onEnterClick = { screenState = "main" })
        } else {
            CompressorMainScreen()
        }
    }
}

@Composable
fun WelcomeScreen(onEnterClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "مهندس حسین زارع",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryGreen
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "برنامه فشرده‌سازی حرفه‌ای ویدیو آفلاین",
                    fontSize = 14.sp,
                    color = DarkBrown
                )
            }
        }
        Spacer(modifier = Modifier.height(40.dp))
        Button(
            onClick = onEnterClick,
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp)
        ) {
            Text(text = "ورود به برنامه", fontSize = 18.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun CompressorMainScreen() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var originalSize by remember { mutableStateOf<String?>(null) }
    var isCompressing by remember { mutableStateOf(false) }
    var progressVal by remember { mutableStateOf(0f) }
    var compressedPath by remember { mutableStateOf<String?>(null) }
    var compressedSize by remember { mutableStateOf<String?>(null) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedUri = it
            compressedPath = null
            compressedSize = null
            originalSize = getReadableFileSize(context, it)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "فشرده‌ساز ویدیو",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = DarkBrown,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.VideoFile,
                        contentDescription = "Video",
                        tint = PrimaryGreen,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { if (!isCompressing) videoPicker.launch("video/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = if (selectedUri == null) "انتخاب ویدیو" else "تغییر ویدیو", color = Color.White)
                    }
                    if (originalSize != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "حجم اصلی: $originalSize", fontSize = 14.sp, color = Color.Gray)
                    }
                }
            }

            if (isCompressing) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(text = "در حال فشرده‌سازی: ${(progressVal).toInt()}%", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = progressVal / 100f,
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = PrimaryGreen,
                    trackColor = Color.LightGray
                )
            }

            if (compressedPath != null) {
                Spacer(modifier = Modifier.height(20.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Done", tint = PrimaryGreen, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "فشرده‌سازی با موفقیت انجام شد!", fontWeight = FontWeight.Bold, color = PrimaryGreen)
                        Text(text = "حجم جدید: $compressedSize", fontSize = 14.sp, color = DarkBrown)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { shareVideo(context, compressedPath!!) },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "اشتراک‌گذاری ویدیو", color = Color.White)
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                selectedUri?.let { uri ->
                    isCompressing = true
                    progressVal = 0f
                    compressedPath = null

                    coroutineScope.launch {
                        VideoCompressor.start(
                            context = context,
                            uris = listOf(uri),
                            isStreamable = false,
                            sharedStorageConfiguration = SharedStorageConfiguration(
                                saveAt = SaveLocation.movies,
                                subFolderName = "CompressedVideos"
                            ),
                            configureWith = Configuration(
                                quality = VideoQuality.MEDIUM,
                                isMinBitrateCheckEnabled = false,
                                keepDisplayTitle = false
                            ),
                            listener = object : com.abedelazizshe.lightcompressorlibrary.CompressionListener {
                                override fun onStart(index: Int) {
                                    isCompressing = true
                                }
                                override fun onProgress(index: Int, percent: Float) {
                                    progressVal = percent
                                }
                                override fun onSuccess(index: Int, size: Long, path: String?) {
                                    isCompressing = false
                                    compressedPath = path
                                    compressedSize = "${size / (1024 * 1024)} MB"
                                    Toast.makeText(context, "فشرده‌سازی پایان یافت", Toast.LENGTH_SHORT).show()
                                }
                                override fun onFailure(index: Int, failureMessage: String) {
                                    isCompressing = false
                                    Toast.makeText(context, "خطا: $failureMessage", Toast.LENGTH_LONG).show()
                                }
                                override fun onCancelled(index: Int) {
                                    isCompressing = false
                                }
                            }
                        )
                    }
                }
            },
            enabled = selectedUri != null && !isCompressing,
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(bottom = 8.dp)
        ) {
            Text(text = "فشردن ویدیو", fontSize = 18.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

fun getReadableFileSize(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use {
            val bytes = it.statSize
            val mb = bytes.toDouble() / (1024 * 1024)
            String.format("%.2f MB", mb)
        } ?: "نامشخص"
    } catch (e: Exception) {
        "نامشخص"
    }
}

fun shareVideo(context: Context, filePath: String) {
    try {
        val file = File(filePath)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری ویدیو فشرده شده"))
    } catch (e: Exception) {
        Toast.makeText(context, "خطا در اشتراک‌گذاری", Toast.LENGTH_SHORT).show()
    }
}
