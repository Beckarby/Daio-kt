package com.beckarby.daio

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.FileProvider
import com.beckarby.daio.core.platform.AndroidFilePickerBridge
import com.beckarby.daio.core.platform.AndroidNotificationBridge
import com.beckarby.daio.core.platform.PickedFile
import com.beckarby.daio.core.platform.PlatformContextHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pendingPhotoFile: File? = null

    private val openDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        handlePickedUri(uri)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted: Boolean ->
        AndroidNotificationBridge.deliverPermissionResult(granted)
    }

    private val googleDriveLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val uri = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
        handlePickedUri(uri)
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success: Boolean ->
        val file = pendingPhotoFile
        pendingPhotoFile = null
        if (success && file != null && file.exists() && file.length() > 0L) {
            AndroidFilePickerBridge.deliverResult(
                PickedFile(
                    name = file.name,
                    sizeBytes = file.length(),
                    uriOrPath = file.absolutePath,
                ),
            )
        } else {
            file?.delete()
            AndroidFilePickerBridge.deliverResult(null)
        }
    }

    private fun handlePickedUri(uri: Uri?) {
        if (uri == null) {
            AndroidFilePickerBridge.deliverResult(null)
            return
        }
        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        activityScope.launch {
            val picked = withContext(Dispatchers.IO) {
                importUriToLocalStorage(uri)
            }
            AndroidFilePickerBridge.deliverResult(picked)
        }
    }

    private fun importUriToLocalStorage(uri: Uri): PickedFile {
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "documento"
        var sizeBytes = 0L
        runCatching {
            contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
        }

        val safeName = displayName.replace(Regex("[/\\\\:*?\"<>|]"), "_")
        val docsDir = File(filesDir, "documents").apply { mkdirs() }
        val localCopy = File(docsDir, "${System.currentTimeMillis()}_$safeName")
        val copiedOk = runCatching {
            contentResolver.openInputStream(uri)?.use { input ->
                localCopy.outputStream().use { output ->
                    input.copyTo(output)
                }
            } != null && localCopy.exists() && localCopy.length() > 0L
        }.getOrDefault(false)

        return if (copiedOk) {
            PickedFile(
                name = displayName,
                sizeBytes = localCopy.length(),
                uriOrPath = localCopy.absolutePath,
            )
        } else {
            localCopy.delete()
            PickedFile(
                name = displayName,
                sizeBytes = sizeBytes.coerceAtLeast(1L),
                uriOrPath = uri.toString(),
            )
        }
    }

    private fun launchCameraCapture() {
        val scansDir = File(filesDir, "scans").apply { mkdirs() }
        val photoFile = File(scansDir, "Apuntes_${System.currentTimeMillis()}.jpg")
        val uri = runCatching {
            FileProvider.getUriForFile(this, "${packageName}.fileprovider", photoFile)
        }.getOrNull()
        if (uri == null) {
            AndroidFilePickerBridge.deliverResult(null)
            return
        }
        pendingPhotoFile = photoFile
        runCatching {
            takePictureLauncher.launch(uri)
        }.onFailure {
            pendingPhotoFile = null
            photoFile.delete()
            AndroidFilePickerBridge.deliverResult(null)
        }
    }

    private fun launchGoogleDrivePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra("android.provider.extra.SHOW_ADVANCED", true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val driveRoot = DocumentsContract.buildRootsUri("com.google.android.apps.docs.storage")
                putExtra(DocumentsContract.EXTRA_INITIAL_URI, driveRoot)
            }
        }
        runCatching {
            googleDriveLauncher.launch(intent)
        }.onFailure {
            openDocumentLauncher.launch(arrayOf("*/*"))
        }
    }

    private fun registerBridge() {
        AndroidFilePickerBridge.register(
            owner = this,
            openDocumentLauncher = { mimeTypes ->
                val types = mimeTypes.ifEmpty { listOf("*/*") }.toTypedArray()
                runCatching {
                    openDocumentLauncher.launch(types)
                }.onFailure {
                    AndroidFilePickerBridge.deliverResult(null)
                }
            },
            capturePhotoLauncher = ::launchCameraCapture,
            googleDriveLauncher = ::launchGoogleDrivePicker,
        )
        AndroidNotificationBridge.register(
            owner = this,
            requestPermissionLauncher = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    runCatching {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }.onFailure {
                        AndroidNotificationBridge.deliverPermissionResult(false)
                    }
                } else {
                    AndroidNotificationBridge.deliverPermissionResult(true)
                }
            },
        )
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme.equals("daio", ignoreCase = true)) {
            handleIncomingDeepLink(data.toString())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        PlatformContextHolder.init(applicationContext)
        registerBridge()
        handleDeepLinkIntent(intent)

        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        registerBridge()
    }

    override fun onDestroy() {
        AndroidFilePickerBridge.unregister(this)
        AndroidNotificationBridge.unregister(this)
        super.onDestroy()
        activityScope.cancel()
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
