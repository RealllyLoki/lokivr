# LokiVR — Tam Teknik Tasarım (Türkçe)

> Bu doküman istenen 7 bölümün tamamını, sırayla ve kod referanslarıyla verir.
> İngilizce/teknik derin sürüm: `docs/ARCHITECTURE.md`. Kurulum: `README.md`.

---

## 1. Sistem Mimarisi, Çoklu Sürüm / Tek Dosya Stratejisi, Agent Doku Akışı ve Paket Yapısı

### 1.1 Üç katman

| Katman | Ne var | Minecraft'a bağımlı mı? |
|---|---|---|
| `core` | config, tema, takip (One-Euro), fizik, mini oyunlar, sosyal, medya, Backrooms, ağ (WebSocket/UDP/OpenXR), doku üretici | **Hayır — sıfır import** |
| `mc-common` | keybinding'ler, ekranlar (Quest kabuğu, Ayarlar, Insert, Tablet, Ayna), mixin'ler, paketler, HUD, rozet | Evet, ortak semboller |
| `mc-<sürüm>` | `VersionAdapter` implementasyonu (≈180 satır) | Evet, sürüme özel |

`core`'un Minecraft'tan bağımsız olması tesadüf değil: `./gradlew :core:test` ile
tüm simülasyon (labirent üretimi, kovalayıcı yolu, tema geçişi, filtre) oyun
açılmadan test edilir. `core/src/test/java/dev/lokivr/CoreSmokeTest.java` bunu yapar.

### 1.2 Çoklu sürüm / tek dosya: gerçek sınır

**Önemli gerçek (kaynak: fabricmc.net "Fabric for Minecraft 1.21.11", 5 Aralık 2025):**
1.21.11, Mojang'ın **karartılmış (obfuscated) yayınladığı son sürüm**. Sonrasında
Yarn ve Intermediary güncellenmeyecek; 26.1 ilk karartılmamış sürüm olacak.

Bunun pratik sonucu:

- **Tek .jar tüm sürümlerde çalışmaz.** Mixin refmap'i ve intermediary isimleri
  sürüme bağlıdır; 1.21.10 jar'ı 1.21.11'de `NoSuchMethodError` veya sessiz mixin
  hatası verir. Bu yüzden doğru yaklaşım: **tek kaynak ağacı, sürüm başına tek jar**.
- Modrinth bunu zaten böyle ister: bir proje, altında N dosya (1.21.11 + 1.21.10).
- `fabric.mod.json` içinde `"minecraft": ">=1.21.10 <1.22"` yazar; Loader yanlış
  sürümde modu yüklemez → kullanıcıya "çalışmıyor" yerine "bu sürüm için dosya yok"
  denir.

Uygulanan yöntem (Stonecutter-lite):

```
settings.gradle  →  include 'core', 'mc-common', 'mc-1.21.11', 'mc-1.21.10'
mc-1.21.11/build.gradle → sourceSets.main.java.srcDir '../mc-common/src/main/java'
                        + kendi adapter kaynakları + kendi mappings
```

Yani `mc-common` kaynakları her sürümde **o sürümün mappings'iyle** derlenir;
tek fark adapter dosyası. Stonecutter eklentisiyle aynı sonuç, eklenti bağımlılığı
yok. (Stonecutter istersen hazır dosya: `docs/STONECUTTER.md`.)

26.1'e geçiş: `mc-26.1` modülü açılır, `build.gradle`'da Mojang mappings + remap'siz
Loom kullanılır, `core` ve `mc-common` **hiç değişmez**.

### 1.3 Agent doku üretim/arama akışı

```
[1] ARA       assets/lokivr/textures/**, vanilla hud/gui, proje referans görselleri
[2] BULUNDU   TextureManifest'e yaz, tema tint'i uygula (ThemeTint)
[3] YOK       ÜRET:
              3a. build-time  tools/gen_textures.py  (PIL, 47 PNG, CI'da çalışır)
              3b. runtime     core/render/TextureGenerator.java (BufferedImage)
[4] DOĞRULA   her doku 3 tema için: monochrome → luminance, amber → sıcak multiply
[5] PAKETLE   assets/lokivr/textures/<kategori>/<ad>.png + textures.json
```

