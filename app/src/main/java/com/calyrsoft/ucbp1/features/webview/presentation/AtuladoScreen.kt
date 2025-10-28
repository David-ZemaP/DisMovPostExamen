package com.calyrsoft.ucbp1.features.webview.presentation

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper.*
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AtuladoScreen(url: String,
                  postData: String?,
                  shouldStopBrowsing: (String?) -> Boolean,
                  modifier: Modifier){

    val webView = remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var navigateBack by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var onTimeout by remember { mutableStateOf(false) }

    val handler = remember { Handler(getMainLooper()) }
    val timeoutRunnable = remember { mutableStateOf<Runnable?>(null) }


    DisposableEffect(Unit) {
        onDispose {
            timeoutRunnable.value?.let { handler.removeCallbacks(it) }
        }
    }

    BackHandler(enabled = true) {

    }
    LaunchedEffect(navigateBack) {
        if (navigateBack) {
            val currentWebView = webView.value

            if (currentWebView != null && currentWebView.canGoBack()) {
                currentWebView.goBack()
            }
        }
        navigateBack = false
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text("Onboarding")
                },
                navigationIcon = {
                    if(canGoBack) {
                        IconButton(
                            onClick = {
                                navigateBack = true
                            }
                        ) {
                            Text("Back")
                        }
                    }
                }
            )
        },

        content = { paddingValues ->

            Box(modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)) {

                AndroidView(
                    modifier = modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            )

                            settings.apply {
                                loadWithOverviewMode = true
                                isFocusable = true
                                isFocusableInTouchMode = true
                                useWideViewPort = true
                                javaScriptEnabled = true
                                cacheMode = WebSettings.LOAD_NO_CACHE
                            }

                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                    isLoading = true
                                    onTimeout = false
                                    timeoutRunnable.value?.let { handler.removeCallbacks(it) }
                                    val runnable = Runnable {
                                        if (isLoading) {
                                            view.stopLoading()
                                            onTimeout = true
                                            isLoading = false
                                        }
                                    }
                                    timeoutRunnable.value = runnable
                                    handler.postDelayed(runnable, 2000L) // 5-second timeout
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?,
                                ) {
                                    super.onReceivedError(view, request, error)
                                    timeoutRunnable.value?.let { handler.removeCallbacks(it) }
                                    isLoading = false
                                    println("onReceivedError: ${error?.description}")
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    timeoutRunnable.value?.let { handler.removeCallbacks(it) }
                                    canGoBack = view?.canGoBack() == true
                                    isLoading = false
                                    println("onPageFinished: $url")
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    return if (shouldStopBrowsing(request?.url.toString())) true
                                    else super.shouldOverrideUrlLoading(view, request)
                                }

                                override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                    super.doUpdateVisitedHistory(view, url, isReload)
                                    canGoBack = view?.canGoBack() == true
                                }
                            }

                            if (postData != null) {
                                postUrl(url, postData.toByteArray(StandardCharsets.UTF_8))
                            } else {
                                loadUrl(url)
                            }
                            webView.value = this
                        }
                    },
                )

                if (isLoading && !onTimeout) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                if(onTimeout) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("La página tardó demasiado en cargar.")
                            Button(onClick = {
                                onTimeout = false
                                isLoading = true
                                webView.value?.reload()
                            }) {
                                Text("Reintentar")
                            }
                        }
                    }
                }
            }
        }
    )
}
