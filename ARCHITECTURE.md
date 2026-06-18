# KMP Abilities 三层架构脚手架方案

本文档描述 `KmpAbilitiesApp` 工程的整体架构与各模块职责。脚手架代码本身按本方案落地，
后续团队新增业务模块/能力实现都应遵循此约束。

---

## 1. 总体目录结构

```
KmpAbilitiesApp/
├── settings.gradle.kts                # 注册所有子模块、配置仓库
├── build.gradle.kts                   # 根工程配置
├── gradle.properties
├── gradle/
│   ├── libs.versions.toml             # 统一版本目录
│   └── wrapper/
├── gradlew / gradlew.bat
│
├── build-logic/                       # convention plugins（强制业务隔离 + 复用构建配置）
│   └── convention/src/main/kotlin/
│       ├── KmpLibraryConventionPlugin.kt        # KMP 库通用配置
│       ├── KmpComposeConventionPlugin.kt        # KMP + Compose MP
│       ├── AndroidLibraryConventionPlugin.kt    # 纯 Android 库（Service / Provider）
│       └── BusinessModuleConventionPlugin.kt    # 业务模块依赖白名单校验
│
├── app/                               # Android 应用壳子（唯一聚合点）
├── shared/                            # iOS XCFramework 聚合 module
├── iosApp/                            # iOS Xcode 工程（首次按 iosApp/README.md 步骤本地生成）
│
├── business/                          # 业务层（容器目录，无代码）
│   ├── composeexamplepage/            # ① Compose Multiplatform 页面
│   ├── nativeexamplepage/             # ② 原生 UI per platform 页面
│   ├── exampleservice/                # ③ Service 类业务（纯 Android library）
│   └── exampleprovider/               # ④ ContentProvider 类业务（纯 Android library）
│
├── framework/                         # 能力层（容器目录，无代码）
│   ├── abilityapi/                    # 公开能力 API（DataAbility / CachingAbility / DecodingAbility）
│   ├── dataability/                   # data 能力实现（KMP）
│   ├── cachingability/                # caching 能力实现（KMP）
│   └── decodingability/               # decoding 能力实现（KMP）
│
└── foundation/                        # 基础层（容器目录，无代码）
    ├── libabilities/                  # 能力管理库聚合（目录容器，非 Gradle module）
    │   ├── runtime/                   # KMP：Ability/AbilityRegistry/Lifecycle/Lease...
    │   └── ksp/                       # KSP processor：iOS Lease 编译期生成
    └── logger/                        # 示例 SDK 库（KMP 三源码集）
```

---

## 2. 三层依赖关系（强制约束）

```mermaid
flowchart TD
    app["app (Android)"]
    iosApp["iosApp (iOS)"]
    shared["shared (XCFramework 聚合)"]

    subgraph business [业务层 - 模块互相不可见]
        composepage[composeexamplepage]
        nativepage[nativeexamplepage]
        svc[exampleservice]
        prov[exampleprovider]
    end

    subgraph framework [能力层]
        api[abilityapi]
        data[dataability]
        cache[cachingability]
        decode[decodingability]
    end

    subgraph foundation [基础层]
        subgraph libabilitiesGroup ["libabilities (聚合目录)"]
            libabilities["libabilities:runtime"]
            libabilitiesKsp["libabilities:ksp"]
        end
        logger[logger]
    end

    app --> composepage
    app --> nativepage
    app --> svc
    app --> prov
    app --> data
    app --> cache
    app --> decode
    app --> libabilities

    iosApp --> shared
    shared --> composepage
    shared --> nativepage
    shared --> data
    shared --> cache
    shared --> decode
    shared --> libabilities

    composepage --> api
    composepage --> libabilities
    nativepage --> api
    nativepage --> libabilities
    svc --> api
    svc --> libabilities
    prov --> api
    prov --> libabilities

    api --> libabilities
    data --> api
    data --> libabilities
    cache --> api
    cache --> libabilities
    decode --> api
    decode --> libabilities

    api -. "ksp(...)" .-> libabilitiesKsp

    composepage --> logger
    nativepage --> logger
    data --> logger
    cache --> logger
    decode --> logger
```

### 约束要点

