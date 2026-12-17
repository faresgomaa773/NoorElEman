pluginManagement {
    repositories {
        google()
        // مرآة Maven Central على جوجل: repo.maven.apache.org بيرد 429 تحت
        // الضغط (شوف run 101). المرآة الأولى وmavenCentral() باقي كاحتياطي.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // مرآة Maven Central على جوجل: repo.maven.apache.org بيرد 429 تحت
        // الضغط (شوف run 101). المرآة الأولى وmavenCentral() باقي كاحتياطي.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }
}

rootProject.name = "NoorElEman"
include(":app")
