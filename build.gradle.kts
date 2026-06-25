// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.compose.compiler) apply false
  alias(libs.plugins.kotlin.serialization) apply false
  alias(libs.plugins.hilt) apply false
  alias(libs.plugins.ksp) apply false
}

allprojects {
    // Redirect build directory if the property is set in gradle.properties
    // This prevents OneDrive from locking files during the build process.
    val customBuildPath = project.findProperty("org.gradle.project.buildDir") as? String
    if (!customBuildPath.isNullOrBlank()) {
        layout.buildDirectory.set(file("$customBuildPath/${project.name}"))
    }
}