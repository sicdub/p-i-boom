package com.sicdub.piboom.web

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface

/**
 * Passive bridge invoked ONLY when the user submits a native login form on ponyisland.net,
 * letting the app offer to save their username & password into the encrypted vault.
 */
class PiLoginCaptureBridge(
    private val onCredentialsSubmitted: (username: String, password: String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onLoginSubmit(username: String?, password: String?) {
        val u = username?.trim().orEmpty()
        val p = password.orEmpty()
        if (u.isBlank() || p.isBlank()) return
        mainHandler.post {
            onCredentialsSubmitted(u, p)
        }
    }

    companion object {
        const val JS_NAME = "PiBoomAuth"

        const val INSTALL_LOGIN_CAPTURE_JS: String = """
            (function() {
              if (window.__piBoomAuthInstalled) return;
              window.__piBoomAuthInstalled = true;
              function captureFromForm(form) {
                if (!form || !window.PiBoomAuth) return;
                var passEl = form.querySelector('input[type="password"]');
                if (!passEl || !passEl.value) return;
                var userEl = form.querySelector('input[name*="user" i], input[name*="login" i], input[name*="name" i], input[id*="user" i], input[type="email"], input[type="text"]');
                if (!userEl || !userEl.value) return;
                window.PiBoomAuth.onLoginSubmit(userEl.value, passEl.value);
              }
              document.addEventListener('submit', function(ev) {
                captureFromForm(ev.target);
              }, true);
              document.addEventListener('click', function(ev) {
                var btn = ev.target && ev.target.closest ? ev.target.closest('button, input[type="submit"]') : null;
                if (!btn) return;
                var form = btn.form || (btn.closest ? btn.closest('form') : null);
                if (form) {
                  captureFromForm(form);
                } else {
                  var passEl = document.querySelector('input[type="password"]');
                  if (passEl && passEl.value) {
                    var userEl = document.querySelector('input[name*="user" i], input[name*="login" i], input[type="text"], input[type="email"]');
                    if (userEl && userEl.value && window.PiBoomAuth) {
                      window.PiBoomAuth.onLoginSubmit(userEl.value, passEl.value);
                    }
                  }
                }
              }, true);
            })();
        """
    }
}

/**
 * Passive touch-start bridge for speculative static asset preloading into L1 RAM cache.
 */
class PiPreloadBridge(
    private val isPrefetchEnabled: () -> Boolean,
    private val currentUrlProvider: () -> String,
    private val assetCache: PiAssetCache
) {
    @JavascriptInterface
    fun onTouchAsset(url: String?) {
        if (!isPrefetchEnabled() || url.isNullOrBlank()) return
        assetCache.prefetchImageImmediately(url, currentUrlProvider())
    }

    companion object {
        const val JS_NAME = "PiBoomPreload"
    }
}
