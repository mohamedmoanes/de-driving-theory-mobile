plugins {
    id("org.jetbrains.kotlin.multiplatform") version "2.2.20" apply false
}

tasks.register<Copy>("syncQuestionAssets") {
    from(rootProject.projectDir.parentFile.resolve("data/questions"))
    into(layout.projectDirectory.dir("shared/src/androidMain/assets/questions"))
}
