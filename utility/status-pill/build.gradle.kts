plugins { id("com.android.library") }
android {
    namespace = "com.susobhandash.utilities.capsule"
    compileSdk = 37
    defaultConfig { minSdk = 34 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies { implementation(libs.core); implementation(libs.coroutines.android) }