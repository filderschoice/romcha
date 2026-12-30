import java.security.MessageDigest
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.aboutlibraries)
}

// リリース署名の情報（PLAN 6章）。鍵とパスワードはリポジトリに含めない。RELEASE_STORE_FILE・RELEASE_STORE_PASSWORD・
// RELEASE_KEY_ALIAS・RELEASE_KEY_PASSWORD を Gradle プロパティ（scripts/release-build.ps1 が暗号化ファイルから
// ORG_GRADLE_PROJECT_* で渡す）から読み、無ければルートの local.properties（.gitignore 済み。移行が済むまで）から読む。
// RELEASE_STORE_FILE が無ければ release は未署名のままビルドする（配布物名に -unsigned を付けて区別する）
val localProperties =
    Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.isFile) file.inputStream().use { load(it) }
    }

fun signingValue(name: String): String? =
    providers.gradleProperty(name).orNull?.takeIf { it.isNotBlank() } ?: localProperties.getProperty(name)

// Crashlytics（BL-088）。google-services.json は公開リポジトリへ含めない（.gitignore 済み）ため、無いときは
// プラグインを適用せず Crashlytics 無効でビルドする（クローンしただけでビルドできるようにする）
val hasFirebaseConfig = file("google-services.json").isFile
if (hasFirebaseConfig) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}
// デバッグ版は applicationId が変わり、google-services.json の client（署名版の applicationId）と一致しないため、
// デバッグ版の設定の生成だけを止める（一致しないと processDebugGoogleServices が失敗する）。リリース版は変えない
if (hasFirebaseConfig) {
    tasks.configureEach { if (name == "processDebugGoogleServices") enabled = false }
}
val hasReleaseSigning = !signingValue("RELEASE_STORE_FILE").isNullOrBlank()

android {
    namespace = "io.github.filderschoice.romcha"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.filderschoice.romcha"
        minSdk = 34
        targetSdk = 36
        // versionCode は MAJOR × 10000 + MINOR × 100 + PATCH（docs/RELEASE.md 2章）
        versionCode = 10301
        versionName = "1.3.1"
        buildConfigField("boolean", "FIREBASE_ENABLED", hasFirebaseConfig.toString())
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                // 相対パスはリポジトリのルートから解決する（絶対パスはそのまま）
                storeFile = rootProject.file(signingValue("RELEASE_STORE_FILE")!!.trim())
                storePassword = signingValue("RELEASE_STORE_PASSWORD")
                keyAlias = signingValue("RELEASE_KEY_ALIAS")
                keyPassword = signingValue("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // 署名版と併存できるよう applicationId を分ける（BL-125）。同じ applicationId だと署名が違うため上書きできず、
            // 署名版を消す（設定も消える）しかなかった。クラッシュ情報はデバッグ版からは送らない
            applicationIdSuffix = ".debug"
            buildConfigField("boolean", "FIREBASE_ENABLED", "false")
        }
        release {
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    jvmToolchain(17)
}

// 配布物（PLAN 6章）: リリース APK を romcha-vX.Y.Z.apk（未署名なら romcha-vX.Y.Z-unsigned.apk）として
// build/dist へ置き、SHA-256 を同名の .sha256（sha256sum と同じ「ハッシュ  ファイル名」形式）で書き出す。
// アセット名を固定するのは Obtainium 等の GitHub 追従インストーラから取得できるようにするため
tasks.register("releaseDist") {
    group = "distribution"
    description = "リリース APK を配布用の名前で build/dist へ置き、SHA-256 を書き出す"
    dependsOn("assembleRelease")
    val apkDir = layout.buildDirectory.dir("outputs/apk/release")
    val distDir = layout.buildDirectory.dir("dist")
    val baseName = "romcha-v${android.defaultConfig.versionName}" + if (hasReleaseSigning) "" else "-unsigned"
    inputs.dir(apkDir)
    outputs.dir(distDir)
    doLast {
        val apks = apkDir.get().asFile.listFiles { file -> file.extension == "apk" }.orEmpty()
        val apk = apks.singleOrNull() ?: error("リリース APK が 1 つに定まりません: ${apks.map { it.name }}")
        val outDir = distDir.get().asFile
        outDir.deleteRecursively()
        outDir.mkdirs()
        val target = outDir.resolve("$baseName.apk")
        apk.copyTo(target)
        val digest = MessageDigest.getInstance("SHA-256").digest(target.readBytes())
        val hex = digest.joinToString("") { "%02x".format(it) }
        outDir.resolve("$baseName.apk.sha256").writeText("$hex  ${target.name}\n")
        logger.lifecycle("配布物: ${target.path}")
    }
}

dependencies {
    implementation(project(":core:chat"))
    implementation(project(":core:media"))
    implementation(project(":core:sync"))
    implementation(project(":feature:overlay"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.aboutlibraries.compose)
    // 更新確認（F-APP-02）の応答の解析。OkHttp は core:chat から api 依存で受け取る
    implementation(libs.kotlinx.serialization.json)

    // クラッシュ情報の収集（BL-088）。Analytics の依存は入れない
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    // Firebase が推移的に古い Fragment（1.3.0 未満）を引き込み、lint の InvalidFragmentVersionForActivityResult になるため明示する
    implementation(libs.androidx.fragment)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
