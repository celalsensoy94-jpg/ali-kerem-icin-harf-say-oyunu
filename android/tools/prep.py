"""Copies the game page for the Android app: local fonts instead of Google Fonts,
and a note for phones whose built-in browser (Android System WebView) is too old."""
import re
import sys

src, dst = sys.argv[1], sys.argv[2]
s = open(src, encoding='utf-8').read()
s, n = re.subn(r'<link rel="preconnect"[^>]*>\n?', '', s)
s, m = re.subn(r'<link rel="stylesheet" href="https://fonts\.googleapis\.com/[^"]*">',
               '<link rel="stylesheet" href="fonts/baloo2.css">', s)
if m != 1:
    sys.exit('Google Fonts link not found in ' + src)
note = ('<div id="oldwv" hidden style="position:fixed;left:8px;right:8px;bottom:8px;z-index:99;'
        'padding:10px 14px;border-radius:14px;background:#fff3c4;color:#5a3412;font:600 15px/1.3 sans-serif">'
        'Oyunun doğru görünmesi için Google Play\'den “Android System WebView” uygulamasını güncelleyin.</div>\n'
        '<script>if(!(window.CSS&&CSS.supports("color","light-dark(red,red)")))'
        'document.getElementById("oldwv").hidden=false</script>\n')
if s.count('</body>') != 1:
    sys.exit('</body> not found once in ' + src)
s = s.replace('</body>', note + '</body>')
open(dst, 'w', encoding='utf-8').write(s)
