plugins {
    alias(libs.plugins.reader.android.library)
    alias(libs.plugins.reader.hilt)
}

android {
    namespace = "com.hfcypm.reader.core.data"
}

dependencies {
    api(projects.core.domain)
    // Infrastructure for repository implementations: persistence, preferences and networking.
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    implementation(projects.core.network)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(projects.core.testing)
}
