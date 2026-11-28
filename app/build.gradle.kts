plugins {
    id("org.jetbrains.kotlin.multiplatform") version "2.2.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.20" apply false
    id("com.android.application") version "9.0.1" apply false
    id("com.android.kotlin.multiplatform.library") version "9.0.1" apply false
}

val generatedQuestionsDir = layout.buildDirectory.dir("generated/source/questions/commonMain/kotlin")

tasks.register<Exec>("generateQuestionSources") {
    description = "Generates Kotlin source files for questions from the manifest.json file."
    workingDir(rootProject.projectDir.parentFile)
    commandLine(
        "python3",
        "generate_app_data.py",
        "--manifest", "data/questions/manifest.json",
        "--output", generatedQuestionsDir.get().asFile.absolutePath,
        "--android-res", layout.projectDirectory.dir("shared/src/androidMain/res").asFile.absolutePath,
    )
}

tasks.register<Copy>("syncQuestionAssets") {
    description = "Copies question assets from the data/questions directory to the shared/src/androidMain/assets/questions directory."
    from(rootProject.projectDir.parentFile.resolve("data/questions"))
    into(layout.projectDirectory.dir("shared/src/androidMain/assets/questions"))
}
