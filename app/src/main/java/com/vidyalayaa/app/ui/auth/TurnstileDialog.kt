package com.vidyalayaa.app.ui.auth

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vidyalayaa.app.BuildConfig
import com.vidyalayaa.app.ui.theme.brand

class TurnstileBridge(
    private val onReady: () -> Unit = {},
    private val onTokenReceived: (String) -> Unit,
    private val onExpired: () -> Unit = {},
    private val onError: (String) -> Unit,
) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onCaptchaReady() {
        main.post { onReady() }
    }

    @JavascriptInterface
    fun onCaptchaSuccess(token: String) {
        main.post { onTokenReceived(token) }
    }

    @JavascriptInterface
    fun onCaptchaExpired() {
        main.post { onExpired() }
    }

    @JavascriptInterface
    fun onCaptchaError(message: String) {
        main.post {
            onError(message.ifBlank { "Security check unavailable." })
        }
    }
}

private fun buildTurnstileHtml(siteKey: String, theme: String, bgHex: String): String = """
    <!DOCTYPE html>
    <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
      <script src="https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit" async defer></script>
      <style>
        * { box-sizing: border-box; }
        html, body {
          margin: 0;
          padding: 0;
          width: 100%;
          min-height: 70px;
          display: flex;
          align-items: center;
          justify-content: center;
          background-color: $bgHex;
          overflow: hidden;
        }
        #cf-turnstile {
          width: 100%;
          display: flex;
          justify-content: center;
        }
      </style>
    </head>
    <body>
      <div id="cf-turnstile"></div>
      <script>
        var retries = 0;
        function initTurnstile() {
          if (window.turnstile) {
            try {
              window.turnstile.render('#cf-turnstile', {
                sitekey: '$siteKey',
                theme: '$theme',
                appearance: 'always',
                size: 'flexible',
                callback: function(token) {
                  if (window.AndroidBridge) window.AndroidBridge.onCaptchaSuccess(token);
                },
                'expired-callback': function() {
                  if (window.AndroidBridge) window.AndroidBridge.onCaptchaExpired();
                },
                'error-callback': function(code) {
                  if (window.AndroidBridge) {
                    var suffix = (code !== undefined && code !== null && String(code) !== '') ? ' (code ' + code + ')' : '';
                    window.AndroidBridge.onCaptchaError('Security check unavailable' + suffix + '.');
                  }
                },
                'timeout-callback': function() {
                  if (window.AndroidBridge) {
                    window.AndroidBridge.onCaptchaError('Security check timed out.');
                  }
                }
              });
              if (window.AndroidBridge) window.AndroidBridge.onCaptchaReady();
            } catch (e) {
              if (window.AndroidBridge) window.AndroidBridge.onCaptchaError('Security check unavailable.');
            }
          } else if (retries < 75) {
            retries += 1;
            setTimeout(initTurnstile, 200);
          } else {
            if (window.AndroidBridge) window.AndroidBridge.onCaptchaError('Security check could not load.');
          }
        }
        initTurnstile();
      </script>
    </body>
    </html>
""".trimIndent()

/**
 * Inline Cloudflare Turnstile challenge matching D:\AI\vidyalayaa\apps\web\src\features\auth\AuthChallenge.tsx.
 * Runs completely inside the app without opening any external browser or website.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InlineTurnstileChallenge(
    challengeKey: Int,
    onToken: (String?) -> Unit,
    modifier: Modifier = Modifier,
    siteKey: String = BuildConfig.TURNSTILE_SITE_KEY,
    baseUrl: String = BuildConfig.WEB_URL,
    compact: Boolean = false,
) {
    val cleanSiteKey = siteKey.trim()
    if (cleanSiteKey.isEmpty()) return

    val palette = MaterialTheme.brand
    val themeName = if (palette.isDark) "dark" else "light"
    val bgHex = remember(palette.surface) {
        String.format("#%06X", 0xFFFFFF and palette.surface.toArgb())
    }
    var attempt by remember(challengeKey) { mutableIntStateOf(0) }
    var loading by remember(challengeKey, attempt) { mutableStateOf(true) }
    var failed by remember(challengeKey, attempt) { mutableStateOf<String?>(null) }

    val originBase = remember(baseUrl) { baseUrl.trim().trimEnd('/') + "/" }
    val htmlContent = remember(cleanSiteKey, themeName, bgHex) {
        buildTurnstileHtml(cleanSiteKey, themeName, bgHex)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        key(challengeKey, attempt, themeName) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.line),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val boxHeight = if (compact) 68.dp else 74.dp
                val webHeight = if (compact) 66.dp else 72.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(boxHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(webHeight),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                setBackgroundColor(palette.surface.toArgb())
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.databaseEnabled = true
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                settings.userAgentString = settings.userAgentString
                                    .replace("; wv)", ")")
                                    .replace(" wv)", ")")
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                webChromeClient = WebChromeClient()
                                addJavascriptInterface(
                                    TurnstileBridge(
                                        onReady = { loading = false },
                                        onTokenReceived = { token ->
                                            loading = false
                                            failed = null
                                            onToken(token)
                                        },
                                        onExpired = {
                                            onToken(null)
                                            attempt += 1
                                        },
                                        onError = { msg ->
                                            loading = false
                                            failed = msg
                                            onToken(null)
                                        },
                                    ),
                                    "AndroidBridge",
                                )
                                webViewClient = object : WebViewClient() {
                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?,
                                    ) {
                                        if (request?.isForMainFrame == false) return
                                        loading = false
                                        failed = "Security check unavailable."
                                        onToken(null)
                                    }
                                }
                                loadDataWithBaseURL(originBase, htmlContent, "text/html", "UTF-8", null)
                            }
                        },
                    )

                    if (loading && failed == null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.surface.copy(alpha = 0.92f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = palette.accentInk,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Preparing security check…",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                            )
                        }
                    }
                }
            }
        }

        if (failed != null) {
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = failed!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dangerInk,
                )
                TextButton(
                    onClick = {
                        onToken(null)
                        attempt += 1
                    },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Retry security check", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/**
 * Modal fallback if Supabase explicitly asks for a fresh Turnstile token mid-flight.
 * Stays 100% inside the app with zero external browser redirect.
 */
@Composable
fun TurnstileDialog(
    siteKey: String,
    baseUrl: String,
    subtitle: String = "Complete the security check below to continue inside Vidyalayaa.",
    onSuccess: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MaterialTheme.brand
    var keyNonce by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(20.dp)),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.line),
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = palette.accentInk,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Security Verification",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                    textAlign = TextAlign.Start,
                )
                Spacer(Modifier.height(14.dp))

                InlineTurnstileChallenge(
                    challengeKey = keyNonce,
                    siteKey = siteKey,
                    baseUrl = baseUrl,
                    onToken = { token ->
                        if (!token.isNullOrBlank()) {
                            onSuccess(token)
                        }
                    },
                )

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { keyNonce += 1 }) {
                        Text("Reload check")
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}
