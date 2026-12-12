import java.util.Properties

plugins {
    id("com.android.application")
    jacoco
}

// Dirección del PC donde corre el backend (npm start en /backend).
// Emulador: 10.0.2.2 · Teléfono físico: IP del PC en la misma red Wi‑Fi (agregarla también en network_security_config.xml).
val backendHost: String = providers.gradleProperty("esucar.backendHost").getOrElse("10.0.2.2")

android {
    namespace = "cl.esucar.tutor"
    compileSdk = 37
    defaultConfig {
        applicationId = "cl.esucar.tutor"
        minSdk = 26
        targetSdk = 37
        versionCode = 5
        versionName = "2.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "USUARIOS_URL", "\"http://$backendHost:3001/\"")
        buildConfigField("String", "AVANCES_URL", "\"http://$backendHost:3002/\"")
    }
    // Firma del APK release con keystore/esucar-release.jks (ver keystore.properties en la raíz).
    val firma = Properties().apply {
        val archivo = rootProject.file("keystore.properties")
        if (archivo.exists()) archivo.inputStream().use { load(it) }
    }
    signingConfigs {
        create("release") {
            storeFile = rootProject.file(firma.getProperty("storeFile", "keystore/esucar-release.jks"))
            storePassword = firma.getProperty("storePassword")
            keyAlias = firma.getProperty("keyAlias")
            keyPassword = firma.getProperty("keyPassword")
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.activity:activity-ktx:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    // Consumo de microservicios propios y API externa
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.17")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("io.mockk:mockk:1.13.13")
}

tasks.withType<Test>().configureEach {
    systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
    // Mantiene descargas y bloqueos de las pruebas dentro del proyecto, sin escribir en el perfil personal.
    val testHome = layout.buildDirectory.dir("test-home").get().asFile
    val testTemp = layout.buildDirectory.dir("test-temp").get().asFile
    systemProperty("user.home", testHome.absolutePath)
    systemProperty("java.io.tmpdir", testTemp.absolutePath)
    doFirst { testHome.mkdirs(); testTemp.mkdirs() }
}

// ---------- Cobertura de la LÓGICA con JaCoCo ----------
// La pauta pide ≥ 80 % de la lógica. Se mide sobre dominio, repositorios, adaptadores remotos y ViewModels;
// se excluyen las pantallas (dibujo de vistas), la Activity, la inyección de dependencias,
// las interfaces Retrofit y código generado.
jacoco { toolVersion = "0.8.13" }

tasks.withType<Test>().configureEach {
    extensions.configure(JacocoTaskExtension::class) {
        isIncludeNoLocationClasses = true // necesario para clases cargadas por Robolectric
        excludes = listOf("jdk.internal.*")
    }
}

val exclusionesCobertura = listOf(
    "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
    "**/MainActivity*", "**/TutorApp*", "**/di/**",
    "**/ui/**/*Screen*", "**/ui/components/**", "**/ui/theme/**", "**/ui/navegacion/TutorScreenHost*",
    "**/ui/navegacion/ScreenNavigation*", "**/nativo/**",
    "**/data/remote/UsuariosApi.class", "**/data/remote/AvancesApi.class", "**/data/remote/FeriadosApi.class",
    "**/data/remote/ApiClient*", "**/data/remote/ContentSync*",
)

tasks.register<JacocoReport>("jacocoLogicReport") {
    group = "verification"
    description = "Cobertura de la lógica (pruebas unitarias debug). Reporte en app/build/reports/jacoco/jacocoLogicReport/html/index.html"
    dependsOn("testDebugUnitTest")
    val build = layout.buildDirectory.get().asFile
    // Clases compiladas de la variante debug (la ruta de Kotlin cambia según la versión de AGP).
    classDirectories.setFrom(fileTree(build) {
        include("tmp/kotlin-classes/debug/**/*.class", "intermediates/built_in_kotlinc/debug/**/*.class",
            "intermediates/javac/debug/**/*.class")
        exclude(exclusionesCobertura)
    })
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(fileTree(build) { include("jacoco/testDebugUnitTest.exec") })
    reports { html.required.set(true); xml.required.set(true); csv.required.set(false) }
}

tasks.register<JacocoCoverageVerification>("jacocoLogicVerification") {
    group = "verification"
    description = "Falla si la cobertura de líneas de la lógica es menor al 80 %."
    dependsOn("jacocoLogicReport")
    val reporte = tasks.named<JacocoReport>("jacocoLogicReport").get()
    classDirectories.setFrom(reporte.classDirectories)
    sourceDirectories.setFrom(reporte.sourceDirectories)
    executionData.setFrom(reporte.executionData)
    violationRules { rule { limit { counter = "LINE"; minimum = "0.80".toBigDecimal() } } }
}
