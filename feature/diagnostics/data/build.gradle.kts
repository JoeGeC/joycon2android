plugins {
    id("joycon.android.library")
}

android {
    namespace = "com.joegec.joycon2android.diagnostics.data"
}

dependencies {
    implementation(project(":feature:diagnostics:domain"))
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
}