- 业务模块**只允许**依赖 `:framework:abilityapi`、`:foundation:libabilities:runtime` 与其他
  `:foundation:*` 库；**禁止**依赖 `:framework:*ability` 实现模块或其他业务模块。
- 业务模块通过 `AbilityRegistry.acquire<DataAbility>()` 直接获取能力实例（类型为
  `DataAbility?`），调用方负责 `close()` 或 `use { }` 释放；GC 兜底自动释放（Android）。
- 能力实现模块只依赖 `:framework:abilityapi`、`:foundation:libabilities:runtime`、`:foundation:*`。
- `:foundation:libabilities:ksp` 不作为运行时依赖，仅在 `:framework:abilityapi` 通过 `ksp(...)` 配置参与编译。
- 由 `BusinessModuleConventionPlugin` 在 Gradle configuration 阶段校验依赖白名单，违规即 build 失败。

---

## 3. 能力管理机制（foundation:libabilities）

### 3.1 核心 API（commonMain）

```kotlin
/** 所有能力的根接口；close() 默认空实现，运行时由 Lease 覆盖 */
interface Ability : AutoCloseable {
    override fun close() {}
}

// ----- 启动策略 -----
sealed interface StartupStrategy {
    data object OnDemand : StartupStrategy
    data class DelayedAfterStart(val delay: Duration) : StartupStrategy
}

// ----- 关闭策略 -----
sealed interface ShutdownStrategy {
    data object Resident : ShutdownStrategy
    data class IdleTimeout(val delay: Duration) : ShutdownStrategy
}

// ----- 描述符（注册时只描述，不创建实例） -----
class AbilityDescriptor<T : Ability>(
    val abilityClass: KClass<T>,
    val factory: suspend () -> T,
    val onDispose: suspend (T) -> Unit = {},
    val startup: StartupStrategy = StartupStrategy.OnDemand,
    val shutdown: ShutdownStrategy = ShutdownStrategy.IdleTimeout(30.seconds),
)

object AbilityRegistry {
    fun <T : Ability> register(descriptor: AbilityDescriptor<T>)
    suspend fun <T : Ability> acquireByClass(clazz: KClass<T>): T?
    suspend fun <T : Ability> requireAcquireByClass(clazz: KClass<T>): T
}

/** 业务侧主用 API：reified 泛型，零样板 */
suspend inline fun <reified T : Ability> AbilityRegistry.acquire(): T? =
    acquireByClass(T::class)

suspend inline fun <reified T : Ability> AbilityRegistry.requireAcquire(): T =
    requireAcquireByClass(T::class)
```

### 3.2 业务侧使用形态

```kotlin
// 用法 1：直接持有
val data: DataAbility? = AbilityRegistry.acquire<DataAbility>()
data?.loadData("123")
data?.close()

// 用法 2：use 块（推荐）
AbilityRegistry.acquire<DataAbility>()?.use { it.loadData("123") }

// 用法 3：必选能力
AbilityRegistry.requireAcquire<LoggerAbility>().use { it.log("hi") }

// 用法 4：长生命周期持有（VM/Activity）
class HomeViewModel : ViewModel() {
    private var data: DataAbility? = null
    init { viewModelScope.launch { data = AbilityRegistry.acquire<DataAbility>() } }
    override fun onCleared() { data?.close() }
}
```

> 注：`data` 的静态类型就是 `DataAbility`，IDE 补全/跳转完整。运行时它是一个 **Lease 实例**——
> 实现了 `DataAbility` 接口，把业务方法委托到单例真身，把 `close()` 拦截为"引用计数 -1"。

### 3.3 Lease 机制

```mermaid
flowchart LR
    caller[业务调用方]
    lease["DataAbilityLease<br/>(实现 DataAbility)"]
    real["DataAbilityImpl<br/>(单例真身)"]
    refcount["AbilityRegistry<br/>refCount"]

    caller -- "acquire&lt;DataAbility&gt;()" --> lease
    lease -- "业务方法 by 委托转发" --> real
    lease -- "close()" --> refcount
    lease -. "GC 时 Cleaner 兜底" .-> refcount
```

- **Android**：`acquireByClass` 内部用 `java.lang.reflect.Proxy.newProxyInstance(T 接口, ...)`
  动态生成 Lease，能力作者零代码。GC 兜底由 `PhantomReference + ReferenceQueue` 实现。
