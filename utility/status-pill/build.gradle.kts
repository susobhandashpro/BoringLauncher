plugins { id("com.android.library"); alias(libs.plugins.kotlin.compose) }
android {
    namespace = "com.susobhandash.utilities.capsule"
    compileSdk = 37
    defaultConfig { minSdk = 34 }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies {
    implementation(libs.core)
    implementation(libs.coroutines.android)
    implementation(libs.lifecycle.runtime)
    implementation("androidx.savedstate:savedstate-ktx:1.3.2")
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.animation)
    implementation(libs.material3)
    implementation(libs.material.icons)
    testImplementation(libs.junit)
}