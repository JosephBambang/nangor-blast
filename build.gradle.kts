plugins {
    application
}

group = "nangorblast"
version = "0.1.0"

repositories {
    mavenCentral()
}

// JavaFX ships one jar per platform. The classifier is picked from the build machine,
// so a build only runs the GUI on the OS it was built on (fine for a course demo).
val javafxVersion = "21.0.13"
val javafxPlatform: String = run {
    val os = System.getProperty("os.name").lowercase()
    val arch = System.getProperty("os.arch").lowercase()
    val aarch = arch == "aarch64" || arch == "arm64"
    when {
        os.contains("win") -> "win"
        os.contains("mac") -> if (aarch) "mac-aarch64" else "mac"
        else -> if (aarch) "linux-aarch64" else "linux"
    }
}

dependencies {
    implementation("com.googlecode.lanterna:lanterna:3.1.5")
    implementation("org.slf4j:slf4j-api:2.0.17")
    runtimeOnly("ch.qos.logback:logback-classic:1.5.38")

    for (module in listOf("base", "graphics")) {
        implementation("org.openjfx:javafx-$module:$javafxVersion:$javafxPlatform")
    }

    testImplementation(platform("org.junit:junit-bom:6.0.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly("ch.qos.logback:logback-classic:1.5.38")
}

// Any installed JDK 21+ can build; bytecode is pinned to 21.
tasks.withType<JavaCompile>().configureEach {
    options.release = 21
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-serial"))
}

application {
    mainClass = "nangorblast.Main"
    applicationName = "nangor-blast"
    // JavaFX loads native libraries from the class path; this silences the JDK 24+ warning.
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
    workingDir = rootDir
}

tasks.test {
    useJUnitPlatform()
    // Long soak test (C-03) runs only when asked: ./gradlew test -Psoak=60
    systemProperty("soak.seconds", (findProperty("soak") ?: "2").toString())
    // Same native-access flag as the launcher, so the JavaFX renderer test (B-01) can load its DLLs.
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
