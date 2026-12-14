# Did+VPN — Android (SoftEther / OpenVPN client)

Jetpack Compose অ্যাপ, প্রিমিয়াম ডার্ক গ্লাস UI সহ।

## GitHub দিয়ে APK বানানোর নিয়ম
1. GitHub-এ নতুন repository খুলুন (যেমন `DidPlusVPN`)।
2. এই ফোল্ডারের সব ফাইল push করুন:
   ```bash
   git init && git add . && git commit -m "Initial commit"
   git branch -M main
   git remote add origin https://github.com/<your-user>/DidPlusVPN.git
   git push -u origin main
   ```
3. repository-র **Actions** ট্যাবে `Build Android APK` workflow নিজে থেকে চলবে (বা **Run workflow** চাপুন)।
4. বিল্ড শেষ হলে run-এর নিচে **Artifacts → DidPlusVPN-debug-apk** থেকে APK ডাউনলোড করুন।

### Signed release APK (ঐচ্ছিক)
Settings → Secrets and variables → Actions-এ যোগ করুন: `KEYSTORE_BASE64` (`base64 my-upload-key.jks`), `STORE_PASSWORD`, `KEY_PASSWORD` (key alias: `upload`)।

## লোকাল বিল্ড
Android Studio-তে খুলুন (JDK 21, Gradle 9.3.1) অথবা `gradle :app:assembleDebug`।
লোকালে `debug.keystore` লাগবে — workflow-র keytool কমান্ডটি দেখুন।
