package com.eratraveller.csmanager
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar

class MainActivity : Activity() {

    // ============================================================
    // REQUIRED: paste your deployed Google Apps Script Web App URL
    // here. In the Apps Script editor: Deploy -> Manage deployments
    // -> copy the URL that ends in /exec.
    //
    // Deployment must be set to "Execute as: Me" and
    // "Who has access: Anyone" so the app loads straight to your
    // own login screen without a Google account prompt.
    // ============================================================
    https://script.google.com/macros/s/AKfycbwuCLLGRTf2AlbLXinc-aOZKTs9Sc_t_5B4XpbdLKcPUBswkmAjYYHPjHZHKLGp_8s09w/exec

    // Domains the app is allowed to navigate within the WebView itself.
    // Anything else (maps links, tel:, mailto:, external sites) opens
    // in the phone's own apps instead of hijacking this WebView.
    private val allowedHosts = listOf(
        "script.google.com",
        "script.googleusercontent.com",
        "accounts.google.com"
    )

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var errorView: View

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)
        errorView = findViewById(R.id.errorView)

        configureWebView()

        findViewById<Button>(R.id.retryButton).setOnClickListener {
            webView.loadUrl(appUrl)
        }

        webView.loadUrl(appUrl)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT

        // Make the page render at the phone's actual width instead of a
        // shrunken "desktop" view, and respect the page's own
        // <meta name="viewport"> sizing.
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true

        // Keep pinch-zoom available for accessibility, but hide the
        // on-screen +/- zoom buttons since the page is already responsive.
        settings.setSupportZoom(true)
        settings.builtInZoomControls = true
        settings.displayZoomControls = false

        // Ignore the phone's system font-size setting so layout stays
        // consistent with what the responsive CSS expects.
        settings.textZoom = 100

        settings.allowFileAccess = false
        settings.allowContentAccess = false

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val uri = request.url
                val host = uri.host ?: ""

                val isAllowed = allowedHosts.any { host == it || host.endsWith(".$it") }
                if (isAllowed) return false // let the WebView load it normally

                // Anything else (Google Maps links, tel:, mailto:, external
                // sites) hands off to the phone's own app for that link.
                return try {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                    true
                } catch (e: Exception) {
                    false
                }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                progressBar.visibility = View.VISIBLE
                errorView.visibility = View.GONE
                webView.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                progressBar.visibility = View.GONE
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    progressBar.visibility = View.GONE
                    webView.visibility = View.GONE
                    errorView.visibility = View.VISIBLE
                }
            }
        }

        // Without this, window.alert() / confirm() / prompt() in your app's
        // JavaScript do nothing visible at all in a WebView — this is what
        // makes delete confirmations and error messages actually appear.
        webView.webChromeClient = object : WebChromeClient() {
            override fun onJsAlert(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?
            ): Boolean {
                AlertDialog.Builder(this@MainActivity)
                    .setMessage(message)
                    .setPositiveButton("OK") { _, _ -> result?.confirm() }
                    .setOnCancelListener { result?.cancel() }
                    .setCancelable(false)
                    .show()
                return true
            }

            override fun onJsConfirm(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?
            ): Boolean {
                AlertDialog.Builder(this@MainActivity)
                    .setMessage(message)
                    .setPositiveButton("OK") { _, _ -> result?.confirm() }
                    .setNegativeButton("Cancel") { _, _ -> result?.cancel() }
                    .setOnCancelListener { result?.cancel() }
                    .setCancelable(false)
                    .show()
                return true
            }

            override fun onJsPrompt(
                view: WebView?,
                url: String?,
                message: String?,
                defaultValue: String?,
                result: JsPromptResult?
            ): Boolean {
                val input = EditText(this@MainActivity)
                input.setText(defaultValue)
                AlertDialog.Builder(this@MainActivity)
                    .setMessage(message)
                    .setView(input)
                    .setPositiveButton("OK") { _, _ ->
                        result?.confirm(input.text.toString())
                    }
                    .setNegativeButton("Cancel") { _, _ -> result?.cancel() }
                    .setOnCancelListener { result?.cancel() }
                    .setCancelable(false)
                    .show()
                return true
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView.canGoBack()) {
            webView.goBack()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
