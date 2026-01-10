# Android Photo Editor (Jetpack Compose + MVVM)

Native Kotlin ile geliştirilmiş, Jetpack Compose tabanlı bir **fotoğraf düzenleme uygulaması iskeleti**. Proje; galeri/Foto Seçimi, temel ayarlamalar, filtre/preset yaklaşımı ve uygulama ayarları gibi bir editörün tipik yapı taşlarını örnekler.

## Özellikler
- Galeriden/fotoğraf seçimi (uygulama akışına göre)
- Basit düzenleme araçları (örn. parlaklık/kontrast/doygunluk)
- Filtre/preset mantığı
- Ayarlar ve kalıcı tercih saklama (DataStore)

## Teknolojiler
- Jetpack Compose, Material 3, Navigation Compose
- MVVM, Coroutines
- Hilt (DI)
- Room (yerel veri), DataStore (tercihler)
- Retrofit + OkHttp + Moshi (ağ katmanı)
- Google Play In-App Review / In-App Update
- AdMob
- Firebase (Analytics, Crashlytics, Remote Config, Messaging, App Check)

## Gereksinimler
- Android Studio (güncel stabil sürüm önerilir)
- JDK 17
- Android SDK: `compileSdk=35` / `targetSdk=35` (proje Gradle ayarlarından)

## Kurulum ve Çalıştırma
1) Projeyi Android Studio’da açın ve Gradle sync çalıştırın.
2) Firebase kullanacaksanız `app/google-services.json` dosyasını ekleyin.
3) Uygulamayı Android Studio’dan **Run** edin veya terminalden:

```bash
./gradlew :app:installDebug
```

### Firebase kullanmıyorsanız
Bu proje varsayılan olarak Firebase eklentilerini ve bağımlılıklarını içerir. Firebase yapılandırması yapmak istemiyorsanız iki seçenek var:

- `app/google-services.json` eklemeden devam etmek (bazı kurulumlarda build hata verebilir)
- Firebase’i devre dışı bırakmak: `app/build.gradle.kts` içinde `com.google.gms.google-services` ve `com.google.firebase.crashlytics` eklentilerini (plugins) ve ilgili Firebase bağımlılıklarını kaldırın.

## Build
Debug APK:

```bash
./gradlew :app:assembleDebug
```

Release APK (imzalama ayarına bağlı):

```bash
./gradlew :app:assembleRelease
```

### Release imzalama (opsiyonel)
Projede `keystore.properties` bulunursa release signing otomatik kullanılır. Örnek format:

```properties
storeFile=keystore/release.jks
storePassword=***
keyAlias=***
keyPassword=***
```

## Proje Yapısı
- Tek Android modülü: `app`
- Firebase Cloud Functions (opsiyonel): `firebase-functions/`

## Sorun Giderme
- `google-services.json is missing` hatası: `app/google-services.json` ekleyin veya Firebase eklentilerini/bağımlılıklarını devre dışı bırakın.
- Release build imzalama hataları: `keystore.properties` değerlerinin doğru dosya yolunu gösterdiğini ve keystore’un repoda bulunmadığını kontrol edin.

## Katkı
PR’ler ve issue’lar memnuniyetle karşılanır. Değişiklik yapmadan önce ilgili ekran/akış için kısa bir açıklama ve mümkünse ekran görüntüsü ekleyin.

## Notlar
- Görüntü işleme yaklaşımı basit/CPU temelli olabilir; performans için RenderEffect/GPU hızlandırma gibi yöntemler değerlendirilebilir.

## Gizlilik
Uygulamanın gizlilik metni: `privacy-policy.html`

## Lisans
Bu depoda ayrıca bir `LICENSE` dosyası yoksa, kullanım/dağıtım koşulları için proje sahibiyle iletişime geçin.
