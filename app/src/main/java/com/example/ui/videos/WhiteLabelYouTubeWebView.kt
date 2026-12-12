package com.example.ui.videos

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Immutable
import org.json.JSONObject

/**
 * Playback speed options supported by the YouTube IFrame API.
 */
enum class SpeedOption(
    val label: String,
    val rate: Float,
) {
    NORMAL("1x", 1.0f),
    FAST_1_25("1.25x", 1.25f),
    FAST_1_5("1.5x", 1.5f),
    DOUBLE("2x", 2.0f),
}

/**
 * Video quality presets mapped to YouTube IFrame quality level identifiers.
 */
enum class VideoQualityOption(
    val code: String,
    val label: String,
    val shortBadge: String,
) {
    AUTO("default", "Auto", "Auto"),
    HD_1080("hd1080", "1080p HD", "1080p"),
    HD_720("hd720", "720p HD", "720p"),
    SD_480("large", "480p", "480p"),
    SD_360("medium", "360p", "360p"),
    LOW_240("small", "240p", "240p");

    companion object {
        fun fromCode(code: String): VideoQualityOption? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

/**
 * Player state constants mirroring YouTube IFrame Player API (`YT.PlayerState`).
 */
object WhiteLabelPlayerState {
    const val UNSTARTED = -1
    const val ENDED = 0
    const val PLAYING = 1
    const val PAUSED = 2
    const val BUFFERING = 3
    const val CUED = 5
}

/**
 * Imperative controller for driving the white-label YouTube IFrame WebView from Compose.
 */
class WhiteLabelPlayerController(
    private val webView: WebView,
) {
    private fun runJs(script: String) {
        webView.post {
            runCatching { webView.evaluateJavascript(script, null) }
        }
    }

    fun loadVideo(videoId: String) {
        val safeId = JSONObject.quote(videoId)
        runJs("window.gpPlayer && window.gpPlayer.load($safeId);")
    }

    fun play() {
        runJs("window.gpPlayer && window.gpPlayer.play();")
    }

    fun pause() {
        runJs("window.gpPlayer && window.gpPlayer.pause();")
    }

    fun seekTo(seconds: Float) {
        runJs("window.gpPlayer && window.gpPlayer.seek(${seconds.coerceAtLeast(0f)});")
    }

    fun setPlaybackRate(rate: Float) {
        runJs("window.gpPlayer && window.gpPlayer.setSpeed($rate);")
    }

    fun setQuality(quality: VideoQualityOption) {
        val safeCode = JSONObject.quote(quality.code)
        runJs("window.gpPlayer && window.gpPlayer.setQuality($safeCode);")
    }
}

@Immutable
data class WhiteLabelPlayerCallbacks(
    val onReady: () -> Unit,
    val onStateChange: (Int) -> Unit,
    val onProgress: (currentSeconds: Float, durationSeconds: Float) -> Unit,
    val onAvailableQualities: (List<VideoQualityOption>) -> Unit,
    val onActiveQualityChanged: (VideoQualityOption) -> Unit,
    val onError: (Int) -> Unit,
)

/**
 * Main-thread-safe JS-to-Kotlin bridge invoked by the embedded IFrame player script.
 */
internal class WhiteLabelPlayerJsBridge(
    private val callbacksProvider: () -> WhiteLabelPlayerCallbacks,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onReady() {
        mainHandler.post { callbacksProvider().onReady() }
    }

    @JavascriptInterface
    fun onStateChange(state: Int) {
        mainHandler.post { callbacksProvider().onStateChange(state) }
    }

    @JavascriptInterface
    fun onProgress(currentSec: Float, durationSec: Float) {
        mainHandler.post { callbacksProvider().onProgress(currentSec, durationSec) }
    }

    @JavascriptInterface
    fun onAvailableQualities(csv: String) {
        val parsed = csv.split(",")
            .mapNotNull { VideoQualityOption.fromCode(it.trim()) }
            .distinct()
        val finalOptions = if (parsed.isEmpty()) {
            VideoQualityOption.entries.toList()
        } else {
            listOf(VideoQualityOption.AUTO) + parsed.filter { it != VideoQualityOption.AUTO }
        }
        mainHandler.post { callbacksProvider().onAvailableQualities(finalOptions) }
    }

    @JavascriptInterface
    fun onQualityChange(code: String) {
        val mapped = VideoQualityOption.fromCode(code.trim()) ?: return
        mainHandler.post { callbacksProvider().onActiveQualityChanged(mapped) }
    }

    @JavascriptInterface
    fun onError(errorCode: Int) {
        mainHandler.post { callbacksProvider().onError(errorCode) }
    }
}

/**
 * Configures a hardened, white-label WebView hosting the YouTube IFrame Player API:
 * - Zero top title/channel bar, zero Share button, zero "More videos" shelf, zero YouTube watermark:
 *   The iframe is vertically overscanned (+300px height, -150px top) inside an exact 16:9
 *   `overflow: hidden` viewport so YouTube's letterboxed top/bottom chrome is pushed completely
 *   outside the visible frame without cropping a single pixel of the 16:9 lecture video.
 * - Zero auto-captions: `cc_load_policy: 0` + active `unloadModule('captions')` / `unloadModule('cc')`.
 * - Zero external redirects: `pointer-events: none` on the iframe + strict `shouldOverrideUrlLoading`.
 */
@SuppressLint("SetJavaScriptEnabled")
internal fun createWhiteLabelYouTubeWebView(
    context: android.content.Context,
    initialVideoId: String,
    originUrl: String,
    callbacksProvider: () -> WhiteLabelPlayerCallbacks,
): WebView {
    return WebView(context).apply {
        setBackgroundColor(AndroidColor.BLACK)
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        overScrollMode = WebView.OVER_SCROLL_NEVER

        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
        }

        addJavascriptInterface(
            WhiteLabelPlayerJsBridge(callbacksProvider),
            "AndroidPlayerBridge",
        )

        webChromeClient = WebChromeClient()

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                // Strictly block ALL navigation/redirect attempts to YouTube app or external browser
                return true
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame == true) {
                    callbacksProvider().onError(-100)
                }
            }
        }

        val html = buildWhiteLabelPlayerHtml(
            videoId = initialVideoId,
            originUrl = originUrl,
        )
        loadDataWithBaseURL(originUrl, html, "text/html", "utf-8", null)
    }
}

