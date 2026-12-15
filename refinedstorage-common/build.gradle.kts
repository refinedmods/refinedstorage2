plugins {
    id("com.refinedmods.refinedarchitect.common")
}

repositories {
    exclusiveContent {
        forRepository {
            maven { url = uri("https://maven.ryanhcode.dev/releases") }
        }
        filter {
            includeGroup("dev.ryanhcode.sable-companion")
        }
    }
}

refinedarchitect {
    common()
    testing()
    javadoc()
    publishing {
        maven = true
    }
}

base {
    archivesName.set("refinedstorage-common")
}

dependencies {
    api(sableCompanion.common)
    api(project(":refinedstorage-common-api"))
    api(project(":refinedstorage-core-api"))
    api(project(":refinedstorage-resource-api"))
    api(project(":refinedstorage-storage-api"))
    api(project(":refinedstorage-network-api"))
    api(project(":refinedstorage-network"))
    api(project(":refinedstorage-query-parser"))
    testImplementation(libs.junit.api)
    testImplementation(libs.junit.params)
    testImplementation(libs.assertj)
    testImplementation(libs.equalsverifier)
    testRuntimeOnly(libs.junit.engine)
}
