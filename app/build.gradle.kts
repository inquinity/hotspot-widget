import java.io.ByteArrayOutputStream
import javax.inject.Inject

plugins {
    id("com.android.application")
    kotlin("android")
}

android {
    namespace = "com.altmansoftwaredesign.hotspotwidget"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.altmansoftwaredesign.hotspotwidget"
        minSdk = 31
        targetSdk = 34
        // versionCode and versionName are stamped per build; see BuildIdentityTask below.

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        viewBinding = false
    }
}

/**
 * Asks scripts/android-build-id who this build is. It runs on every build, so the
 * commit and build number are always current.
 */
abstract class BuildIdentityTask @Inject constructor(private val exec: ExecOperations) : DefaultTask() {
    @get:Internal
    abstract val repositoryRoot: DirectoryProperty

    @get:Input
    abstract val release: Property<Boolean>

    /** True when the build produces an APK or bundle: only those take a build number. */
    @get:Input
    abstract val counts: Property<Boolean>

    /** Two lines: versionCode, then versionName. */
    @get:OutputFile
    abstract val identityFile: RegularFileProperty

    init {
        outputs.upToDateWhen { false }
    }

    @TaskAction
    fun identify() {
        val root = repositoryRoot.get().asFile
        val output = ByteArrayOutputStream()
        exec.exec {
            workingDir = root
            commandLine(
                buildList {
                    add("bash")
                    add("$root/scripts/android-build-id")
                    if (release.get()) add("--release")
                    if (counts.get()) add("--count")
                }
            )
            standardOutput = output
        }
        val identity = output.toString(Charsets.UTF_8)
        identityFile.get().asFile.writeText(identity)
        logger.lifecycle("Building ${identity.lines()[1]}")
    }
}

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar { it.uppercase() }
        val producesApp = objects.property<Boolean>().convention(false)
        val identityTask = tasks.register<BuildIdentityTask>("identify${name}Build") {
            repositoryRoot.set(rootProject.layout.projectDirectory)
            release.set(variant.buildType == "release")
            counts.set(producesApp)
            identityFile.set(layout.buildDirectory.file("build-identity/${variant.name}.txt"))
        }
        gradle.taskGraph.whenReady {
            producesApp.set(
                hasTask("${project.path}:package$name") || hasTask("${project.path}:package${name}Bundle")
            )
        }
        val identity = identityTask.flatMap { it.identityFile }.map { it.asFile.readLines() }
        variant.outputs.forEach { output ->
            output.versionCode.set(identity.map { it[0].toInt() })
            output.versionName.set(identity.map { it[1] })
        }
    }
}

dependencies {
    // AndroidX Core
    implementation("androidx.core:core:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")

    // AppWidget (included in framework for API 31+)

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")

    // Lifecycle
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")

    // Material
    implementation("com.google.android.material:material:1.10.0")

    // Testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}
