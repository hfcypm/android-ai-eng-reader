plugins {
    alias(libs.plugins.reader.android.feature)
}

android {
    namespace = "com.hfcypm.reader.feature.reader"
}

dependencies {
    // The rendering engine (pagination, tokenizer, readability) lives in core:reader.
    implementation(projects.core.reader)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