private fun buildWhiteLabelPlayerHtml(
    videoId: String,
    originUrl: String,
): String {
    val quotedId = JSONObject.quote(videoId)
    val quotedOrigin = JSONObject.quote(originUrl)
    return """
<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <style>
    html, body {
      margin: 0;
      padding: 0;
      width: 100%;
      height: 100%;
      background: #000000;
      overflow: hidden;
      -webkit-user-select: none;
      user-select: none;
    }
    /*
     * Strict 16:9 clipping box.
     * The inner iframe is +300px taller (-150px top), so YouTube vertically centers the 16:9
     * lecture video in the exact visible viewport while pushing:
     *   - Top channel avatar, video title & channel name
     *   - Bottom-left Share button
     *   - Bottom-right "More videos" card & YouTube logo
     * completely outside the clipped bounds (0% lecture video cropped).
     */
    #clip-root {
      position: fixed;
      inset: 0;
      width: 100%;
      height: 100%;
      overflow: hidden;
      background: #000000;
    }
    #overscan-wrap {
      position: absolute;
      left: 0;
      top: -150px;
      width: 100%;
      height: calc(100% + 300px);
      pointer-events: none;
    }
    #yt-player, #overscan-wrap iframe {
      width: 100% !important;
      height: 100% !important;
      border: 0 !important;
      pointer-events: none !important;
    }
  </style>
</head>
<body>
  <div id="clip-root">
    <div id="overscan-wrap">
      <div id="yt-player"></div>
    </div>
  </div>
  <script>
    (function() {
      var player = null;
      var ready = false;
      var pendingVideoId = $quotedId;
      var preferredQuality = 'default';
      var progressTimer = null;

      function disableCaptions() {
        try {
          if (!player) return;
          if (typeof player.unloadModule === 'function') {
            player.unloadModule('captions');
            player.unloadModule('cc');
          }
          if (typeof player.setOption === 'function') {
            player.setOption('captions', 'track', {});
            player.setOption('cc', 'track', {});
          }
        } catch (e) {}
      }

      function publishQualities() {
        try {
          if (!player || typeof player.getAvailableQualityLevels !== 'function') return;
          var levels = player.getAvailableQualityLevels() || [];
          if (levels.length > 0) {
            AndroidPlayerBridge.onAvailableQualities(levels.join(','));
          }
          if (typeof player.getPlaybackQuality === 'function') {
            var current = player.getPlaybackQuality();
            if (current) {
              AndroidPlayerBridge.onQualityChange(current);
            }
          }
        } catch (e) {}
      }

      function startProgressTicker() {
        if (progressTimer) clearInterval(progressTimer);
        progressTimer = setInterval(function() {
          try {
            if (!player || !ready) return;
            var cur = typeof player.getCurrentTime === 'function' ? player.getCurrentTime() : 0;
            var dur = typeof player.getDuration === 'function' ? player.getDuration() : 0;
            if (!isNaN(cur) && !isNaN(dur)) {
              AndroidPlayerBridge.onProgress(cur, dur);
            }
            disableCaptions();
          } catch (e) {}
        }, 450);
      }

      window.gpPlayer = {
        load: function(vid) {
          pendingVideoId = vid;
          if (!player || !ready) return;
          try {
            player.loadVideoById({ videoId: vid, startSeconds: 0 });
            disableCaptions();
          } catch (e) {}
        },
        play: function() {
          try { if (player && ready) { player.playVideo(); disableCaptions(); } } catch (e) {}
        },
        pause: function() {
          try { if (player && ready) { player.pauseVideo(); } } catch (e) {}
        },
        seek: function(sec) {
          try { if (player && ready) { player.seekTo(sec, true); } } catch (e) {}
        },
        setSpeed: function(rate) {
          try { if (player && ready) { player.setPlaybackRate(rate); } } catch (e) {}
        },
        setQuality: function(q) {
          preferredQuality = q || 'default';
          if (!player || !ready) return;
          try {
            if (preferredQuality === 'default') {
              if (typeof player.setPlaybackQuality === 'function') {
                player.setPlaybackQuality('default');
              }
              if (typeof player.setPlaybackQualityRange === 'function') {
                player.setPlaybackQualityRange('small', 'hd1080');
              }
            } else {
              if (typeof player.setPlaybackQuality === 'function') {
                player.setPlaybackQuality(preferredQuality);
              }
              if (typeof player.setPlaybackQualityRange === 'function') {
                player.setPlaybackQualityRange(preferredQuality, preferredQuality);
              }
              var cur = typeof player.getCurrentTime === 'function' ? player.getCurrentTime() : 0;
              if (cur > 0.5 && typeof player.seekTo === 'function') {
                player.seekTo(cur, true);
              }
            }
            publishQualities();
          } catch (e) {}
        }
      };

      window.onYouTubeIframeAPIReady = function() {
        player = new YT.Player('yt-player', {
          width: '100%',
          height: '100%',
          videoId: pendingVideoId,
          playerVars: {
            autoplay: 1,
            controls: 0,
            rel: 0,
            fs: 0,
            disablekb: 1,
            iv_load_policy: 3,
            cc_load_policy: 0,
            modestbranding: 1,
            playsinline: 1,
            enablejsapi: 1,
            origin: $quotedOrigin
          },
          events: {
            onReady: function(event) {
              ready = true;
              disableCaptions();
              startProgressTicker();
              AndroidPlayerBridge.onReady();
              try {
                event.target.playVideo();
              } catch (e) {}
              publishQualities();
            },
            onApiChange: function() {
              disableCaptions();
              publishQualities();
            },
            onStateChange: function(event) {
              disableCaptions();
              if (event && typeof event.data === 'number') {
                AndroidPlayerBridge.onStateChange(event.data);
                if (event.data === 1) {
                  publishQualities();
                  if (preferredQuality !== 'default' && typeof player.setPlaybackQuality === 'function') {
                    player.setPlaybackQuality(preferredQuality);
                  }
                }
              }
            },
            onPlaybackQualityChange: function(event) {
              if (event && event.data) {
                AndroidPlayerBridge.onQualityChange(String(event.data));
              }
            },
            onError: function(event) {
              var code = (event && typeof event.data === 'number') ? event.data : -1;
              AndroidPlayerBridge.onError(code);
            }
          }
        });
      };

      var tag = document.createElement('script');
      tag.src = 'https://www.youtube.com/iframe_api';
      tag.onerror = function() {
        AndroidPlayerBridge.onError(-200);
      };
      var firstScript = document.getElementsByTagName('script')[0];
      firstScript.parentNode.insertBefore(tag, firstScript);
    })();
  </script>
</body>
</html>
    """.trimIndent()
}
