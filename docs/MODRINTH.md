# Modrinth yayın kontrol listesi (uygulanmış hâli)

## Proje sayfası
- [x] İkon 512×512 — `assets/lokivr/icon.png` (procedürel üretildi)
- [x] Lisans MIT — `LICENSE`
- [x] README (kurulum, tuşlar, build, mappings notu)
- [x] Kaynak bağlantısı — `contact.sources`
- [x] Kategoriler: `adventure`, `equipment`, `game-mechanics`, `social`, `utility`
- [x] Loader: Fabric · Oyun sürümü: 1.21.11 (ve 1.21.10 ayrı dosya)
- [x] Environment: **client** (sunucuya kurulabilir, boşta durur)

## `fabric.mod.json`
- [x] `id`, `version`, `name`, `description`, `authors`, `contact`, `license`, `icon`
- [x] `environment: client`
- [x] `entrypoints.main` (server-safe) + `entrypoints.client`
- [x] `mixins` (client, refmap)
- [x] `accessWidener` (yalnızca Framebuffer alanları)
- [x] `depends`: fabricloader >=0.18.1, fabric-api, minecraft >=1.21.10 <1.22, java >=21
- [x] `suggests`: modmenu
- [x] `custom.modmenu.links`

## Kalite
- [x] Doku manifesti (`textures.json`, 47 doku) — **eksik doku yok**, fallback üretici var
- [x] 3 tema için tüm dokular üretildi (monochrome / horizon / amber)
- [x] `en_us` + `tr_tr` tam (105 anahtar), hardcoded string yok
- [x] `core` birim testleri (JSON, config, tema, filtre, labirent, hotbar)
- [x] Mixin'ler `@Inject`/`cancellable` ile dar tutuldu, `@Overwrite` yok
- [x] Paketler: `core` gölgelenir (shadow), Fabric API `modImplementation`
- [ ] Galeri görselleri (Quest kabuğu, Insert overlay, tablet, 3 tema) — oyun içinden çekilecek
- [ ] Performans ölçümü (tick başına < 0.4 ms) — cihazda doğrulanacak
- [ ] CHANGELOG ilk sürüm notu

## Yayın adımları
1. `./gradlew :mc-1.21.11:build :mc-1.21.10:build`
2. Modrinth → Create a project → "LokiVR", client-side, Fabric
3. 1.21.11 jar'ını yükle, "Versions" altında 1.21.10 dosyasını aynı projeye ekle
4. Galeri + açıklama + CHANGELOG gir, "Submit for review"