- **iOS / Native**：`foundation:libabilities:ksp` KSP processor 在编译期扫描所有继承
  `Ability` 的接口（位于 `framework:abilityapi`），为 iosMain 自动生成：
  - `${T.simpleName}Lease` 类（用 Kotlin `by` 委托业务方法、覆写 `close()`
    调用 `onRelease`，并内嵌 `private val cleaner = kotlin.native.ref.createCleaner(...)`
    字段承担 GC 兜底）。
  - 自注册函数 `registerXxxLease()`。
  - 顶层聚合函数 `initGeneratedLeases()`，由 `shared:startApp()` 在 iOS 启动时调用一次。
- 能力作者视角：只写 `interface DataAbility : Ability` 和 `class DataAbilityImpl : DataAbility`，
  Lease 与表全自动生成。

### 3.4 Startup / Shutdown 状态机

```mermaid
stateDiagram-v2
    [*] --> Registered: register(descriptor)
    Registered --> ScheduledStart: DelayedAfterStart 延时到
    Registered --> Creating: acquire() & OnDemand
    ScheduledStart --> Creating: 延时到达 或 acquire() 抢先
    Creating --> Active: factory() 完成
    Active --> Active: acquire/release (refCount 变化)
    Active --> Closing: refCount==0 & IdleTimeout 到期
    Active --> Active: refCount==0 & Resident（保持）
    Closing --> Active: 窗口内 acquire() 取消关闭
    Closing --> Registered: onDispose 完成（实例销毁，描述符保留）
```

### 3.5 启动注册示例

Android 端 `KmpAbilitiesApplication.onCreate()`：

```kotlin
AbilityRegistry.register(AbilityDescriptor(
    abilityClass = DataAbility::class,
    factory = { DataAbilityImpl() },
    startup = StartupStrategy.DelayedAfterStart(5.seconds),
    shutdown = ShutdownStrategy.IdleTimeout(60.seconds),
))
AbilityRegistry.register(AbilityDescriptor(
    abilityClass = CachingAbility::class,
    factory = { CachingAbilityImpl() },
    startup = StartupStrategy.OnDemand,
    shutdown = ShutdownStrategy.Resident,
))
// 注册阶段不创建任何实例
```

iOS 端在 `iOSApp.init` 中调用 `StartAppKt.startApp()`，内部先调用生成的
`initGeneratedLeases()` 再做同样的描述符注册。

---

## 4. 各模块技术栈

| 模块 | 类型 | 插件 / 关键点 |
|---|---|---|
| `:foundation:libabilities:runtime` | KMP 库 | `kmpabilities.kmp.library`；commonMain 提供 Ability/AbilityRegistry/生命周期/Lease 抽象；androidMain 用 JVM Proxy + PhantomReference；iosMain 用 LeaseFactoryRegistry + 自旋锁 |
| `:foundation:libabilities:ksp` | KSP processor | `kotlin("jvm")` + symbol-processing-api + kotlinpoet；扫描 `: Ability` 接口生成 iOS Lease 类 + LeaseFactoryTable |
| `:foundation:logger` | KMP 库 | 三源码集示例（android.util.Log / NSLog） |
| `:framework:abilityapi` | KMP common-only | `kmpabilities.kmp.library` + `ksp`；纯接口（`: Ability`）、DTO、常量；零三方运行时依赖 |
| `:framework:dataability` / `cachingability` / `decodingability` | KMP 库 | 三源码集；commonMain 通用逻辑 + 平台 expect/actual 演示 |
| `:business:composeexamplepage` | KMP + Compose MP | `kmpabilities.kmp.compose` + `kmpabilities.business.module`；commonMain @Composable，androidMain Activity 包装，iosMain ComposeUIViewController |
| `:business:nativeexamplepage` | KMP | `kmpabilities.kmp.library` + `kmpabilities.business.module`；commonMain Controller + expect 钩子；androidMain Activity（纯原生 View）、iosMain 暴露工厂供 SwiftUI 使用 |
| `:business:exampleservice` / `exampleprovider` | 纯 Android library | `kmpabilities.android.library` + `kmpabilities.business.module`；只在 Android 端编译 |
| `:app` | Android 应用 | `com.android.application` + Compose；唯一聚合点；Application 中注册全部能力描述符 |
| `:shared` | KMP 伞 framework | KMP；iosX64/iosArm64/iosSimulatorArm64 三 target；export 业务/能力 API 给 SwiftUI；commonMain `startApp()` 入口 |

