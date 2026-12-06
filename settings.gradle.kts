pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // FitCloudPro official SDK Maven (ready for v1.2 SDK integration):
        // maven {
        //     url = uri("http://120.78.153.20:8081/repository/maven-public/")
        //     isAllowInsecureProtocol = true
        // }
    }
}

rootProject.name = "OthmaneWatch"
include(":app")
