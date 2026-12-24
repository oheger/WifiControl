/*
 * Copyright 2023-2025 Oliver Heger.
 *
 * Licensed under the Apache License, Version 2.0 (the "License")
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 * License-Filename: LICENSE
 */
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.hilt.dagger)
    alias(libs.plugins.ksp)
}

val defaultCompileSdk = providers.gradleProperty("defaultCompileSdk").get()
val defaultCompileSdkMinor = providers.gradleProperty("defaultCompileSdkMinor").get()
val defaultMinSdk = providers.gradleProperty("defaultMinSdk").get()
val defaultTargetSdk = providers.gradleProperty("defaultTargetSdk").get()
val defaultJvmTarget = providers.gradleProperty("defaultJvmTarget").get()
val javaCompileVersion = providers.gradleProperty("javaCompileVersion").get()
val jvmToolChainVersion = providers.gradleProperty("jvmToolChainVersion").get()

android {
    namespace = "com.github.oheger.wificontrol"
    compileSdk {
        version = release(defaultCompileSdk.toInt()) {
            minorApiLevel = defaultCompileSdkMinor.toInt()
        }
    }

    defaultConfig {
        applicationId = "com.github.oheger.wificontrol"
        minSdk = defaultMinSdk.toInt()
        targetSdk = defaultTargetSdk.toInt()
        versionCode = 3
        versionName = "1.0-RC1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true

        sourceCompatibility = JavaVersion.toVersion(javaCompileVersion)
        targetCompatibility = JavaVersion.toVersion(javaCompileVersion)
    }
    java {
        toolchain {
            languageVersion = JavaLanguageVersion.of(jvmToolChainVersion)
        }
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    testOptions {
        unitTests.all {
            it.useJUnitPlatform()
        }
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    implementation(project(":control"))
    implementation(project(":domain"))
    implementation(project(":persistence"))
    implementation(project(":repository"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.navigation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.compose.webview)
    implementation(libs.coroutines.android)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)

    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)

    coreLibraryDesugaring(libs.desugarJdk)

    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.androidx.test.espresso)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.junitVintage)
    testImplementation(libs.kotest.assertions)
    testImplementation(libs.kotest.runner.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.robolectric)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget(defaultJvmTarget)
        freeCompilerArgs = listOf("-opt-in=kotlin.time.ExperimentalTime")
    }
}

tasks.whenTaskAdded {
    if (name == "testReleaseUnitTest") {
        // Disable the execution of UI tests for the release flavor. Those typically fail due to missing entries for
        // test activities in the manifest.
        (this as Test).exclude("**/*UiTest.class")
    }
}