Kural: **pembe-siyah doku yok**. Üretici deterministik (seed = doku adı hash'i),
yani iki oyuncu aynı görseli görür.

### 1.4 Paket yapısı

```
lokivr/
├─ build.gradle / settings.gradle / gradle.properties
├─ core/src/main/java/dev/lokivr/{core,api,config,theme,tracking,physics,
│                                  minigame,social,media,backrooms,net,render,util}
├─ mc-common/src/main/java/dev/lokivr/mc/{,screen,mixin,net}
├─ mc-common/src/main/resources/{fabric.mod.json,lokivr.mixins.json,
│                                lokivr.accesswidener,assets/lokivr/{lang,textures}}
├─ mc-1.21.11/  mc-1.21.10/      (adapter + release jar)
├─ tools/{gen_textures.py, MediaPipeBridge.py}
└─ docs/{ARCHITECTURE.md,DESIGN-TR.md,MODRINTH.md,OPENXR.md,STONECUTTER.md,SUMMARY.md}
```

---

## 2. Fizik ve Oyun Sistemleri

### 2.1 Tutma & fırlatma — `physics/GrabThrowSystem.java`

- Aday: el pozisyonundan `grabReach` (2.6 blok) içindeki `Grabbable` nesneler.
- Tutulan nesne **elin içine ışınlanmaz**; kritik sönümlü yay ile eli takip eder
  (`grabSmoothing`). Böylece nesnenin kütlesi hissedilir.
- Bırakma: el hızı `handVelocity(left, 3)` × `throwPower` (1.35), üst sınır
  `maxThrowSpeed` (22). Yavaş bırak → düşer, hızlı savur → uçar.
- İzinler: `allowGrabPlayers / allowGrabEntities / allowGrabBlocks`.

### 2.2 Gorilla Tag hareketi — `physics/GorillaMovement.java`

```
push = Σ_el ( handVel · n < 0 ? -handVel · n : 0 )   // yüzeye doğru bileşen
v += push * pushStrength * dt
v.y += jumpBoost * |push| * dt                        // yüzeyden sıçrama
v *= (1 - friction*dt);  temas sürüyorsa v.y *= (1 - climbFactor)   // tırmanma
v = clamp(v, maxSpeed);  delta = v * dt
```

`consumeDelta()` sonucu mixin'in oyuncuya uyguladığı yer değiştirmedir; vanilla
çarpışma ve anti-cheat bozulmaz.

### 2.3 Backrooms + kovalayıcı — `backrooms/`

- `RoomGraph.generate(seed, 96, 96, ...)`: seed'li labirent + odalar + döngüler +
  en uzak noktada `EXIT`. `path()` BFS ile kovalayıcıya yol verir.
- `ChaserEntity`: `IDLE → PATROL → SUSPICIOUS → HUNT → CATCH`. Algı = görüş konisi
  (`chaserSightAngle` 70°) + menzil (18) + **ses** (oyuncu hızı × 0.15).
  Şüphe 0..1 birikir, eşiklerle durum değişir; hız duruma göre 0.45×–1.55×.
- Yakalanma: `CATCH` → MC tarafı standart ölüm/respawn, `BackroomsWorld.restart()`
  round'u sıfırlar.
- `ChaseDirector`: ekran titremesi, vinyet, kalp atışı — hepsi `horrorIntensity`
  (0..1) ve `horrorShake / horrorVignette / horrorSound` bayraklarıyla kapatılabilir.

### 2.4 Eklem motoru — `tracking/`

```
transport (OpenXR | WebSocket | UDP) → FrameCodec → JitterFilter (One-Euro)
  → TrackingFrame (33 eklem) → tüketiciler (önizleme, kollar, grab, gorilla)
```

- **One-Euro**: `minCutoff 1.2 Hz`, `beta 0.02`. Sabit lerp ya geciktirir ya
  titretir; One-Euro hıza göre kesim frekansını değiştirir → savurmada gecikme yok.
- Thread-safe: ağ thread'i `ConcurrentLinkedQueue`'ya yazar, render thread
  `ProtocolHub.pump()` ile çeker. Kilit yok.
- 250 ms sessizlikte `stale = true`; Insert overlay "Takip: Yok" gösterir.

### 2.5 Hotbar 1–9 → kol — `render/HotbarArmAtlas.java`

`RIGHT / LEFT / BOTH / NONE`; `firesLeft(slot)`, `firesRight(slot)` tetik
eşlemesini verir, `nextArm(slot)` UI'da döngü yapar. Tablet ve HUD aynı sınıfı okur.

### 2.6 Tenis & Boks — `minigame/`

- `MatchState`: round, skor, `roundsToWin`, süre limiti.
- `TennisGame`: `RigidBody` top + raket düzlemi kesişimi (0.55 blok tolerans),
  yansıma + savurma hızı. Saha dışına çıkışta sayı.
- `BoxingGame`: yumruk hızı > `punchThreshold` (4.2) ve hedef kafa küresi içinde →
  isabet; blok varsa 4, yoksa 11 hasar; 0'da round.
- Sunucu yetkili: istemci `MinigamePayload` ile niyet gönderir, sunucu simüle eder,
  20 Hz snapshot yayınlar.

---

## 3. Arayüz: Home, Tablet, VR göstergesi, Quest kabuğu, Ayna

- **Home** (`screen/QuestHomeScreen`): kabuk. `parent` ekranı saklar; `MC`
  kutucuğu geri döndürür, `Home` tekrar basılınca kabuk kapanır.
- **Dock**: YouTube, Google, MC, Tenis, Boks, Fotoğraf, Arkadaşlar, Tema, Ayarlar.
  Her kutucuk `icon_<ad>_<tema>.png` kullanır → tema değişince ikon da değişir.
- **Tablet** (`screen/InventoryTabletScreen` + `mixin/InventoryTabletMixin`):
  vanilya envanterinin **üstüne** çizilir (iptal yok) → crafting/recipe bozulmaz.
  Boyut, saydamlık, animasyon hızı, kol şeridi ayarlanabilir.
- **VR: ON / VR: OFF** (`mixin/VrStateMixin` + `RuntimeState`): tek oyunculuda
  `F9` ile değişir ve config'e yazılır; çok oyunculuda kilitli ve ON.
- **Quest kabuğu fotoğraf** (`media/PhotoLibrary` + `screen/PhotoWidget`):
  `F2` → framebuffer `glReadPixels` (`LokiCapture`, `GameRendererMixin` TAIL) →
  `config/lokivr/photos/*.png` + `photos.json`. Galeride seç → duvar kağıdı;
  sağ tık → sil.
- **Arkadaşlar** (`social/FriendRegistry` + `screen/FriendsScreen`): istek
  gönder/kabul/red/çıkar, online + `VR: ON/OFF` durumu, Tenis/Boks/Backrooms
  daveti. Sunucu (`LokiServerNet`) aynı sunucuda olmayı ve kendine istek atmamayı
  doğrular.
- **3 tema** (`theme/`): `MONOCHROME` (#000/#1A1A1A/#F5F5F5/#8A8A8A, tüm ikonlar
  luminance'a indirgenir), `HORIZON_GLASS` (#0B0F1A/#1B2540/#5AA9FF/#A96BFF),
  `BACKROOMS_AMBER` (#1A1508/#4A3A12/#F2D675/#C9A227). Geçiş 250 ms, ARGB
  bileşenleri üzerinden cross-fade.
- **Yan ayna** (`screen/CharacterMirrorWidget`): `InventoryScreen.renderEntityInInventory`
  ile canlı karakter; HUD'da sağ üstte, ayrıca kabuk içinde.

---

## 4. Vivecraft tarzı smooth menü & Insert overlay

`screen/InsertOverlayScreen`: altta 16:9 kamera/iskelet penceresi (yükseklik
`overlayHeightFraction`, varsayılan %34) + sağda kompakt ayar şeridi
(iskelet, eklem, kemik, tutma, gorilla, titreme). Giriş `easeOutCubic` 10 karede.

`screen/VrSettingsScreen` — 8 kategori:

1. VR durumu + karakter aynası
2. Envanter tableti (açık/kapalı, saydamlık, boyut)
3. Hotbar 1–9 kol ataması
4. Tutma / Gorilla / Korku (fırlatma gücü, tutma mesafesi, itme gücü, yoğunluk)
5. Kamera & protokol (WebSocket → UDP → OpenXR, yumuşatma)
6. Görünüm (iskelet, eklem, kemik)
7. Eller (hassasiyet, yumuşak dönüş)
8. Kalibrasyon (takibi sıfırla, varsayılana dön)

Hepsi `config.json`'a yazar (kapanışta otomatik kayıt). **Hiçbir metin hardcoded
değil**: 105 anahtar, `en_us` + `tr_tr` tam.

---

## 5. Nickname yanı VR rozeti

`mixin/NameplateBadgeMixin`: `EntityRenderer.renderLabelIfPresent` HEAD'de,
oyuncu `LokiClientNet.VR_BADGES` içinde true ise isim metnine
`lokivr.badge.glyph` (varsayılan `[VR]`) eklenip vanilla render'a geri verilir
(`ci.cancel()`). Böylece rozet, isimle aynı billboard/ölçek/occlusion'ı kullanır —
ekstra çizim çağrısı yok.

Sunucu tarafı: `LokiServerNet` join'de `BadgePayload` yayınlar (17 bayt),
değişimde tekrar. TAB listesi/chat için `LokiHud` aynı kaynağı okur.

---

## 6. Çalışır örnek kodlar

| İstenen | Dosya |
|---|---|
| `fabric.mod.json` | `mc-common/src/main/resources/fabric.mod.json` |
| Ana mod sınıfı | `mc-common/.../LokiVrMod.java` (common) + `LokiVrClient.java` |
| Sürüm adaptör arayüzü | `core/.../api/VersionAdapter.java`, `VersionAdapters.java` |
| 1.21.11 adaptörü | `mc-1.21.11/.../v12111/LokiAdapter12111.java` |
| Insert & Home keybinding | `mc-common/.../LokiKeys.java`, `LokiVrClient.onEndTick` |
| Envanter tableti | `screen/InventoryTabletScreen.java` + `mixin/InventoryTabletMixin.java` |
| Singleplayer VR: OFF/ON mixin | `mixin/VrStateMixin.java` |
| Quest ekranı + fotoğraf + arkadaş + 3 tema + ayna + Insert | `screen/QuestHomeScreen.java`, `PhotoWidget.java`, `PhotoGalleryScreen.java`, `FriendsScreen.java`, `CharacterMirrorWidget.java` |
| Hotbar kol atama | `render/HotbarArmAtlas.java`, `mixin/HotbarArmMixin.java`, `screen/VrSettingsScreen.java` |
| Tutma/fırlatma + Gorilla + Backrooms/kovalayıcı | `physics/GrabThrowSystem.java`, `physics/GorillaMovement.java`, `backrooms/*.java` |
| Tenis & Boks | `minigame/TennisGame.java`, `BoxingGame.java`, `MinigameManager.java` |
| Çoklu protokol / tracking state | `net/ProtocolHub.java`, `WebSocketBridge.java`, `UdpListener.java`, `FrameCodec.java`, `OpenXrAdapter.java`, `tracking/TrackingService.java` |
| Smooth config | `config/LokiConfig.java` |
| VR badge | `mixin/NameplateBadgeMixin.java`, `LokiBadgeRenderer.java` |
| Procedürel doku üretici | `render/TextureGenerator.java`, `tools/gen_textures.py` |
| `en_us.json` / `tr_tr.json` | `mc-common/src/main/resources/assets/lokivr/lang/` |

### 1.21.11 API notları (kodda yorumlu)

1. `CustomPayload` + `PayloadTypeRegistry` (1.20.5+) — eski `PacketByteBuf` kanalı yok.
2. `DrawContext` tabanlı render (`fill`, `drawTexture(RenderLayer::getGuiTextured, ...)`).
3. `ConfirmLinkScreen.open(parent, url)` — harici link için tek doğru yol.
4. `GameRenderer.render(RenderTickCounter, boolean)` — 1.21'de `float tickDelta` gitti.
5. `GameRule` artık registry tabanlı (`GameRuleBuilder`) — LokiVR oyun kuralı eklemiyor,
   ama ekleyecek olursan bu API'yi kullan.
6. `MinecraftClient.tick()` mixin hedefi olarak sabit kaldı.
7. Yarn/Intermediary 1.21.11'den sonra duruyor → 26.1 için Mojang mappings.

---

## 6b. Çekirdek kod — doğrudan okunabilir parçalar

### 6b.1 `fabric.mod.json` (özet, tam dosya `mc-common/src/main/resources/`)

```json
{
  "schemaVersion": 1,
  "id": "lokivr",
  "version": "${version}",
  "name": "LokiVR",
  "environment": "client",
  "entrypoints": {
    "main":   ["dev.lokivr.mc.LokiVrMod"],
    "client": ["dev.lokivr.mc.LokiVrClient"]
  },
  "mixins": [{ "config": "lokivr.mixins.json", "environment": "client" }],
  "accessWidener": "lokivr.accesswidener",
  "depends": {
    "fabricloader": ">=0.18.1", "fabric-api": "*",
    "minecraft": ">=1.21.10 <1.22", "java": ">=21"
  }
}
```

### 6b.2 Sürüm adaptörü (SPI)

```java
public interface VersionAdapter {
    String minecraftVersion();
    void applyVrState(RuntimeState state, Object minecraftClient);
    void renderSkeleton(Object poseStack, int w, int h, TrackingFrame f, float pt);
    void renderBadge(Object matrixStack, String name, double x, double y, double scale);
    boolean openLink(Object parent, String url);
    boolean openSelectWorld(Object parent);
    void setHotbarHidden(Object hud, boolean hidden);
}
```

`mc-common` bu arayüzü `ServiceLoader` ile bulur (`VersionAdapters.current()`),
böylece hiçbir sürüm sembolünü doğrudan çağırmaz. Her adaptör modülü
`META-INF/services/dev.lokivr.api.VersionAdapter` dosyasıyla kendini bildirir.

### 6b.3 Keybinding'ler

```java
insertMenu   = bind("insert_menu",   GLFW.GLFW_KEY_INSERT);
homeMenu     = bind("home_menu",     GLFW.GLFW_KEY_HOME);
toggleVr     = bind("toggle_vr",     GLFW.GLFW_KEY_F9);
snapPhoto    = bind("snap_photo",    GLFW.GLFW_KEY_F2);
```

`Home` tuşu birçok klavyede GLFW_KEY_HOME=268'dir; çakışırsa
`Options → Controls → LokiVR` altından değiştirilir.

### 6b.4 Insert & Home davranışı

```java
while (LokiKeys.insertMenu.wasPressed()) toggleInsertOverlay(mc);  // overlay aç/kapa
while (LokiKeys.homeMenu.wasPressed())   openHome(mc);             // Quest kabuğu
```

Insert, kabuk açıkken de çalışır: overlay kabuğun **üstüne** biner.

### 6b.5 Tutma/fırlatma çekirdeği

```java
public boolean tryGrab(boolean left) {
    Vec3 hand = left ? tracking.latest().leftHand : tracking.latest().rightHand;
    Grabbable best = null; double bestDist = cfg.grabReach;
    for (Grabbable g : world) {
        if (!g.canGrab() || !permitted(g)) continue;
        double d = g.position().sub(hand).length() - g.boundingRadius();
        if (d < bestDist) { bestDist = d; best = g; }
    }
    ...
}

public void release(boolean left) {
    Vec3 v = tracking.handVelocity(left, 3).mul(cfg.throwPower).clampLength(cfg.maxThrowSpeed);
    held.applyImpulse(v);   // el hızı = fırlatma hızı
}
```

### 6b.6 Procedürel doku üretici (runtime, Java)

```java
public static BufferedImage generate(String name) {
    Supplier<BufferedImage> s = RECIPES.get(strip(name));
    if (s != null) return s.get();                    // bilinen doku
    if (name.startsWith("icon_")) return dockIcon(name);  // tema ikonu
    return noise(16, 0x2A3348, 8, name);              // genel yedek — asla magenta
}
```

### 6b.7 Dil dosyaları

`en_us.json` ve `tr_tr.json` — 105 anahtar, birebir aynı küme
(`key.lokivr.*`, `lokivr.dock.*`, `lokivr.settings.*`, `lokivr.friends.*`,
`lokivr.minigame.*`, `lokivr.chaser.*`, `lokivr.theme.*`). Yeni dil eklemek =
aynı anahtar kümesiyle bir dosya kopyalamak.

---

## 7. Modrinth yayın kontrol listesi

Tam liste: `docs/MODRINTH.md`. Özet:

- [x] `fabric.mod.json` eksiksiz (id, version, authors, contact, license, icon,
      environment: client, entrypoints, mixins, accessWidener, depends, suggests)
- [x] 512×512 ikon (procedürel üretildi)
- [x] MIT `LICENSE`, `README.md`, `CHANGELOG.md`
- [x] `en_us` + `tr_tr` tam, hardcoded string yok
- [x] Doku manifesti: 47 doku, eksik yok, fallback üretici var
- [x] `core` birim testleri
- [x] `@Overwrite` yok, mixin'ler dar
- [ ] Oyun içi galeri görselleri ve performans ölçümü (cihazda)
- [ ] Modrinth'te 1.21.11 + 1.21.10 dosyalarını aynı projede yayınla
