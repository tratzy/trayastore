package com.zxtraa.store

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Message
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import org.json.JSONObject
import java.util.concurrent.Executor

class MainActivity : Activity() {

    private lateinit var web: WebView
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private val appHost: String? = Uri.parse(BuildConfig.APP_URL).host

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        setContentView(web)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true // sesi login Firebase disimpan di sini
            setSupportMultipleWindows(true)
            allowFileAccess = false
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)

        setUpGoogleLogin()

        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url
                if (!request.isForMainFrame || url.host == appHost) return false
                openExternal(url)
                return true
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) showOffline()
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            // Tombol upload gambar di halaman admin.
            override fun onShowFileChooser(
                view: WebView,
                callback: ValueCallback<Array<Uri>>,
                params: FileChooserParams,
            ): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                val intent = params.createIntent().apply {
                    if (params.mode == FileChooserParams.MODE_OPEN_MULTIPLE) {
                        putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                    }
                }
                return try {
                    @Suppress("DEPRECATION")
                    startActivityForResult(intent, FILE_REQUEST)
                    true
                } catch (e: ActivityNotFoundException) {
                    fileCallback = null
                    false
                }
            }

            // Link target="_blank" dan window.open.
            override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
                if (!isUserGesture) return false
                val popup = WebView(view.context)
                popup.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean {
                        val url = request.url
                        when {
                            // Google menolak login di dalam WebView.
                            url.path?.startsWith("/__/auth/") == true -> Toast.makeText(
                                this@MainActivity,
                                "Login Google gagal dimuat. Perbarui Android System WebView, atau pakai email.",
                                Toast.LENGTH_LONG,
                            ).show()
                            url.host == appHost -> web.loadUrl(url.toString())
                            else -> openExternal(url)
                        }
                        v.post { v.destroy() }
                        return true
                    }
                }
                (resultMsg.obj as WebView.WebViewTransport).webView = popup
                resultMsg.sendToTarget()
                return true
            }
        }

        web.setDownloadListener { url, _, _, _, _ -> openExternal(Uri.parse(url)) }

        if (savedInstanceState == null || web.restoreState(savedInstanceState) == null) {
            web.loadUrl(BuildConfig.APP_URL)
        }
    }

    /** Web meminta login lewat window.ZxtraaApp; hanya domain toko yang bisa memakainya. */
    private fun setUpGoogleLogin() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return
        val app = Uri.parse(BuildConfig.APP_URL)
        val origin = "${app.scheme}://${app.authority}"
        WebViewCompat.addWebMessageListener(web, "ZxtraaApp", setOf(origin)) { _, message, _, isMainFrame, reply ->
            if (isMainFrame && message.data == "google-sign-in") signInWithGoogle(reply)
        }
    }

    private fun signInWithGoogle(reply: JavaScriptReplyProxy) {
        fun send(key: String, value: String, code: String? = null) {
            reply.postMessage(JSONObject().put(key, value).putOpt("code", code).toString())
        }

        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
            send("error", "googleWebClientId belum diisi di gradle.properties.")
            return
        }

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build())
            .build()

        CredentialManager.create(this).getCredentialAsync(
            this,
            request,
            CancellationSignal(),
            mainExecutor(),
            object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
                override fun onResult(result: GetCredentialResponse) {
                    val credential = result.credential
                    if (credential is CustomCredential &&
                        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                    ) {
                        send("idToken", GoogleIdTokenCredential.createFrom(credential.data).idToken)
                    } else {
                        send("error", "Akun Google tidak dikenali.")
                    }
                }

                override fun onError(e: GetCredentialException) {
                    if (e is GetCredentialCancellationException) {
                        send("error", "Login Google dibatalkan.", "auth/popup-closed-by-user")
                    } else {
                        send("error", "Login Google gagal: ${e.message}")
                    }
                }
            },
        )
    }

    private fun mainExecutor() = Executor { command -> runOnUiThread(command) }

    /** WhatsApp, gambar QRIS, dan link luar dibuka di aplikasi lain. */
    private fun openExternal(url: Uri) {
        if (url.scheme !in listOf("https", "http", "mailto", "tel", "whatsapp", "tg")) return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Tidak ada aplikasi untuk membuka link ini.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showOffline() {
        val html = """
            <meta name="viewport" content="width=device-width,initial-scale=1">
            <body style="font-family:sans-serif;text-align:center;padding:96px 24px">
            <h3>Tidak bisa terhubung</h3><p>Periksa koneksi internetmu.</p>
            <a href="${BuildConfig.APP_URL}">Coba lagi</a></body>
        """.trimIndent()
        web.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != FILE_REQUEST) return
        val clip = data?.clipData
        val uris = when {
            resultCode != RESULT_OK -> null
            clip != null -> Array(clip.itemCount) { clip.getItemAt(it).uri }
            else -> data?.data?.let { arrayOf(it) }
        }
        fileCallback?.onReceiveValue(uris)
        fileCallback = null
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    override fun onPause() {
        super.onPause()
        CookieManager.getInstance().flush()
    }

    private companion object {
        const val FILE_REQUEST = 1001
    }
}
