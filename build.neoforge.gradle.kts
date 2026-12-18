import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService
import me.modmuss50.mpp.PublishModTask

plugins {
    id("net.neoforged.moddev") version "2.0.150"
    `maven-publish`
    id("me.modmuss50.mod-publish-plugin") version "2.2.1"
}

version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "soloconfiglib-neoforge"

val javaVersion = sc.properties["java"].toInt()

neoForge {
    version = sc.properties["deps.neoforge"]

    mods {
        register("soloconfiglib") {
            sourceSet(sourceSets.main.get())
        }
    }

    runs {
        register("client") {
            client()
            gameDirectory = rootProject.file("run/neoforge")
        }
    }
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release = javaVersion
    }

    processResources {
        val props = mapOf(
            "version" to project.version.toString(),
            "minecraft" to sc.properties["mod.mc_compat"],
        )
        inputs.properties(props)
        filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
        exclude("fabric.mod.json")
    }

    // moddev reads the sources before stonecutter has written them otherwise
    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    withType<Jar>().configureEach {
        if (sc.current.version == "26.4") archiveVersion = "${project.version}.x"
        from(rootProject.file("LICENSE.txt")) { rename { "${it}_soloconfiglib" } }
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            groupId = "me.micahcode"
            artifactId = "soloconfiglib-neoforge"
            version = project.version.toString()
            from(components["java"])
        }
    }
}

// publish.bat uploads with this, without -Pupload it's only a test run
publishMods {
    dryRun = !providers.gradleProperty("upload").isPresent
    type = STABLE
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG.md")).asText

    fun publishJar(loader: String, jar: TaskProvider<out AbstractArchiveTask>) {
        val gameVersions = sc.properties["mod.game_versions"].split(",")

        curseforge("curseforge$loader") {
            file = jar.flatMap { it.archiveFile }
            version = jar.flatMap { it.archiveVersion }
            displayName = jar.flatMap { it.archiveFileName }
            modLoaders.add(loader)
            projectId = sc.properties["mod.curseforge_id"]
            accessToken = providers.gradleProperty("curseforge_token")
            minecraftVersions.addAll(gameVersions)
            javaVersions.add(JavaVersion.toVersion(javaVersion))
            client = true
        }
        modrinth("modrinth$loader") {
            file = jar.flatMap { it.archiveFile }
            version = jar.flatMap { it.archiveVersion }
            displayName = version.map { "SoloConfigLib $it $loader" }
            modLoaders.add(loader)
            projectId = sc.properties["mod.modrinth_id"]
            accessToken = providers.gradleProperty("modrinth_token")
            minecraftVersions.addAll(gameVersions)
            environment = CLIENT_ONLY
        }
    }

    publishJar("NeoForge", tasks.jar)
}

tasks.withType<PublishModTask>().configureEach {
    doLast {
        logger.quiet("${if (dryRun.get()) "Ready" else "Uploaded"}: ${platform.file.get().asFile.name} (${platform.name})")
    }
}

for (site in listOf("Curseforge", "Modrinth")) {
    tasks.register("publish$site") { dependsOn(tasks.withType<PublishModTask>().matching { it.name.startsWith("publish$site") }) }
}
