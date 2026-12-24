import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val archivoFirma = rootProject.file("firma/firma.properties")

android {
    namespace = "com.miguelcinsfran.interruptorlector"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.miguelcinsfran.interruptorlector"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    signingConfigs {
        if (archivoFirma.isFile) {
            create("firma") {
                val propiedades = Properties().apply {
                    archivoFirma.inputStream().use { load(it) }
                }
                val ruta = File(propiedades.getProperty("archivo"))
                storeFile = if (ruta.isAbsolute) ruta else rootProject.file(ruta)
                storePassword = propiedades.getProperty("contrasena")
                keyAlias = propiedades.getProperty("alias")
                keyPassword = propiedades.getProperty("contrasena")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (archivoFirma.isFile) {
                signingConfig = signingConfigs.getByName("firma")
            }
        }
    }
}

dependencies {
    testImplementation(libs.junit)
}

gradle.projectsEvaluated {
    val depuracion = tasks.named<Test>("testDebugUnitTest")
    val prueba: Test = tasks.replace("test", Test::class)
    val original = depuracion.get()
    prueba.outputs.upToDateWhen { false }
    prueba.setDependsOn(listOf(
        "compileDebugKotlin",
        "bundleDebugClassesToRuntimeJar",
        "compileDebugUnitTestKotlin",
        "compileDebugUnitTestJavaWithJavac",
    ))
    prueba.testClassesDirs = files(provider { original.testClassesDirs.files })
    prueba.classpath = files(provider { original.classpath.files })
    prueba.useJUnit()
}

tasks.withType<Test>().configureEach {
    testLogging {
        events("failed")
    }
    addTestListener(object : TestListener {
        override fun beforeSuite(suite: TestDescriptor) {}
        override fun afterSuite(suite: TestDescriptor, result: TestResult) {
            if (suite.parent == null) {
                println("${result.testCount} tests completed, ${result.failedTestCount} failed")
            }
        }
        override fun beforeTest(testDescriptor: TestDescriptor) {}
        override fun afterTest(testDescriptor: TestDescriptor, result: TestResult) {}
    })
}
