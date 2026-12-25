# Stonecutter kurulumu (opsiyonel ama önerilir)

`settings.gradle`'daki "sürüm başına modül" yaklaşımı yerine **tek Gradle projesi**
ve sürüm başına source-set istiyorsan Stonecutter bunu yapar. Aşağıdaki dosya
drop-in çalışır.

## 1) `settings.gradle.kts` (veya groovy karşılığı)

```kotlin
pluginManagement {
    repositories {
        maven("https://maven.kikugie.dev/releases")
        maven("https://maven.fabricmc.net/")
        gradlePluginPortal()
    }
}
plugins {
    id("dev.kikugie.stonecutter") version "0.6.1"
}
stonecutter {
    create(rootProject) {
        versions("1.21.10", "1.21.11")
        vcsVersion = "1.21.11"     // ana geliştirme sürümü
    }
}
rootProject.name = "lokivr"
include("core", "mc-common")
```

## 2) `stonecutter.gradle`

```groovy
plugins { id 'dev.kikugie.stonecutter' }
stonecutter.active "1.21.11"   /* [SC] */

subprojects {
    apply plugin: 'dev.kikugie.stonecutter'
    dependencies {
        minecraft "com.mojang:minecraft:${project.property('minecraft_version')}"
        mappings "net.fabricmc:yarn:${project.property('yarn_mappings')}:v2"
    }
}
```

## 3) Sürüme özel kod

```java
//? if >=1.21.11 {
/* 1.21.11 kolu: yeni API */
ConfirmLinkScreen.open(parent, url);
//?} else {
/* 1.21.10 kolu: eski API */
mc.setScreen(new ConfirmLinkScreen(ok -> mc.setScreen(parent), url, true));
//?}
```

**LokiVR'de kural:** bu yorumları `mc-common` içinde **kullanma**. Tek bir yerde
(`VersionAdapter` implementasyonları) sürüm farkı tutulur. Stonecutter sadece
adapter modüllerini tek projeye indirmek için kullanılır.
