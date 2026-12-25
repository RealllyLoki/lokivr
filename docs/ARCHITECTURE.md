# LokiVR — Teknik Tasarım ve Mimari Dokümanı

**Mod kimliği:** `lokivr` · **Ad:** LokiVR · **Hedef:** Minecraft Java 1.21.11 / Fabric
**Yazar:** [Your name] · **Lisans:** MIT · **Durum:** v0.1.0 (mimari + çekirdek kod)

> Bu doküman 7 bölümden oluşur ve `docs/` klasöründeki koda birebir karşılık gelir.
> Kod referansları gerçek dosya yollarıdır; her başlığın sonunda ilgili dosyalar listelenir.

---

## 1. Sistem Mimarisi, Çoklu Sürüm / Tek Dosya Stratejisi, Agent Doku Akışı ve Paket Yapısı

### 1.1 Katmanlar

```
┌───────────────────────────────────────────────────────────────────────┐
│  mc-<ver>        ADAPTER (1.21.11, 1.21.10)  ~300 satır, sürüme özel   │
│  dev.lokivr.mc.v12111.*                                               │
│    · VrStateAdapterImpl   (singleplayer VR: ON/OFF)                   │
│    · RenderAdapterImpl    (WorldRenderEvents / pose stack)            │
│    · BadgeAdapterImpl     (nameplate render katmanı)                  │
│    · MixinPlatformImpl    (sürüme özel mixin hedefleri)               │
├───────────────────────────────────────────────────────────────────────┤
│  mc-common       MINECRAFT'A DOKUNAN ORTAK KATMAN                      │
│    · keybinding'ler, Screen'ler (QuestHome, Settings, Insert, Tablet)  │
│    · mixin'ler (hepsi @Inject + @WrapOperation, signature-stabil)      │
│    · networking (LokiPayloads), HUD, badge renderer                    │
├───────────────────────────────────────────────────────────────────────┤
│  core            SAF JAVA — Minecraft importu SIFIR                     │
│    config · theme · tracking · physics · minigame · social · media     │
│    backrooms · net (ProtocolHub) · util.Json                           │
└───────────────────────────────────────────────────────────────────────┘
```

**Kural:** `core` içinde `net.minecraft.*` geçmez. Bu sayede tüm oyun simülasyonu
(JVM'de headless) test edilebilir ve `core` jar'ı hiç yeniden derlenmeden tüm
Minecraft sürümlerine paketlenir.

### 1.2 "Tek dosya / tüm sürümler" — gerçekçi sınırlar

Minecraft 1.21.11 için **önemli gerçek:** bu, Mojang'ın obfuscated (karartılmış)
yayınladığı **son sürüm** (kaynak: fabricmc.net, "Fabric for Minecraft 1.21.11",
5 Aralık 2025). Sonrasında **Yarn ve Intermediary güncellenmeyecek**; 26.1 ilk
obfuscated olmayan sürüm olacak. Bu iki şeyi değiştirir:

1. 1.21.11 ve öncesi arasında sürüm geçişi **Yarn isimleri + intermediary** ile
   yapılır (bugünkü klasik yol).
2. 26.1 sonrası geçiş **Mojang mappings + remap'siz Loom** ile yapılır; o gün
   `core` ve `mc-common` aynı kalır, sadece yeni bir `mc-26.1` adapter modülü açılır.

**Tek bir .jar tüm sürümlerde çalışır mı?** Kısa cevap: **hayır, güvenli değil.**
Sebep: `fabric.mod.json` içindeki mixin refmap'i ve intermediary isimleri sürüme
bağlıdır; farklı sürümde aynı class/method farklı intermediary id'ye düşer ve
`NoSuchMethodError` / sessiz mixin hatası alırsın. Resmi çözüm:

| Yöntem | Ne yapar | LokiVR'de kullanım |
|---|---|---|
| **Sürüm başına jar (önerilen)** | Aynı kaynak ağacı, adapter modülü değişir | `:mc-1.21.11:build`, `:mc-1.21.10:build` |
| **Stonecutter (eklenti)** | Gradle'da tek proje, sürüm başına source-set + `//? if >=1.21.11` yorumları | `docs/STONECUTTER.md`'de hazır `stonecutter.gradle` |
| **Tek jar + runtime adaptör** | Ortak çekirdek tek jar; adapter'lar ayrı jar | `lokivr-core.jar` (opsiyonel, Fabric Loader `depends` ile) |

Yani: **tek dağıtım hedefi = tek bir sürüm için tek jar**, ama **tek kaynak ağacı**.
Modrinth'te her sürüm için ayrı dosya yüklersin (Modrinth bunu destekler ve
versiyonları "bir proje, N dosya" olarak gruplar). `fabric.mod.json` sürüm aralığı
`>=1.21.10 <1.22` yazar; loader yanlış sürümde modu yüklemez.

