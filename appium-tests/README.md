# 老年数字素养学习系统 — Appium 自动化测试框架

基于 **Python + Appium 2 (UiAutomator2) + pytest + Allure + Page Object** 构建的 Android App 自动化测试框架。

> **说明**：被测 App（`elderly-study-app-debug.apk`）为 Android WebView 套壳 H5（Vue + Vant）应用：
> - `appPackage`: `com.elderly.study`
> - `appActivity`: `com.elderly.app.MainActivity`
> - 默认前端地址：`http://10.0.2.2:5173/`（Android 模拟器访问宿主机 Vite/前端服务）

---

## 一、目录结构

```text
appium-tests/
├── README.md                 # 使用说明与环境配置指南
├── requirements.txt          # Python 依赖（兼容 Python 3.9+）
├── pytest.ini                # pytest 配置（marker、Allure 输出等）
├── run.py                    # 一键运行入口（支持 -m / -k / --reruns + 自动生成 Allure 报告）
├── .gitignore                # 忽略 reports/logs/screenshots 等运行产物
├── config/
│   ├── config.yaml           # Appium 服务、设备能力、超时与测试账号配置
│   └── settings.py           # 读取配置并支持环境变量覆盖、路径常量管理
├── core/
│   ├── driver_factory.py     # UiAutomator2Options 与 WebDriver 工厂
│   ├── base_page.py          # Page Object 基类（显式等待、滑动、截图、Context 切换等）
│   └── logger.py             # loguru 日志配置（控制台 + 按日滚动文件）
├── pages/
│   ├── login_page.py         # 登录页对象
│   └── home_page.py          # 首页对象
├── data/
│   └── login_data.yaml       # 登录表单参数化测试数据
├── utils/
│   └── yaml_util.py          # YAML 读取工具
└── testcases/
    ├── conftest.py           # driver/页面 fixture 与失败自动截图 hook
    ├── test_smoke.py         # 冒烟测试（App 启动、登录页加载）
    └── test_login.py         # 登录测试（必填校验 + 正常登录示例）
```

---

## 二、环境准备

1. **Python 3.9+**（已验证兼容 Python 3.9.12）
   ```powershell
   cd appium-tests
   python -m pip install -r requirements.txt
   ```
2. **JDK 11/17** 与 **Android SDK**（确保 `adb` 在 `PATH` 中，并配置 `ANDROID_HOME`）
   ```powershell
   adb devices
   ```
3. **Node.js (LTS)** 与 **Appium 2 + UiAutomator2 驱动**
   ```powershell
   npm install -g appium
   appium driver install uiautomator2
   appium -v
   ```
4. **Allure CLI（可选，用于生成 HTML 报告）**
   - 安装后可通过 `allure --version` 验证。
5. **启动被测前端与后端服务**
   - 默认模拟器访问 `http://10.0.2.2:5173/`，运行用例前请确保前端开发服务与后端服务已启动，且测试账号在数据库中存在。

---

## 三、启动与运行

1. **启动模拟器或连接真机**，确认 `adb devices` 显示 `device`。
2. **启动 Appium Server**（新开终端）：
   ```powershell
   appium --address 127.0.0.1 --port 4723
   ```
3. **运行测试**：
   ```powershell
   cd appium-tests
   # 仅检查用例收集（无需真机/Appium）
   python -m pytest --collect-only -q

   # 运行全部用例（通过一键脚本并尝试生成 Allure 报告）
   python run.py

   # 仅运行冒烟测试
   python run.py -m smoke

   # 仅运行登录测试并开启失败重试
   python run.py -m login --reruns 1
   ```
4. **通过环境变量覆盖配置**（CI 或切换设备/账号时无需改 `config.yaml`）：
   - `APPIUM_SERVER`：Appium 服务地址（默认 `http://127.0.0.1:4723`）
   - `DEVICE_NAME`：设备名/UDID（默认 `emulator-5554`）
   - `APP_PATH`：APK 路径（默认 `../elderly-study-app-debug.apk`）
   - `TEST_USERNAME` / `TEST_PASSWORD`：正常登录用例使用的测试账号与密码

---

## 四、关于 NATIVE_APP 与 WEBVIEW 模式

当前 `MainActivity.java` **未**调用 `WebView.setWebContentsDebuggingEnabled(true)`，因此 Appium 默认无法列出或切换到 `WEBVIEW_com.elderly.study` context。

- **当前默认策略（NATIVE_APP）**：使用 UiAutomator2 通过 Android 可访问性树（`UiSelector().text(...)`、`android.widget.EditText` 等）定位 WebView 内的渲染元素，**无需改动 App 代码**。首次真机/模拟器运行时，建议使用 **Appium Inspector** 检查页面树并微调 `pages/` 中的定位器。
- **如需切换为 WEBVIEW 模式（使用 CSS / DOM XPath 定位）**：
  1. 在 `android-app` 的 debug 构建中（例如 `MainActivity.onCreate` 内）添加：
     ```java
     if (BuildConfig.DEBUG) {
         WebView.setWebContentsDebuggingEnabled(true);
     }
     ```
  2. 重新打包 debug APK；
  3. 确保 Appium 有匹配设备 WebView 版本的 chromedriver（可启动时加 `--allow-insecure chromedriver_autodownload`）；
  4. 在页面对象中调用 `BasePage.switch_to_webview()` 即可切入 H5 DOM，操作结束后调用 `switch_to_native()` 切回原生上下文。
