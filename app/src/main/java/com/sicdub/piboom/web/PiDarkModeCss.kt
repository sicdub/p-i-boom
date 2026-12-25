package com.sicdub.piboom.web

/**
 * Optional, user-toggleable dark background adaptation for PonyIsland's natively light pages.
 * Keeps pony artwork (<img>, <canvas>, <svg>) un-inverted so colors stay accurate.
 */
object PiDarkModeCss {
    fun buildToggleScript(enable: Boolean): String {
        if (!enable) {
            return """
                (function() {
                  var el = document.getElementById('piboom-dark-adapt');
                  if (el) el.remove();
                })();
            """.trimIndent()
        }

        return """
            (function() {
              if (document.getElementById('piboom-dark-adapt')) return;
              var style = document.createElement('style');
              style.id = 'piboom-dark-adapt';
              style.textContent = [
                'html { filter: invert(0.88) hue-rotate(180deg) !important; background: #121417 !important; }',
                'img, picture, video, canvas, svg, [style*="background-image"] { filter: invert(1) hue-rotate(180deg) !important; }'
              ].join('\n');
              (document.head || document.documentElement).appendChild(style);
            })();
        """.trimIndent()
    }
}
