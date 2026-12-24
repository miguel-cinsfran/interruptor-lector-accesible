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

    signingConfigs {
        if (archivoFirma.exists()) {
            val datos = Properties().apply {
                archivoFirma.inputStream().use { load(it) }
            }
            val ruta = datos.getProperty("archivo")
            val contrasena = datos.getProperty("contrasena")
            val alias = datos.getProperty("alias")
            if (ruta != null && contrasena != null && alias != null) {
                create("release") {
                    storeFile = rootProject.file(ruta).let {
                        if (it.exists()) it else rootProject.file("firma/$ruta")
                    }
                    storePassword = contrasena
                    keyAlias = alias
                    keyPassword = contrasena
                }
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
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
        "compileDebugUnitTestJavaWithJavac"
    ))
    prueba.testClassesDirs = files(provider { original.testClassesDirs.files })
    prueba.classpath = files(provider { original.classpath.files })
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
