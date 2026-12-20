package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.BrowserSessionState
import com.example.model.ClaimStatus
import com.example.model.StoreType
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedDomainBadge
import com.example.ui.util.StoreUsernameDetector

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ClaimBrowserScreen(
    session: BrowserSessionState,
    onClose: () -> Unit,
    onMarkClaimed: () -> Unit,
    onSkip: () -> Unit,
    onMarkExpired: () -> Unit = {},
    onNextInQueue: () -> Unit,
    onFeedback: (String) -> Unit,
    onSyncOwnedTitles: (List<String>, StoreType) -> Unit = { _, _ -> },
    onUsernameDetected: (StoreType, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember(session.targetUrl) { mutableStateOf(session.targetUrl) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }

    val currentHost = remember(currentUrl) {
        runCatching { Uri.parse(currentUrl).host.orEmpty() }.getOrDefault("")
    }
    val isTrustedDomain = remember(currentHost) {
        isTrustedStoreHost(currentHost)
    }

    // Intercept system back button: navigate WebView history first, then close browser
    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onClose()
        }
    }

    // Load new URL cleanly when queue advances
    LaunchedEffect(session.targetUrl) {
        if (session.targetUrl.startsWith("https://")) {
            webViewRef?.loadUrl(session.targetUrl)
            currentUrl = session.targetUrl
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { CookieManager.getInstance().flush() }
            webViewRef?.stopLoading()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("claim_browser_screen")
    ) {
        // Secure browser top header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("browser_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close claim browser",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = session.displayTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (session.isQueueMode) {
                                StatusPill(
                                    label = "${session.queueIndex + 1}/${session.queue.size}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    container = MaterialTheme.colorScheme.primaryContainer
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        VerifiedDomainBadge(domain = currentHost, isTrusted = isTrustedDomain)
                    }

                    IconButton(
                        onClick = { webViewRef?.reload() },
                        modifier = Modifier.testTag("browser_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reload page",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            val target = currentUrl.ifBlank { session.targetUrl }
                            if (target.startsWith("https://")) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                                }.onFailure {
                                    onFeedback("No external browser available")
                                }
                            }
                        },
                        modifier = Modifier.testTag("browser_external_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open in external browser",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isLoading && loadProgress < 100) {
                    LinearProgressIndicator(
                        progress = { (loadProgress / 100f).coerceIn(0f, 1f) },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                    )
                }
            }
        }

        // Embedded HTTPS-only WebView
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = false
                        allowFileAccess = false
                        allowContentAccess = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        @Suppress("DEPRECATION")
                        allowFileAccessFromFileURLs = false
                        @Suppress("DEPRECATION")
                        allowUniversalAccessFromFileURLs = false
                        setSupportMultipleWindows(false)
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        builtInZoomControls = true
                        displayZoomControls = false
                    }

                    val webViewInstance = this
                    CookieManager.getInstance().apply {
                        setAcceptCookie(true)
                        setAcceptThirdPartyCookies(webViewInstance, true)
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val uri = request?.url ?: return true
                            return !uri.scheme.equals("https", ignoreCase = true)
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            isLoading = true
                            if (!url.isNullOrBlank()) currentUrl = url
                            canGoBack = view?.canGoBack() == true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                            loadProgress = 100
                            if (!url.isNullOrBlank()) currentUrl = url
                            canGoBack = view?.canGoBack() == true
                            CookieManager.getInstance().flush()
                            if (view != null && !url.isNullOrBlank()) {
                                val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
                                val store = StoreUsernameDetector.detectAccountStore(host)
                                if (store != null) {
                                    val js = StoreUsernameDetector.buildUsernameExtractorJs(store)
                                    if (js.isNotBlank()) {
                                        view.evaluateJavascript(js) { raw ->
                                            val found = StoreUsernameDetector.decodeJsStringResult(raw)
                                            if (found != null) {
                                                onUsernameDetected(store, found)
                                            } else {
                                                // Retry once after SPA header hydration
                                                view.postDelayed({
                                                    if (webViewRef === view) {
                                                        view.evaluateJavascript(js) { retryRaw ->
                                                            val retryFound = StoreUsernameDetector.decodeJsStringResult(retryRaw)
                                                            if (retryFound != null) {
                                                                onUsernameDetected(store, retryFound)
                                                            }
                                                        }
                                                    }
                                                }, 1500L)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        override fun onReceivedSslError(
                            view: WebView?,
                            handler: SslErrorHandler?,
                            error: SslError?
                        ) {
                            // Strictly refuse untrusted SSL certificates
                            handler?.cancel()
                            onFeedback("Blocked insecure SSL connection")
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            loadProgress = newProgress
                            isLoading = newProgress < 100
                        }
                    }

                    if (session.targetUrl.startsWith("https://")) {
                        loadUrl(session.targetUrl)
                    }
                    webViewRef = this
                }
            }
        )

        // Bottom Claim Action Control Bar (only when viewing a specific offer)
        if (session.activeOffer != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (session.isQueueMode) {
                            "Complete the $0.00 claim above, then tap Mark Claimed to advance."
                        } else {
                            "Complete checkout in your logged-in session, then mark it claimed."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onMarkExpired,
                            modifier = Modifier
                                .widthIn(min = 48.dp)
                                .height(48.dp)
                                .testTag("browser_expired_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                            contentPadding = PaddingValues(horizontal = if (session.isQueueMode) 10.dp else 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EventBusy,
                                contentDescription = "Mark offer expired and remove",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            if (!session.isQueueMode) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Expired", color = MaterialTheme.colorScheme.error, maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = onSkip,
                            modifier = Modifier
                                .widthIn(min = 48.dp)
                                .height(48.dp)
                                .testTag("browser_skip_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Skip offer",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Button(
                            onClick = onMarkClaimed,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("browser_mark_claimed_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (session.isQueueMode && session.queueIndex < session.queue.lastIndex) {
                                    "Claimed • Next"
                                } else {
                                    "Mark Claimed"
                                },
                                maxLines = 1
                            )
                        }

                        if (session.isQueueMode && session.queueIndex < session.queue.lastIndex) {
                            OutlinedButton(
                                onClick = onNextInQueue,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("browser_next_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Next game in queue",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val syncableStore = detectLibrarySyncStore(currentHost)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (syncableStore != null) {
                        OutlinedButton(
                            onClick = {
                                val wv = webViewRef
                                if (wv == null) {
                                    onFeedback("Page is still loading")
                                } else {
                                    wv.evaluateJavascript(buildOwnedTitlesJs(syncableStore)) { rawResult ->
                                        val parsed = parseJsStringArrayResult(rawResult)
                                        onSyncOwnedTitles(parsed, syncableStore)
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("browser_sync_owned_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sync Owned Games",
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    } else {
                        Text(
                            text = "Session saved privately on this device",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = onClose,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("browser_done_signin_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

private fun isTrustedStoreHost(host: String): Boolean {
    if (host.isBlank()) return false
    val normalized = host.lowercase()
    return StoreType.allTrustedDomains().any { trusted ->
        normalized == trusted || normalized.endsWith(".$trusted")
    }
}

private fun detectLibrarySyncStore(host: String): StoreType? {
    val norm = host.lowercase()
    return when {
        norm == "epicgames.com" || norm.endsWith(".epicgames.com") -> StoreType.EPIC
        norm == "gog.com" || norm.endsWith(".gog.com") -> StoreType.GOG
        else -> null
    }
}

private fun buildOwnedTitlesJs(store: StoreType): String {
    return when (store) {
        StoreType.EPIC -> """
            (function() {
              try {
                var out = new Set();
                var nodes = document.querySelectorAll('table td, [data-testid*="title"], [class*="description"], [class*="product"], h2, h3, a[href*="/p/"]');
                nodes.forEach(function(el) {
                  var t = (el.innerText || el.textContent || '').trim();
                  if (t.length >= 2 && t.length <= 120 && !/^(\$|\d|USD|EUR|GBP|Free|Purchase|Completed|Order|Date|Price|Status)/i.test(t) && t.indexOf('\n') === -1) {
                    out.add(t);
                  }
                });
                return JSON.stringify(Array.from(out).slice(0, 400));
              } catch (e) { return "[]"; }
            })();
        """.trimIndent()
        StoreType.GOG -> """
            (function() {
              try {
                var out = new Set();
                var nodes = document.querySelectorAll('.product-title__text, [class*="product-title"], [selenium-id="productTitle"], a[href*="/game/"] span, h3');
                nodes.forEach(function(el) {
                  var t = (el.innerText || el.textContent || '').trim();
                  if (t.length >= 2 && t.length <= 120 && t.indexOf('\n') === -1) {
                    out.add(t);
                  }
                });
                return JSON.stringify(Array.from(out).slice(0, 400));
              } catch (e) { return "[]"; }
            })();
        """.trimIndent()
        else -> "[]"
    }
}

private fun parseJsStringArrayResult(rawResult: String?): List<String> {
    if (rawResult.isNullOrBlank() || rawResult == "null") return emptyList()
    return runCatching {
        val unquoted = org.json.JSONTokener(rawResult).nextValue()?.toString() ?: return emptyList()
        val array = org.json.JSONArray(unquoted)
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optString(i).trim()
                if (item.length in 2..120) add(item)
            }
        }
    }.getOrDefault(emptyList())
}
