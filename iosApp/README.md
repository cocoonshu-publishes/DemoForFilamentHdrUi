# iosApp — KMP Abilities iOS 端

## 目录内容

```
iosApp/
├── README.md                  ← 本文件
├── Configuration/
│   └── Config.xcconfig        ← 编译配置（含 framework search path）
└── iosApp/
    ├── iOSApp.swift           ← @main 入口，调用 KMP startApp()
    ├── ContentView.swift      ← SwiftUI 根视图
    ├── ComposeExampleView.swift  ← 嵌入 Compose Multiplatform 页面
    ├── NativeExampleView.swift   ← 调用 KMP 共享 controller 的 SwiftUI 原生 UI
    └── Info.plist
```

## 一次性集成步骤（首次运行前）

> 出于跨平台仓库稳定性考量，仓库**没有**直接提交 `iosApp.xcodeproj`（pbxproj 文件
> 跨 Xcode 版本会被频繁改写），改为下面 5 步在本地生成：

1. **打开 Xcode → File → New → Project... → iOS → App**
   - Product Name: `iosApp`
   - Organization Identifier: `com.kmpabilities`
   - Interface: `SwiftUI`
   - Language: `Swift`
   - **保存位置：** `<repo>/iosApp/`（与本 README 同级；会生成 `iosApp.xcodeproj`）

2. **删除 Xcode 自动生成的占位 Swift / Assets**，把本目录中已有的 4 个 Swift
   文件（`iOSApp.swift`/`ContentView.swift`/`ComposeExampleView.swift`/`NativeExampleView.swift`）
   及 `Info.plist` 拖入 Xcode Project Navigator（选 "Reference files" 不要 copy）。

   2.1 **处理 Info.plist 的两个默认坑（必做，否则会报 "has copy command from ...
       Info.plist to ... iosApp.app/Info.plist" 的 duplicate output 错）**：

   - 选 `iosApp` target → **Build Phases → Copy Bundle Resources** → 把列表里的
     `Info.plist` 选中后点 `−` 移除（只是从 Copy Resources 里拿掉，文件本身保留）。
     Xcode 新版会自动把拖进来的 `.plist` 加入 Copy Bundle Resources，而 target 又
     会用 `ProcessInfoPlistFile` 任务往 `iosApp.app/Info.plist` 写一次，于是同一
     个输出有两条命令产出，报 duplicate output。
   - 选 `iosApp` target → **Build Settings**（过滤切到 All + Combined）：
     - `Generate Info.plist File`（`GENERATE_INFOPLIST_FILE`）→ **No**
     - `Info.plist File`（`INFOPLIST_FILE`）→ 仓库这份 plist 相对 `SRCROOT`
       （即 `iosApp.xcodeproj` 所在目录）的路径，按 Xcode 默认目录结构通常是
       `iosApp/Info.plist`。

3. **把 `Configuration/Config.xcconfig` 关联到工程**（分两步，初次容易卡在第一步）

   3.1 先让 Xcode "认识"这个文件——右键 Project Navigator 的 `iosApp` 项目根节点 →
       **Add Files to "iosApp"...** → 选 `Configuration/Config.xcconfig` → 弹窗里
       **不要勾 Add to targets**，**不要勾 Copy items if needed** → Add。
       （或者：Project Editor → Info → Configurations → 点 Debug 行右侧的
       `No Configurations Set` 下拉 → `Add Configuration File...` 也能加入。）

   3.2 加入工程后，Project Editor 选中 `iosApp` 项目（不是 target）→ Info →
       Configurations → 把 Debug / Release 两行都切到刚加入的 `Config`。

   验证：target `iosApp` → Build Settings 里搜 `FRAMEWORK_SEARCH_PATHS`，
   能看到来自 xcconfig 的 `$(SRCROOT)/../shared/build/xcode-frameworks/...`。

4. **新增 Run Script 构建阶段（必须在 Compile Sources 之前）**
   选中 `iosApp` target → Build Phases → ＋ → New Run Script Phase，
   把它**拖到 Compile Sources 之上**，脚本内容：

   ```bash
   cd "$SRCROOT/.."
   ./gradlew :shared:embedAndSignAppleFrameworkForXcode
   ```

