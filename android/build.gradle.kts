plugins {
    // Menyesuaikan dengan versi yang diminta Server Builder kamu kemarin
    id("com.android.application") version "8.10.1" apply false
    
    // 🎯 FIX: Tanpa hardcode versi agar tidak bentrok dengan SDK milik Server Builder
    id("dev.flutter.flutter-gradle-plugin") apply false
    
}

allprojects {
    repositories {
        google()
        mavenCentral()
    }
}

// 🔏 KODE ASLI KAMU (DI-PRESERVE 100%)
val newBuildDir: Directory = rootProject.layout.buildDirectory.dir("../../build").get()
rootProject.layout.buildDirectory.value(newBuildDir)

subprojects {
    val newSubprojectBuildDir: Directory = newBuildDir.dir(project.name)
    project.layout.buildDirectory.value(newSubprojectBuildDir)
}
subprojects {
    project.evaluationDependsOn(":app")
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}
