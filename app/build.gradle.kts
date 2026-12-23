plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.rayneo.lanternwake"
    compileSdk = 35
    defaultConfig { applicationId = "com.rayneo.lanternwake"; minSdk = 29; targetSdk = 35; versionCode = 1; versionName = "1.0"; ndk { abiFilters += "arm64-v8a" } }
    // The build for the glasses: optimised, and signed with this Mac's debug key so it installs over the other one
    buildTypes { release { isMinifyEnabled = false; signingConfig = signingConfigs.getByName("debug") } }
    lint { checkReleaseBuilds = false }
    buildFeatures { buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests.isReturnDefaultValues = true }
}
base { archivesName.set("Lanternwake") }
// -Pfilm=1 adds the Mac-side camera, which runs the app's own renderer. See tools/look.sh
val film = project.hasProperty("film")
if (film) android.sourceSets.getByName("test").java.srcDir("src/film/java")
tasks.withType<Test>().configureEach { maxHeapSize = "2g"; testLogging { showStandardStreams = true; events("failed"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }; if (film) { outputs.upToDateWhen { false }; System.getProperties().forEach { (k, v) -> if ("$k".startsWith("film.")) systemProperty("$k", "$v") } } }
dependencies {
    testImplementation("junit:junit:4.13.2")
    if (film) testImplementation(files("../out/pen.jar"))
    if (film) for (m in listOf("lwjgl", "lwjgl-opengles", "lwjgl-egl")) { testImplementation("org.lwjgl:$m:3.3.4"); if (m != "lwjgl-egl") testRuntimeOnly("org.lwjgl:$m:3.3.4:natives-macos-arm64") }
    implementation(files("libs/MercuryAndroidSDK-v0.2.2-20250717110238_48b655b3.aar"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
}
// The trailer runs several cameras at once, outside Gradle: this prints what they need
if (film) afterEvaluate { val needs = tasks.named<Test>("testDebugUnitTest").get().classpath; tasks.register("filmPath") { inputs.files(needs); doLast { println("FILMPATH=" + needs.asPath) } } }
