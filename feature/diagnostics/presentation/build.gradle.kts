plugins {
    id("joycon.android.library.compose")
}

android {
    namespace = "com.joegec.joycon2android.diagnostics.presentation"
}

dependencies {
    implementation(project(":feature:diagnostics:domain"))
    implementation(project(":core:designsystem"))
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
}
