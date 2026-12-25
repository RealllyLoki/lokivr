# OpenXR adaptörü — bağlama planı

`core/net/OpenXrAdapter.java` bugün `available() == false` döner. Bu bilinçli:
sahte bir "OpenXR çalışıyor" göstergesi yerine dürüst bir "henüz yok".

## Gereken adımlar

1. **Native binding** — LWJGL 3'te OpenXR modülü yok. İki seçenek:
   - `org.lwjglx:lwjgl3-openxr` (topluluk binding'i) veya
   - kendi JNI köprün (OpenXR loader `openxr_loader.dll` / `.so`).
2. **Instance + session** — `xrCreateInstance`, `XrGraphicsBindingOpenGLWin32KHR`
   (MC OpenGL bağlamını paylaşır), `xrCreateSession`.
3. **Frame loop** — `xrWaitFrame` / `xrBeginFrame` / `xrEndFrame`. Minecraft'ın
   render döngüsüne `GameRendererMixin` TAIL'ında bağlan.
4. **Action set** — grip / trigger / thumbstick için `XrActionSet`; çıktısı
   doğrudan `FramePacket` olur, yani üst katmanlar (grab, gorilla, tenis, boks)
   hiç değişmez.
5. **Stereo render** — her göz için ayrı `XrView`, projeksiyon matrisi
   `XrSwapchain` ile. Bu, modun en büyük iş kalemi (yaklaşık 3-4 hafta).

## Neden şimdi değil?

OpenXR gerçek bir VR runtime gerektirir (SteamVR / Quest Link / Monado). Modun
tüm gameplay'i transport'tan bağımsız yazıldığı için OpenXR geldiğinde
`ProtocolHub.push(...)` çağrısı eklemek yeterli — `core`, `mc-common` ve tüm
ekranlar değişmez.
