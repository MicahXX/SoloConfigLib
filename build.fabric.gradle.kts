import me.modmuss50.mpp.PublishModTask

plugins {
    // applies the remapping loom on obfuscated versions and the plain one on 26.1+
    id("dev.kikugie.loom-back-compat")
    `maven-publish`
    id("me.modmuss50.mod-publish-plugin") version "2.2.1"
}

version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "soloconfiglib-fabric"

val javaVersion = sc.properties["java"].toInt()

val main = sourceSets["main"]

repositories {
    maven("https://maven.terraformersmc.com/releases/") { name = "Terraformers" }
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")
    loomx.applyMojangMappings()
    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")

    // optional: configs get a mod menu button when it's installed
    modCompileOnly("com.terraformersmc:modmenu:${sc.properties["deps.modmenu"]}") { isTransitive = false }
    modLocalRuntime("com.terraformersmc:modmenu:${sc.properties["deps.modmenu"]}") { isTransitive = false }
    // only for running in dev, older mod menu versions don't bundle the fabric api parts they need
    modLocalRuntime("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
}

loom {
    mods {
        register("soloconfiglib") { sourceSet(main) }
    }

    // one game folder for every version, the lib's own settings open from Mod Menu
    runs {
        named("client") { runDir = "../../run" }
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
            "loader" to sc.properties["mod.fabric_loader_min"],
            "java" to javaVersion.toString(),
        )
        inputs.properties(props)
        filesMatching("fabric.mod.json") { expand(props) }
        exclude("META-INF/neoforge.mods.toml")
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
            artifactId = "soloconfiglib-fabric"
            version = project.version.toString()
            from(components["java"])
        }
    }
}

val modJar = tasks.named<AbstractArchiveTask>(if (sc.current.parsed < "26.1") "remapJar" else "jar")

// quilt loads the fabric jar as it is, this only gives it its own file. It doesn't run on 26.4 yet
val quiltJar = if (sc.current.parsed < "26.4") tasks.register<Zip>("quiltJar") {
    from(zipTree(modJar.flatMap { it.archiveFile }))
    archiveBaseName = "soloconfiglib-quilt"
    archiveExtension = "jar"
    destinationDirectory = layout.buildDirectory.dir("libs")
} else null
if (quiltJar != null) tasks.assemble { dependsOn(quiltJar) }

// publish.bat uploads with this, without -Pupload it's only a test run
publishMods {
    dryRun = !providers.gradleProperty("upload").isPresent
    type = STABLE

    fun publishJar(loader: String, jar: TaskProvider<out AbstractArchiveTask>) {
        val gameVersions = sc.properties["mod.game_versions"].split(",")
        // only the newest fabric file gets the changelog
        val text = if (loader == "Fabric" && sc.versions.all { sc.current.parsed >= it.version }) rootProject.file("CHANGELOG.md").readText() else ""

        curseforge("curseforge$loader") {
            file = jar.flatMap { it.archiveFile }
            version = jar.flatMap { it.archiveVersion }
            displayName = jar.flatMap { it.archiveFileName }
            changelog = text
            modLoaders.add(loader)
            projectId = sc.properties["mod.curseforge_id"]
            accessToken = providers.gradleProperty("curseforge_token")
            minecraftVersions.addAll(gameVersions)
            javaVersions.add(JavaVersion.toVersion(javaVersion))
            client = true
            optional("modmenu")
        }
        modrinth("modrinth$loader") {
            file = jar.flatMap { it.archiveFile }
            version = jar.flatMap { it.archiveVersion }
            displayName = version.map { "SoloConfigLib $it $loader" }
            changelog = text
            modLoaders.add(loader)
            projectId = sc.properties["mod.modrinth_id"]
            accessToken = providers.gradleProperty("modrinth_token")
            minecraftVersions.addAll(gameVersions)
            environment = CLIENT_ONLY
            optional("modmenu")
        }
    }

    if (quiltJar != null) publishJar("Quilt", quiltJar)
    publishJar("Fabric", modJar)
}

tasks.withType<PublishModTask>().configureEach {
    doLast {
        logger.quiet("${if (dryRun.get()) "Ready" else "Uploaded"}: ${platform.file.get().asFile.name} (${platform.name})")
    }
}

for (site in listOf("Curseforge", "Modrinth")) {
    tasks.register("publish$site") { dependsOn(tasks.withType<PublishModTask>().matching { it.name.startsWith("publish$site") }) }
}

// fabric goes last, curseforge offers the newest file as the main download
tasks.named("publishCurseforgeFabric") {
    if (quiltJar != null) mustRunAfter("publishCurseforgeQuilt")
    mustRunAfter(":${sc.current.version}-neoforge:publishCurseforgeNeoForge")
}