### 1.3 Adapter SPI (`dev.lokivr.api.VersionAdapter`)

`mc-common` hiçbir sürüme özel sembolü doğrudan çağırmaz; SPI üzerinden konuşur:

```java
public interface VersionAdapter {
    String minecraftVersion();
    void applyVrState(RuntimeState state, Object minecraftClient);  // VR: ON/OFF
    void renderSkeleton(Object poseStack, TrackingFrame frame, double partialTick);
    void renderBadge(Object context, String playerName, double x, double y, double scale);
    boolean openYoutube(String url);      // LinkScreen / ConfirmLinkScreen
    boolean openSelectWorld(Object parent);
    void pushHudOverrides(Object guiRenderer, boolean hideHotbar);
}
```

Kayıt: her adapter modülü `META-INF/services/dev.lokivr.api.VersionAdapter`
dosyasıyla kendini bildirir (`ServiceLoader`). Böylece `mc-common` derlerken
adapter'i hiç görmez → döngüsel bağımlılık yok.

### 1.4 Agent modu doku üretim/arama akışı

```
[1] ARA   → assets/lokivr/textures/... içinde var mı?
            → Minecraft vanilla kaynaklarında eşdeğeri var mı (hud/*, gui/*)?
            → kullanıcının proje klasöründe referans görsel var mı?
[2] BULUNDU → manifest'e yaz (TextureManifest), tema tonlaması (tint) uygula
[3] BULUNAMADI → ÜRET
      3a. build-time: tools/gen_textures.py  (saf Python, PNG yazar; CI'da çalışır)
      3b. runtime:    core/.../render/TextureGenerator.java  (BufferedImage, fallback)
[4] DOĞRULA  → her dokunun 3 tema için tint çarpanı hesaplanır,
               Siyah-Beyaz temada luminance'a indirgenir (grayscale)
[5] PAKETLE  → assets/lokivr/textures/<kategori>/<ad>.png
```

