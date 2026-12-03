plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.rendya2501.clockcalendarwidget"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.rendya2501.clockcalendarwidget"
        minSdk = 31
        targetSdk = 35
        // ローカルビルドでは既定値を使い、GitHub Actionsでは -P で上書きする
        versionCode = providers.gradleProperty("appVersionCode").orElse("1").get().toInt()
        versionName = providers.gradleProperty("appVersionName").orElse("1.0.0").get()
    }

    // GitHub Actionsでは環境変数で渡された署名キーを使う。無ければデバッグ署名でビルドする
    val keystorePath: String? = System.getenv("KEYSTORE_PATH")
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (keystorePath != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        checkReleaseBuilds = false
    }
}

// KotlinはAGP 9の組み込みサポートを使う(kotlin-androidプラグインは不要)
kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

dependencies {
    // 純粋な計算(週の並び、0時の計算、祝日、都市コードなど)の単体テスト用
    testImplementation("junit:junit:4.13.2")
}
