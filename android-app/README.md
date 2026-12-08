# Android 工程快速打包指南

## 环境要求
- Android Studio 2023.1.1+
- JDK 17（AS 自带）
- Android SDK 34（首次 Build 时按提示安装）

## 打包步骤
1. Android Studio → **Open** → 选择 `android-app` 目录
2. 等待 Gradle 同步（首次会下载 Gradle 8.7 与 AGP 8.5.2）
3. 若提示缺 SDK 34 → 点击安装
4. **Build → Build App Bundle(s)/APK(s) → Build APK(s)**
5. APK 产物：`app/build/outputs/apk/debug/app-debug.apk`
6. 传到手机安装即可（需开启"允许安装未知来源应用"）

## 注意事项
- 手机与电脑必须连同一 Wi-Fi，电脑同时运行后端（8081）和前端（5173）
- `MainActivity.java` 里的 `BASE_URL` 已填当前电脑局域网 IP，若换网络请修改后重新 Build
- WebView 内语音朗读（服务端合成 mp3）正常；语音输入（麦克风调用 Web Speech API）在 WebView 中不可用，请用键盘输入
