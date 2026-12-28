# Zxtraa Store (Android)

Aplikasi Kotlin (WebView) untuk https://traya-store.vercel.app.

## Upload dan build (Termux)

Buat dulu repository KOSONG di github.com, lalu:

    termux-setup-storage
    pkg install git unzip
    cd ~/storage/downloads
    unzip zxtraa-android.zip -d ~/zxtraa-android
    cd ~/zxtraa-android
    git init -b main
    git config user.name "Nama Kamu"
    git config user.email "email@kamu.com"
    git add .
    git commit -m "Aplikasi Android"
    git remote add origin https://github.com/USERNAME/NAMA-REPO.git
    git push -u origin main

Saat diminta password, pakai Personal Access Token GitHub (centang repo dan workflow).

Buka tab **Actions** → **Build APK** → pilih run terbaru → unduh **zxtraa-store-apk**
di bagian Artifacts, ekstrak, lalu pasang APK-nya.

## Kunci tanda tangan (wajib untuk login Google)

Tanpa ini, tiap build ditandatangani kunci sementara yang berbeda, jadi aplikasi
lama harus dihapus dulu. Buat kunci sekali saja:

    pkg install openjdk-17
    cd ~
    keytool -genkeypair -keystore app.jks -alias app -keyalg RSA -keysize 2048 -validity 10000
    base64 -w0 app.jks; echo

Di GitHub: Settings → Secrets and variables → Actions → tambahkan:

- `KEYSTORE_BASE64` : hasil perintah base64
- `KEYSTORE_PASSWORD` : password yang dibuat tadi

Simpan `app.jks` baik-baik dan jangan di-commit.

## Aktifkan login Google

1. Deploy dulu perubahan web (`zxtraa-web-login-google.zip`) ke Vercel.
2. Buat kunci tanda tangan (bagian di atas), lalu jalankan build. Di log langkah **Build**
   ada baris `SHA1:`. Salin.
3. Firebase Console → ikon gerigi → Project settings → Your apps → **Add app** → Android.
   Package name: `com.zxtraa.store`. Tempel SHA-1. (File google-services.json tidak dipakai.)
4. Authentication → Sign-in method → Google → Web SDK configuration → salin **Web client ID**.
5. Isi `googleWebClientId=` di `gradle.properties`, commit, push, lalu pasang APK barunya.
