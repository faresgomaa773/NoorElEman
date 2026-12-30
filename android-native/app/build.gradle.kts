plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val playBuild = providers.gradleProperty("playBuild").orNull == "true"
val googleClient = providers.environmentVariable("NOOR_GOOGLE_WEB_ID").orElse(providers.gradleProperty("noorGoogleWebId")).orNull.orEmpty()
if (playBuild) require(googleClient.endsWith(".apps.googleusercontent.com"))

android {
    namespace = "site.nooreleman.app"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "site.nooreleman.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 10
        versionName = "0.10.0"
        resValue("string", "google_web_id", googleClient.ifEmpty { "disabled" })
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // مفتاح الديبج بيتستخدم لتوقيع نسخة التكامل عشان تتثبت على تليفون عادي.
    // ده فرع بناء/تجربة مش نشر، والريبو مفيهوش keystore.
    signingConfigs {
        if (playBuild) create("playUpload") {
            storeFile = file(providers.environmentVariable("NOOR_UPLOAD_FILE").get())
            storePassword = providers.environmentVariable("NOOR_STORE_PASSWORD").get()
            keyAlias = providers.environmentVariable("NOOR_UPLOAD_ALIAS").get()
            keyPassword = providers.environmentVariable("NOOR_KEY_PASSWORD").get()
        }
        val debugKeystore = File(System.getProperty("user.home"), ".android/debug.keystore")
        if (debugKeystore.exists()) {
            create("integrationDebugKey") {
                storeFile = debugKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            // R8: تقليل حجم الـAPK (القاعدة بتاعت المشروع قبل الـAAB).
            // القواعد الصريحة في proguard-rules.pro، والاختبارات بتتشغّل على
            // variant الـrelease كمان (testReleaseUnitTest).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (playBuild) signingConfig = signingConfigs.getByName("playUpload")
            else signingConfigs.findByName("integrationDebugKey")?.let { signingConfig = it }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        resValues = true
        compose = true
    }

    testOptions {
        unitTests {
            // اختبارات Compose بتشتغل على الـJVM عن طريق Robolectric،
            // فمحتاجة الموارد والمانيفست.
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = "2048m"
                it.inputs.property("mushafRenderShard", providers.environmentVariable("MUSHAF_RENDER_SHARD").orElse("smoke"))
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("com.google.android.gms:play-services-auth:21.3.0")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.material.icons.core)
    implementation(libs.navigation.compose)
    debugImplementation(libs.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.compose.ui.test.manifest)
}


// لقطات شاشة المواقيت بتتولّد من PrayerScreenRenderTest جوّه ci-results/ على
// مستوى الريبو، وخطوة صارمة في CI بتفشل لو الصور ناقصة. المجلد لازم يكون
// output للتاسك: من غيره أي cache hit أو UP-TO-DATE بيمنع تنفيذ الاختبار،
// فالصور مش بتتكتب، والجوب بيفضل شكله أخضر لأن XML النتائج جاي من الكاش.
tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    outputs.dir(file("../../ci-results"))
}