---

## 5. 版本基线（`gradle/libs.versions.toml`）

- Kotlin **2.0.21**（K2 + Compose Compiler Plugin 已内置）
- KSP **2.0.21-1.0.28**
- AGP **8.5.2**，compileSdk **35**，minSdk **24**
- Compose Multiplatform **1.7.0**
- kotlinx.coroutines **1.9.0**
- KotlinPoet **1.18.1**

> 实际构建需 **JDK 17+**。如本机仍是 JDK 1.8，请先升级（推荐 Temurin 17 / 21）。

---

## 6. 后续扩展指引

### 6.1 新增一个能力

1. 在 `:framework:abilityapi` 对应 package 下新建 `interface XxxAbility : Ability`，
   定义业务方法、DTO、常量。
2. 新建 KMP 模块 `:framework:xxxability` 实现该接口：
   ```kotlin
   class XxxAbilityImpl : XxxAbility { ... }
   ```
3. 在 `:app` 的 Application 与 `:shared` 的 `startApp()` 中注册描述符。
4. iOS 端会自动通过 KSP 生成 `XxxAbilityLease` 与注册表条目，无需手写。

### 6.2 新增一个业务模块

1. 创建 `business/myfeature/` 目录与 `build.gradle.kts`：
   - 若是 Compose 页面：apply `kmpabilities.kmp.compose` + `kmpabilities.business.module`。
   - 若是原生 UI 页面：apply `kmpabilities.kmp.library` + `kmpabilities.business.module`。
   - 若是纯 Android Service/Provider：apply `kmpabilities.android.library` + `kmpabilities.business.module`。
2. 在 `settings.gradle.kts` 增加 `include(":business:myfeature")`。
3. 在 `:app` 的 `dependencies` 中显式引用；这是业务模块进入运行时的唯一通道。
4. 业务代码内通过 `AbilityRegistry.acquire<...>()` 拿能力——**不要**直接依赖
   `:framework:*ability` 实现模块，convention plugin 会在配置阶段拦截。

### 6.3 后续可补强项（脚手架未实现，向后兼容）

- **独立子进程能力（Android）**：需要时新增 `interface RemoteAbility : Ability`、
  `sealed interface ProcessStrategy { object MainProcess; data class IsolatedProcess(val processName: String) }`、
  以及 `:framework:ipc` 模块（AIDL + RemoteAbilityHostService）。当前 API 形态对此完全前向兼容。
- **KSP 编译期校验**：可扩展 processor，对未声明 `Ability` 的接口在使用 `AbilityRegistry.acquire`
  时报错；或对 `IsolatedProcess` 的 `: RemoteAbility` 约束做编译期检查。
- **能力级别 metrics / 诊断面板**：在 `:foundation:libabilities:runtime` 上层扩展。

---

## 7. 关键文件速查

| 关注点 | 文件 |
|---|---|
| 能力根接口 | `foundation/libabilities/runtime/src/commonMain/.../Ability.kt` |
| 启动 / 关闭策略 | `foundation/libabilities/runtime/src/commonMain/.../lifecycle/*.kt` |
| AbilityRegistry | `foundation/libabilities/runtime/src/commonMain/.../registry/AbilityRegistry.kt` |
| Android Lease（JVM Proxy） | `foundation/libabilities/runtime/src/androidMain/.../lease/Lease.android.kt` |
| iOS Lease 入口（查 LeaseFactoryRegistry） | `foundation/libabilities/runtime/src/iosMain/.../lease/Lease.ios.kt` |
| KSP 生成器 | `foundation/libabilities/ksp/src/main/kotlin/.../AbilityLeaseProcessor.kt` |
| 业务模块白名单校验 | `build-logic/convention/src/main/kotlin/BusinessModuleConventionPlugin.kt` |
| Android 启动注册 | `app/src/main/kotlin/.../KmpAbilitiesApplication.kt` |
| iOS 启动注册入口 | `shared/src/commonMain/kotlin/.../StartApp.kt` |
| iOS 工程集成步骤 | `iosApp/README.md` |
