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

## Supaya update bisa menimpa aplikasi lama (disarankan)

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
