plugins {
    // applies the remapping loom on obfuscated versions and the plain one on 26.1+
    id("dev.kikugie.loom-back-compat")
    `maven-publish`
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

// quilt loads the fabric jar as it is, this only gives it its own file. It doesn't run on 26.4 yet
if (sc.current.parsed < "26.4") {
    val quiltJar = tasks.register<Zip>("quiltJar") {
        val modJar = tasks.named<AbstractArchiveTask>(if (sc.current.parsed < "26.1") "remapJar" else "jar")
        from(zipTree(modJar.flatMap { it.archiveFile }))
        archiveBaseName = "soloconfiglib-quilt"
        archiveExtension = "jar"
        destinationDirectory = layout.buildDirectory.dir("libs")
    }
    tasks.assemble { dependsOn(quiltJar) }
}
