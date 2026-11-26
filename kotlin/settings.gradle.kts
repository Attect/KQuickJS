// 插件仓库配置：优先 Gradle Plugin Portal，解析失败时回退 Maven Central。
// 两个插件标记（org.jetbrains.kotlin.jvm / org.graalvm.buildtools.native）
// 在 Maven Central 均有发布，可避免 Plugin Portal 单点临时故障导致 CI 失败。
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "kquickjs"
