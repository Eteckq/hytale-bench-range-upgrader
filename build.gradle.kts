plugins {
    java
}

fun prop(name: String) = providers.gradleProperty(name).get()

group = "dev.eteck.hytale"
base.archivesName = prop("pluginName")

repositories {
    mavenCentral()
    maven("https://maven.hytale.com/release") { name = "hytale" }
}

dependencies {
    compileOnly("com.hypixel.hytale:Server:${prop("hytaleVersion")}")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.processResources {
    val values = mapOf(
        "group" to prop("pluginGroup"),
        "name" to prop("pluginName"),
        "version" to project.version.toString(),
        "description" to prop("pluginDescription"),
        "main" to prop("pluginMain"),
        "serverVersion" to prop("hytaleVersion"),
    )
    inputs.properties(values)
    filesMatching("manifest.json") { expand(values) }
}

val hytaleHome = providers.gradleProperty("hytaleHome")
    .orElse(providers.environmentVariable("APPDATA").map { "$it/Hytale" })
val gameDir = hytaleHome.map { "$it/install/release/package/game/latest" }
val devMods = layout.buildDirectory.dir("dev-mods")
val runDir = layout.projectDirectory.dir("run")

val syncDevMods = tasks.register<Sync>("syncDevMods") {
    from(tasks.jar)
    into(devMods)
}

tasks.register<JavaExec>("runServer") {
    group = "hytale"
    description = "Lance un serveur local avec le plugin (-Pdebug : débogueur sur le port 5005)"
    dependsOn(syncDevMods)

    javaLauncher = javaToolchains.launcherFor(java.toolchain)
    classpath = files(gameDir.map { "$it/Server/HytaleServer.jar" })
    mainClass = "com.hypixel.hytale.Main"
    jvmArgs("--add-opens=java.base/java.util=ALL-UNNAMED", "--enable-native-access=ALL-UNNAMED")
    if (providers.gradleProperty("debug").isPresent) {
        jvmArgs("-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=127.0.0.1:5005")
    }
    args(
        "--assets", gameDir.get() + "/Assets.zip",
        "--mods", devMods.get().asFile.path,
        "--bind", "127.0.0.1:5520",
    )
    providers.gradleProperty("serverArgs").orNull?.let { args(it.split(" ")) }

    workingDir = runDir.asFile
    standardInput = System.`in`
    doFirst { workingDir.mkdirs() }
}

tasks.register<Copy>("deployMod") {
    group = "hytale"
    description = "Copie le plugin dans les Mods du jeu, pour le tester en solo"
    from(tasks.jar)
    into(hytaleHome.map { "$it/UserData/Mods" })
    rename { "${prop("pluginName")}.jar" }
}