5. **链接 Shared.framework**（推荐用 linker flag，绕过 file reference 的鸡生蛋问题）

   - target `iosApp` → Build Settings → 搜 `Other Linker Flags` → 双击 → ＋ → 加一行：
     ```
     -framework Shared
     ```
   - General → Frameworks, Libraries, and Embedded Content **留空即可**——embed/sign
     由第 4 步的 Run Script (`embedAndSignAppleFrameworkForXcode`) 自身完成，重复 embed
     反而会冲突。
   - 确认 Build Settings 里 `Framework Search Paths` 含
     `$(SRCROOT)/../shared/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)`
     （由 `Configuration/Config.xcconfig` 提供）。

   > 如果你坚持要让 GUI 列出 framework，先 `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64`
   > 产出 `shared/build/bin/iosSimulatorArm64/debugFramework/Shared.framework`，
   > 然后 Add Other → Add Files → ⌘⇧G 粘贴该绝对路径加入；加入后在 File Inspector 里把
   > Location 改成 `Relative to Build Products Dir`、Path 改成 `Shared.framework`；
   > 在 Frameworks 列表里把 Embed 选项设为 **Do Not Embed**。

完成后 ⌘B 即可构建；Xcode 会自动先跑 `./gradlew :shared:embedAndSignAppleFrameworkForXcode`
产出 `Shared.framework`，再编译 Swift 链接进 App。

## 重新生成 framework

iOS 端 KSP 生成的 Lease 表会在 `:shared` 构建时一并产出。如改动了
`framework:abilityapi` 中的能力接口，需要重新执行：

```bash
./gradlew :shared:embedAndSignAppleFrameworkForXcode
```

或者直接在 Xcode 里 ⌘B（Run Script 会自动触发）。

## 故障排查

- **"Execution failed for task ':shared:checkSandboxAndWriteProtection'.  You have
  sandboxing for user scripts enabled."**：Xcode 15+ 默认把 `User Script Sandboxing`
  打开，会阻止 `embedAndSignAppleFrameworkForXcode` 写 `BUILT_PRODUCTS_DIR`。仓库
  内 `Configuration/Config.xcconfig` 已经写了 `ENABLE_USER_SCRIPT_SANDBOXING = NO`，
  只要按集成步骤 **3** 把该 xcconfig 关联到工程并切到 Debug/Release 即可。如果不
  想用 xcconfig，也可手动：`iosApp` target → Build Settings → 搜
  `User Script Sandboxing` → 设为 **No**（Debug/Release 都要改）。
- **"Target 'iosApp' has copy command from ... /Info.plist to ... iosApp.app/Info.plist"**
  / **"duplicate output file ... Info.plist"**：Xcode 把拖进来的 `Info.plist`
  自动加进了 Copy Bundle Resources，与 target 隐式的 `ProcessInfoPlistFile` 步骤
  撞车。修复见上面集成步骤 **2.1**：从 Copy Bundle Resources 移除 `Info.plist`，
  并把 `GENERATE_INFOPLIST_FILE` 设为 `No`、`INFOPLIST_FILE` 指到这份 plist。
- **"No such module 'Shared'"**：执行一次 `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64`
  确认 KMP 构建无误；检查 `Config.xcconfig` 中的 `FRAMEWORK_SEARCH_PATHS`。
- **"Lease factory not found for ..."**：iOS 启动时 `StartAppKt.startApp()` 必须最先调用一次；
  且该能力接口必须继承自 `Ability`，并被 `:foundation:libabilities:ksp` 扫到。
  执行 `./gradlew :framework:abilityapi:kspKotlinIosSimulatorArm64` 验证生成是否成功。
- **suspend 函数被 Swift 报 throws**：KMP 把 `suspend` 桥接成 Swift `async throws`，
  调用时用 `try await` 即可，见 `NativeExampleView.swift`。
