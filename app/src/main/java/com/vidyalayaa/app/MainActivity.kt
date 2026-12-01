package com.vidyalayaa.app

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.vidyalayaa.app.nfc.NfcBus
import com.vidyalayaa.app.push.NotificationBus
import com.vidyalayaa.app.push.NotificationSyncWorker
import com.vidyalayaa.app.push.PushRegistrar
import com.vidyalayaa.app.push.buildNotificationOpenUri
import com.vidyalayaa.app.ui.AppRoot
import com.vidyalayaa.app.ui.state.AppViewModel
import com.vidyalayaa.app.util.DeepLinkBus
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private val vm: AppViewModel by viewModels()
    private var nfcAdapter: NfcAdapter? = null
    private var nfcPendingIntent: PendingIntent? = null

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                val app = application as? VidyalayaaApp
                if (app?.container?.auth?.session != null) {
                    NotificationSyncWorker.schedule(this)
                }
            }
            NotificationBus.emitUpdated()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as VidyalayaaApp).container
        if (savedInstanceState == null) {
            container.appLock.onAppStart(hasActiveSession = container.auth.session != null)
        }
        lifecycleScope.launch {
            container.appLock.state.collect { lockState ->
                if (lockState.isLocked) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }
        PushRegistrar.ensureChannel(this)
        askNotifications()
        initNfc()
        handleIntent(intent)
        setContent {
            AppRoot(container = container, vm = vm)
        }
    }

    override fun onStart() {
        super.onStart()
        val container = (application as VidyalayaaApp).container
        if (!isChangingConfigurations) {
            container.appLock.onForegrounded(hasActiveSession = container.auth.session != null)
        }
    }

    override fun onStop() {
        super.onStop()
        val container = (application as VidyalayaaApp).container
        if (!isChangingConfigurations) {
            container.appLock.onBackgrounded()
        }
    }

    private fun initNfc() {
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        val intent = Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else 0
        nfcPendingIntent = PendingIntent.getActivity(this, 0, intent, flags)
    }

    override fun onResume() {
        super.onResume()
        nfcAdapter?.enableForegroundDispatch(this, nfcPendingIntent, null, null)
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableForegroundDispatch(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        handleNfcIntent(intent)

        val data: Uri? = intent.data
        if (data == null) {
            val extras = intent.extras ?: return
            val hasFcmExtras = listOf("delivery_id", "google.message_id", "gcm.message_id", "link", "route", "deep_link", "url")
                .any { extras.containsKey(it) }
            if (hasFcmExtras) {
                val rawLink = extras.getString("link")
                    ?: extras.getString("route")
                    ?: extras.getString("deep_link")
                    ?: extras.getString("url")
                    ?: "/notifications"
                val schoolId = extras.getString("school_id")
                DeepLinkBus.emit(buildNotificationOpenUri(rawLink, schoolId))
            }
            return
        }
        when (data.scheme) {
            "vidyalayaa" -> DeepLinkBus.emit(data)
            "https", "http" -> {
                val path = data.path.orEmpty()
                if (path.startsWith("/auth/")) {
                    // Preserve query & fragment tokens so auth links verify natively inside the app.
                    DeepLinkBus.emit(data)
                } else {
                    val clean = path.removePrefix("/").ifBlank { "open" }
                    DeepLinkBus.emit(Uri.parse("vidyalayaa://open/$clean"))
                }
            }
        }
    }

    private fun handleNfcIntent(intent: Intent) {
        val action = intent.action ?: return
        if (action == NfcAdapter.ACTION_TAG_DISCOVERED ||
            action == NfcAdapter.ACTION_TECH_DISCOVERED ||
            action == NfcAdapter.ACTION_NDEF_DISCOVERED
        ) {
            val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
            }
            val id = intent.getByteArrayExtra(NfcAdapter.EXTRA_ID) ?: tag?.id
            if (id != null && id.isNotEmpty()) {
                val hexUid = id.joinToString("") { "%02X".format(it) }
                vibrateOnScan()
                NfcBus.emit(hexUid)
            }
        }
    }

    private fun vibrateOnScan() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(75, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(75, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(75)
                }
            }
        } catch (_: Exception) {}
    }

    private fun askNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) return
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
