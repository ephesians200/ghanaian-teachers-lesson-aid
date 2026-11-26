import java.io.File
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.ConfigurableFileCollection

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

/**
 * Build-time catalog: lists every PDF under src/main/assets/pdfs into assets/catalog.json so the
 * app does not have to walk the asset tree (AssetManager.list is very slow with thousands of files).
 */
abstract class GenerateCatalogTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val pdfFiles: ConfigurableFileCollection

    @get:Internal
    abstract val pdfRoot: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val root = pdfRoot.get().asFile
        val entries = pdfFiles.files
            .filter { it.isFile && it.name.endsWith(".pdf", ignoreCase = true) }
            .map { it.relativeTo(root).invariantSeparatorsPath to it.length() }
            .sortedBy { it.first }
        fun esc(v: String) = v.replace("\\", "\\\\").replace("\"", "\\\"")
        val json = buildString {
            append("{\"version\":1,\"files\":[")
            entries.forEachIndexed { i, (path, size) ->
                if (i > 0) append(',')
                append("{\"p\":\"").append(esc(path)).append("\",\"s\":").append(size).append('}')
            }
            append("]}")
        }
        val out = outputDir.get().asFile
        out.mkdirs()
        File(out, "catalog.json").writeText(json, Charsets.UTF_8)
    }
}

android {
    namespace = "com.prince.ghanaianteacherslessonaid"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.prince.ghanaianteacherslessonaid"
        minSdk = 24
        targetSdk = 36
        versionCode = 5
        versionName = "1.5"

        // ---- AdMob ---------------------------------------------------------------------------
        // These are Google's TEST ids: they always fill and are safe to tap. Before publishing,
        // replace every value below with your own ids from the AdMob console (see ADS_SETUP.md).
        manifestPlaceholders["admobAppId"] = "ca-app-pub-4955598430856685~3675619107"
        buildConfigField("String", "AD_BANNER", "\"ca-app-pub-4955598430856685/2445378048\"")
        buildConfigField("String", "AD_APP_OPEN", "\"ca-app-pub-4955598430856685/8819214707\"")
        buildConfigField("String", "AD_REWARDED", "\"ca-app-pub-4955598430856685/7216332307\"")
        buildConfigField("String", "AD_NATIVE", "\"ca-app-pub-4955598430856685/7562893224\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources {
        // PDFs are already compressed; storing them uncompressed makes opening them faster
        noCompress += "pdf"
    }
}

androidComponents {
    onVariants { variant ->
        val task = tasks.register<GenerateCatalogTask>(
            "generate${variant.name.replaceFirstChar { it.uppercase() }}Catalog"
        ) {
            pdfRoot.set(layout.projectDirectory.dir("src/main/assets/pdfs"))
            pdfFiles.from(fileTree("src/main/assets/pdfs") { include("**/*.pdf") })
        }
        variant.sources.assets?.addGeneratedSourceDirectory(task, GenerateCatalogTask::outputDir)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Icons (the extended icon set stopped at 1.7.8 and is no longer managed by the BOM)
    implementation("androidx.compose.material:material-icons-extended:1.7.8")

    // Ads: Google Mobile Ads (AdMob) and the consent (UMP) library
    implementation("com.google.android.gms:play-services-ads:25.5.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")

    // Force updated fragment version to resolve Play Console outdated SDK warning
    implementation(libs.androidx.fragment)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
