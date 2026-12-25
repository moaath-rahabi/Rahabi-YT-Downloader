package com.rahabi.ytdownloader.ui

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rahabi.ytdownloader.engine.CookieStore
import com.rahabi.ytdownloader.model.SocialAccountPlatform
import com.rahabi.ytdownloader.ui.components.CircularIconAction
import com.rahabi.ytdownloader.ui.components.EmeraldGradientButton
import com.rahabi.ytdownloader.ui.components.EmeraldProgressBar
import com.rahabi.ytdownloader.ui.theme.rahabiColors
import kotlinx.coroutines.delay

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SocialLoginScreen(
    platform: SocialAccountPlatform,
    strings: AppStrings,
    horizontalPad: Dp,
    onSaveSession: (userAgent: String?) -> Boolean,
    onBack: () -> Unit
) {
    val colors = MaterialTheme.rahabiColors
    var pageProgress by remember { mutableIntStateOf(10) }
    var hasDetectedSession by remember { mutableStateOf(false) }
    var saveAttemptFailed by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun refreshSessionCheck() {
        runCatching { CookieManager.getInstance().flush() }
        val cookies = CookieStore.harvestCookiesFromWebView(platform)
        hasDetectedSession = CookieStore.hasAuthCookies(platform, cookies)
        if (hasDetectedSession) {
            saveAttemptFailed = false
        }
    }

    BackHandler(enabled = true) {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onBack()
        }
    }

    LaunchedEffect(platform) {
        while (true) {
            delay(1500L)
            refreshSessionCheck()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.stopLoading()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = horizontalPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularIconAction(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = colors.textPrimary,
                containerColor = colors.elevatedSurface,
                borderColor = colors.cardBorder,
                size = 36.dp,
                iconSize = 18.dp,
                onClick = onBack
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = platform.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.loginScreenSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.emerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CircularIconAction(
                icon = Icons.Default.Refresh,
                contentDescription = strings.refreshPage,
                tint = colors.textPrimary,
                containerColor = colors.elevatedSurface,
                borderColor = colors.cardBorder,
                size = 36.dp,
                iconSize = 18.dp,
                onClick = { webViewRef?.reload() }
            )
        }

        // On-device Privacy Strip
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad, vertical = 4.dp),
            shape = RoundedCornerShape(10.dp),
            color = colors.emeraldTint,
            border = BorderStroke(1.dp, colors.emeraldBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = colors.emerald,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = strings.loginPrivacyNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (pageProgress in 1..99) {
            EmeraldProgressBar(
                progress = pageProgress / 100f,
                height = 3.dp,
                modifier = Modifier.padding(top = 4.dp)
            )
        } else {
            HorizontalDivider(color = colors.cardBorder, modifier = Modifier.padding(top = 4.dp))
        }

        // Embedded WebView
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.setSupportZoom(true)
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.userAgentString =
                            CookieStore.sanitizeWebViewUserAgent(settings.userAgentString)

                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                pageProgress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                refreshSessionCheck()
                            }

                            override fun doUpdateVisitedHistory(
                                view: WebView?,
                                url: String?,
                                isReload: Boolean
                            ) {
                                super.doUpdateVisitedHistory(view, url, isReload)
                                refreshSessionCheck()
                            }
                        }
                        loadUrl(platform.loginUrl)
                        webViewRef = this
                    }
                }
            )
        }

        // Bottom Save Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = horizontalPad, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasDetectedSession) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = colors.emerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = if (hasDetectedSession) strings.loginSessionDetected else strings.loginWaitingHint,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (hasDetectedSession) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 12.sp
                        ),
                        color = if (hasDetectedSession) colors.emerald else colors.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                AnimatedVisibility(visible = saveAttemptFailed) {
                    Text(
                        text = strings.accountNoCookiesFound,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.destructive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                    )
                }

                EmeraldGradientButton(
                    text = strings.saveConnection,
                    icon = if (hasDetectedSession) Icons.Default.CheckCircle else Icons.Default.Lock,
                    minHeight = 48.dp,
                    onClick = {
                        val saved = onSaveSession(webViewRef?.settings?.userAgentString)
                        if (saved) {
                            onBack()
                        } else {
                            saveAttemptFailed = true
                        }
                    },
                    modifier = Modifier.widthIn(max = 640.dp)
                )
            }
        }
    }
}
