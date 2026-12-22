# Ali Kerem için harf ve sayı oyunu

Okul öncesi çocuklar için Türkçe harf ve sayı oyunu. Oyunun tamamı tek bir sayfadır: `index.html`.

Bölümler: Araba Yarışı, Tavşan Avı, Uzay Avcısı, Denizaltı, Robot Fabrikası, Hazine Adası ve Keşif Laboratuvarı.
Çocuğun adı, öğrendiği harfler, sayı aralığı, zorluk ve okuma sesi Ebeveyn ayarlarından değiştirilir.

## Android uygulaması

`android/` klasörü oyunu bir Android uygulamasına (APK) paketler. Uygulama internetsiz çalışır
ve sesli okumayı telefonun kendi Türkçe sesiyle yapar.

```sh
# Ubuntu'da gereken araçlar
sudo apt install aapt zipalign apksigner android-sdk-platform-23 dalvik-exchange default-jdk
android/build.sh            # android/build/ali-kerem-oyun.apk
WITH_PHOTO=1 android/build.sh   # sürücü fotoğrafını (face.jpg) da ekler
```

`face.jpg` (sürücü fotoğrafı) bu depoda yoktur; o yüzden depodan derlenen uygulamada yarış arabasında
çizgi film yüzü görünür.
