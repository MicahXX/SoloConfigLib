plugins {
    // applies the remapping loom on obfuscated versions and the plain one on 26.1+
    id("dev.kikugie.loom-back-compat")
    `maven-publish`
}

version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "soloconfiglib-fabric"

val javaVersion = sc.properties["java"].toInt()

// the test mod has its own source set so none of it ends up in the lib jar,
// run it with ./gradlew :26.4-fabric:runTestmodClient
val main = sourceSets["main"]
val testmod = sourceSets.create("testmod") {
    compileClasspath += main.compileClasspath + main.output
    runtimeClasspath += main.runtimeClasspath + main.output
}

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
        register("scltest") { sourceSet(testmod) }
    }

    runs {
        register("testmodClient") {
            client()
            name = "Testmod Client"
            source(testmod)
            runDir = "../../run"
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
            "loader" to sc.properties["mod.fabric_loader_min"],
            "java" to javaVersion.toString(),
        )
        inputs.properties(props)
        filesMatching("fabric.mod.json") { expand(props) }
        exclude("META-INF/neoforge.mods.toml")
    }

    named<ProcessResources>("processTestmodResources") {
        inputs.property("version", project.version.toString())
        filesMatching("fabric.mod.json") { expand("version" to project.version.toString()) }
    }

    withType<Jar>().configureEach {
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
