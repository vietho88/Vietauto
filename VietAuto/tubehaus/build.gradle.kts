plugins {
    id("com.android.library")
    alias(libs.plugins.kotlin.compose)
    id("org.jetbrains.kotlin.plugin.serialization") version "2.5.0"
}

android {
    namespace = "app.tubehaus.android"
    compileSdk = 37
    defaultConfig { minSdk = 23 }
    sourceSets["main"].apply {
        kotlin.srcDirs("android/src/main/kotlin", "common/src", "common/jvm")
        res.srcDir("android/src/main/res")
        assets.srcDirs("common/fonts", "common/ejs", "common/sabr")
    }
    androidResources.noCompress += "ttf"
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures { compose = true }
}

kotlin.compilerOptions {
    optIn.addAll("androidx.compose.material3.ExperimentalMaterial3Api", "androidx.compose.foundation.layout.ExperimentalLayoutApi")
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.webkit:webkit:1.14.0")
    implementation(libs.media3.session)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.exoplayer.hls)
    implementation("androidx.media3:media3-exoplayer-dash:1.11.1")
    implementation("androidx.media3:media3-ui:1.11.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.11.1")
    implementation("androidx.media3:media3-datasource-cronet:1.11.1") { exclude(group = "com.google.android.gms") }
    implementation("org.chromium.net:cronet-embedded:143.7445.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:5.4.0")
    implementation("io.github.dokar3:quickjs-kt:1.0.5")
    implementation("io.coil-kt.coil3:coil-compose:3.2.0")
    implementation("com.squareup.okio:okio:3.10.2")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.2.0")
}
