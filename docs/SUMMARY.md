# LokiVR — tasarım özeti (tek sayfa)

**Ne yapar:** Insert → kamera/iskelet önizlemesi, Home → Meta Quest kabuğu,
envanter → tablet, eller → tut/fırlat, yüzeyden it → Gorilla hareketi,
Backrooms + kovalayıcı, Tenis & Boks, arkadaşlar, fotoğraflar, 3 tema, VR rozeti.

**Mimari:** `core` (saf Java) ← `mc-common` (MC'ye dokunan ortak) ← `mc-1.21.11`
/ `mc-1.21.10` (ince adaptör). Tek kaynak ağacı, sürüm başına tek jar.

**1.21.11 gerçeği:** son obfuscated sürüm; Yarn/Intermediary burada bitiyor,
26.1 için Mojang mappings'e geçiş gerekiyor (kaynak: fabricmc.net, 5 Aralık 2025).

**Doku politikası:** ara → bul → yoksa üret (build-time Python + runtime
BufferedImage), pembe-siyah doku asla.

**Dosyalar:** 74 Java dosyası (core 44 + 1 test, mc-common 27, adaptör 2), 47 doku,
2 dil dosyası, 5 doküman, 2 araç (doku üretici, MediaPipe köprüsü).
