plugins {
    alias(libs.plugins.reader.android.feature)
}

android {
    namespace = "com.hfcypm.reader.feature.mine"
}

dependencies {
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