Kritik kural: **pembe-siyah (missing texture) asla**. `TextureGenerator` her
doku için deterministik bir üretici tanımlar (seed = doku adının hash'i), böylece
sunucu ve istemci aynı görseli üretir — multiplayer'da tutarsızlık olmaz.

### 1.5 Klasör / paket yapısı

```
lokivr/
├─ build.gradle · settings.gradle · gradle.properties
├─ core/                     (saf Java, MC bağımsız)
│  └─ src/main/java/dev/lokivr/
│     ├─ core/     LokiCore, RuntimeState
│     ├─ api/      VersionAdapter, VersionAdapters (ServiceLoader)
│     ├─ config/   LokiConfig, ConfigIO
│     ├─ theme/    Theme, ThemeManager, ThemePalette
│     ├─ tracking/ TrackingFrame, TrackingService, JitterFilter, HandSample
│     ├─ physics/  GrabThrowSystem, GorillaMovement, RigidBody
│     ├─ minigame/ MinigameManager, TennisGame, BoxingGame, MatchState
│     ├─ social/   FriendRegistry, FriendRequest, FriendEntry
│     ├─ media/    PhotoLibrary, PhotoEntry, PhotoStorage
│     ├─ backrooms/ BackroomsWorld, RoomGraph, ChaserEntity, ChaseDirector
│     ├─ net/      ProtocolHub, FrameCodec, UdpListener, WebSocketBridge, OpenXrAdapter
│     ├─ render/   TextureGenerator, TextureManifest, ThemeTint
│     └─ util/     Json, Lerp, Noise, UUIDv4
├─ mc-common/                (MC'ye dokunan ortak katman)
│  └─ src/main/
│     ├─ java/dev/lokivr/mc/
│     │  ├─ LokiVrClient, LokiVrMod, LokiKeys, LokiClientNet, LokiServerNet
│     │  ├─ LokiBadgeRenderer, LokiHud
│     │  ├─ screen/  QuestHomeScreen, VrSettingsScreen, InsertOverlayScreen,
│     │  │            InventoryTabletScreen, CharacterMirrorWidget, ThemeSelector
│     │  ├─ mixin/   VrStateMixin, NameplateBadgeMixin, InventoryTabletMixin,
│     │  │            HotbarArmMixin, GameRendererMixin
│     │  └─ net/     LokiPayloads, BadgePayload, FriendPayload, MinigamePayload
│     └─ resources/
│        ├─ fabric.mod.json (template), lokivr.mixins.json, lokivr.accesswidener
│        └─ assets/lokivr/{lang,textures}
├─ mc-1.21.11/               (adapter + release jar)
└─ mc-1.21.10/               (adapter)
```

---

## 2. Fizik ve Oyun Sistemleri

### 2.1 Tutma & Fırlatma (Grab & Throw)

`GrabThrowSystem` her karede:

1. **Aday seçimi** — el pozisyonundan ileri `grabReach` (varsayılan 2.6 blok)
   yarıçaplı küre içindeki tutulabilir hedefler (`Grabbable` arayüzü).
2. **Yumuşatma** — hedef elin `grabOffset` kadar arkasında kalır; `lerp`
   katsayısı `grabSmoothing` (0.18–0.9).
3. **Fırlatma** — bırakıldığı karede el hızı `v = (p_now - p_prev)/dt`,
   fırlatma hızı `v * throwPower` (varsayılan 1.35), üst sınır `maxThrowSpeed`.
4. **Yetki** — `allowGrabPlayers`, `allowGrabEntities`, `allowGrabBlocks`
   config bayrakları; sunucu tarafı `permissions.json` ile çakışırsa sunucu kazanır.

Fizik adımı sabit `1/120 s` alt-adımlarla çalışır (yüksek hızlı fırlatmada
tünelleme olmasın diye).

### 2.2 Gorilla Tag hareketi

`GorillaMovement` iki elin dünya uzayındaki hızını ölçer:

```
push = Σ_el ( handVel · surfaceNormal < 0 ? -handVel · surfaceNormal : 0 )
v_player += push * pushStrength * dt        // itme
v_player.y += jumpBoost * |push|             // yüzeyden sıçrama
v_player *= (1 - friction * dt)              // sürtünme
v_player = clamp(v_player, maxSpeed)
```

Yüzey teması: el pozisyonu ile blok AABB'si arası `contactEpsilon = 0.12`.
Tırmanma: temas sürerken `climbFactor` ile yerçekimi kısılır. Değerlerin hepsi
`Home → Settings → Gorilla` altında canlı ayarlanır ve `config.json`'a yazılır.

### 2.3 Backrooms haritası + Kovalayıcı varlık

- `RoomGraph`: grid tabanlı labirent üretici (seed'li, `Noise` ile duvar
  çeşitliliği). Oda tipleri: `HALL`, `PILLAR_ROOM`, `DEAD_END`, `EXIT_STAIR`.
- Atmosfer: sarı duvar dokusu (procedürel, `backrooms_wall.png`), loş floresan
  (`lightLevel = 7` üstüne çıkmaz), `chase_drone.ogg` ortam sesi.
- `ChaserEntity` durum makinesi: `IDLE → PATROL → SUSPICIOUS → HUNT → CATCH`.
  Algı: görüş konisi 70°, menzil 18 blok, duvar arkasında ses (yürüme hızı) ile
  takip. `ChaseDirector` gerilim efektlerini üretir: ekran titremesi, vinyet,
  kalp atışı sesi — hepsi `Home → Settings → Korku` altından kapatılabilir
  (yoğunluk 0–100).
- Yakalanma: `onCatch` → standart Minecraft ölüm/respawn akışı (spec'te istenen
  "respawn/round sıfırlama"), round sayacı sıfırlanır, skor `MatchState`'e yazılır.

### 2.4 Eklem motoru (`TrackingService`)

```
Transport (OpenXR | WebSocket | UDP) → FrameCodec → JitterFilter (One-Euro)
   → TrackingFrame (33 eklem, quaternion + pozisyon) → tüketiciler:
      · Insert overlay iskelet önizlemesi
      · Minecraft karakter kolları (HotbarArmAtlas)
      · GorillaMovement / GrabThrowSystem
```

- **One-Euro filtresi**: `minCutoff = 1.2 Hz`, `beta = 0.02` → düşük gecikme,
  titremesiz eklem. `smoothDamping` ayrıca `lerp` uygular.
- **Thread-safe**: ağ thread'i `ConcurrentLinkedQueue`'ya yazar, render thread
  `pump()` ile son kareyi çeker. Kilit yok.
- **Kayıp veri**: 250 ms'den uzun boşlukta `stale = true`; iskelet son pozu
  `freezeAfter` süre tutar, sonra nötr poza döner.

### 2.5 Hotbar 1–9 → Sağ/Sol kol ataması

`HotbarArmAtlas` (config'te 9 elemanlı dizi, değerler `RIGHT | LEFT | BOTH | NONE`).
`HotbarArmMixin` hotbar render'ında yuva başına küçük bir kol rozeti çizer;
`rightTrigger` sağ kol yuvalarını, `leftTrigger` sol kol yuvalarını tetikler.
`BOTH` seçiliyse iki tetik de aynı yuvayı kullanır (aynalı vuruş).

### 2.6 Tenis & Boks mini oyunları

Ortak `MatchState` (round, skor, servis, süre). Sunucu yetkili (authoritative)
model: istemci sadece niyet gönderir (`MinigamePayload`), sunucu `MinigameManager`
içinde simüle eder ve 20 Hz snapshot yayınlar. Tenis: top fiziği `RigidBody`
+ raket düzlemi kesişimi. Boks: yumruk hızı > `punchThreshold` ise isabet;
blok, el pozisyonu yüz önünde ise aktif.

---

## 3. Arayüz: Home, Tablet, VR göstergesi, Meta Quest kabuğu, Ayna

### 3.1 Home tuşu dönüşü

`QuestHomeScreen` bir **kabuk (shell)**: altında `parent` ekranı saklar.
`MC` kutucuğu → parent'a döner; dünyadaysa overlay gizlenir. `Home` tekrar
basılırsa kabuk kapanır (`setScreen(parent)`).

### 3.2 Envanter tableti

`InventoryTabletScreen` envanter açıldığında (`InventoryTabletMixin`, `@Inject`
`HandledScreen.init` sonrası) önüne tablet widget'ı ekler. Tablet: boyut,
saydamlık, animasyon hızı, sağ/sol kol hotbar göstergeleri ayarlanabilir.
Tablet kendi içinde `RecipeBook`, `ArmAtlas` ve `QuestDock` sekmelerini taşır.

### 3.3 Tek oyunculu `VR: OFF` / `VR: ON`

- `VrStateMixin` (client `MinecraftClient`) → `RuntimeState.vrEnabled`.
- Singleplayer'da toggle `GameOptions`'a yazılır (`VrStateAdapterImpl`), böylece
  dünya yeniden açıldığında durum korunur.
- Multiplayer'da toggle **kilitlidir** ve `VR: ON` gösterilir (spec gereği).

### 3.4 Meta Quest kabuğu

Geniş ana pencere + altında yüzen dock. Dock sırası: **YouTube, Google, MC,
Tenis, Boks, Fotoğraf, Arkadaşlar, Tema, Ayarlar**.
`Insert` kabuk açıkken de çalışır (overlay kabuğun üstüne biner).

**Fotoğraf:** `PhotoLibrary` ekran görüntüsünü `config/media.dir` altına PNG
yazar + `photos.json` indeksi. Quest kabuğunda "duvar kağıdı / galeri slotu"
olarak seçilir, silinir, değiştirilir.

**Arkadaşlar:** `FriendRegistry` (UUID + isim + online + `VR: ON/OFF` + son görülme).
İstek gönder/kabul/red/çıkar; hızlı aksiyonlar: Tenis davet, Boks davet,
Backrooms davet. Sunucu tarafı `LokiServerNet` istekleri doğrular (aynı sunucuda
olma şartı).

**3 tema:** `ThemeManager` 250 ms cross-fade ile geçer.

| Tema | Palet | Kullanım |
|---|---|---|
| `MONOCHROME` (Noir) | `#000000 #1A1A1A #F5F5F5 #8A8A8A` | yüksek kontrast, tüm ikonlar luminance'a indirgenir |
| `HORIZON_GLASS` | `#0B0F1A #1B2540 #5AA9FF #A96BFF` | koyu cam + neon vurgu |
| `BACKROOMS_AMBER` | `#1A1508 #4A3A12 #F2D675 #C9A227` | liminal floresan |

### 3.5 Yan karakter aynası

`CharacterMirrorWidget` sağ üstte 96×160 px canlı render: oyuncunun kendi
`PlayerEntityModel`'i, mevcut kare pozu ile. Multiplayer'da sunucudan gelen
`PosePayload` (10 Hz) kullanılır; singleplayer'da doğrudan yerel poz.

---

## 4. Vivecraft tarzı smooth menü & Insert overlay

`InsertOverlayScreen`: ekranın altında **kamera/iskelet önizleme penceresi** +
sağda kategorili ayar paneli. Tüm geçişler `easeOutCubic`, 180 ms.

Ayar kategorileri (hepsi `config.json`'a kalıcı):

1. VR Durumu (`VR: OFF`/`VR: ON`), Home dönüşü, Meta Quest arayüzü
2. Envanter Tableti (boyut/saydamlık/animasyon)
3. Hotbar 1–9 kol ataması
4. Tutma/Fırlatma · Gorilla · Backrooms/Kovalayıcı/Gerilim
5. Kamera/Eklem Protokolü (OpenXR / WebSocket / UDP, port, bind)
6. Sensitivity, Smooth dönüş
7. Kamera & eklem görünümü
8. Sağ/Sol el kontrolleri
9. Kalibrasyon / Sıfırla

**Hiçbir metin hardcoded değil:** hepsi `assets/lokivr/lang/*.json` anahtarları
(`lokivr.settings.vr_state` vb.). `en_us` + `tr_tr` tam; `de_de`, `es_es`, `fr_fr`,
`ru_ru`, `zh_cn`, `ja_jp` iskelet (anahtarlar hazır, çeviri bekliyor).

---

## 5. Nickname yanı VR rozeti

`LokiBadgeRenderer` + `NameplateBadgeMixin` (`EntityRenderer.renderLabelIfPresent`
sonrası `@Inject`): oyuncunun isminin sağına 10×10 px `vr_badge.png` çizilir,
`vrBadgePulse` ile hafif parlar. Durum sunucudan `BadgePayload` (join + değişimde)
gelir; TAB listesi ve chat için `LokiHud` aynı rozeti yeniden kullanır.
Rozet verisi `ConcurrentHashMap<UUID, Boolean>` — ağ thread'i yazar, render okur.

---

## 6. Kod

Tam kod `core/`, `mc-common/`, `mc-1.21.11/` altındadır. Ana giriş noktaları:

| Ne | Dosya |
|---|---|
| Mod tanımı | `mc-common/src/main/resources/fabric.mod.json` |
| Client giriş | `mc-common/src/main/java/dev/lokivr/mc/LokiVrClient.java` |
| Common giriş | `mc-common/src/main/java/dev/lokivr/mc/LokiVrMod.java` |
| Keybinding | `mc-common/.../LokiKeys.java` |
| Adapter SPI | `core/.../api/VersionAdapter.java` |
| 1.21.11 adapter | `mc-1.21.11/.../v12111/LokiAdapter12111.java` |
| Quest kabuğu | `mc-common/.../screen/QuestHomeScreen.java` |
| Insert overlay | `mc-common/.../screen/InsertOverlayScreen.java` |
| Tablet | `mc-common/.../screen/InventoryTabletScreen.java` |
| VR mixin | `mc-common/.../mixin/VrStateMixin.java` |
| Doku üretici (runtime) | `core/.../render/TextureGenerator.java` |
| Doku üretici (build) | `tools/gen_textures.py` |
| Dil dosyaları | `mc-common/src/main/resources/assets/lokivr/lang/` |

---

## 7. Modrinth yayın kontrol listesi

- [ ] `fabric.mod.json`: `id`, `version`, `name`, `description`, `authors`,
      `contact`, `license`, `icon`, `environment`, `entrypoints`, `depends`,
      `suggests`, `custom.loom:injected_interfaces` (gerekiyorsa)
- [ ] `icon.png` 512×512 (procedürel üretildi: `assets/lokivr/icon.png`)
- [ ] `LICENSE` (MIT) + README + CHANGELOG
- [ ] `environment`: `client` — sunucuda çalışmaz, ama **crash etmez**
      (`LokiVrMod` client sınıfına dokunmaz)
- [ ] `minecraft` aralığı: `>=1.21.10 <1.22`
- [ ] Sürüm başına ayrı dosya; aynı proje altında "versions" olarak grupla
- [ ] Yarn/Mojang mappings notu README'de (26.1 geçişi için)
- [ ] Dil dosyaları tam (`en_us`, `tr_tr`), eksik anahtar yok
- [ ] Doku manifesti doğrulandı: **eksik doku = 0**, tema tint testi geçti
- [ ] `gradlew build` temiz, `-Xlint:all` uyarısı yok
- [ ] Test: tek oyunculu VR: ON/OFF, multiplayer rozet, tablet, Insert, Home
- [ ] Performans: 60 FPS'te tick başına < 0.4 ms ek yük
- [ ] Galeri görselleri (Quest kabuğu, Insert overlay, tablet, 3 tema)
- [ ] Kaynak kod bağlantısı (GitHub) + Modrinth "Source" alanı
