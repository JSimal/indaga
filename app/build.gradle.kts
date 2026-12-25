import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// La keystore de release y sus credenciales viven fuera del repo (carpeta
// /keystore, en .gitignore). Si no existe (ej. en una máquina nueva o CI sin
// secretos), el build de release simplemente queda sin firmar en vez de fallar.
val keystorePropertiesFile = rootProject.file("keystore/keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) load(keystorePropertiesFile.inputStream())
}

android {
    namespace = "com.apkinves.toolbox"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.apkinves.toolbox"
        minSdk = 26
        targetSdk = 34
        versionCode = 49
        versionName = "0.9.4"

        // La app solo tiene textos en español; esto descarta los recursos de
        // idioma que las librerías (Compose/Material3/Navigation) incluyen
        // para decenas de locales que aquí nunca se usan.
        resConfigs("es")
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file("keystore/${keystoreProperties["storeFile"]}")
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    // Capturas de pantalla en la JVM (Robolectric) para revisar el diseño sin
    // emulador: ./gradlew :app:testDebugUnitTest --tests "*Capturas*"
    // Las imágenes quedan en app/build/capturas/. Nada de esto va en el APK.
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/*.version",
                "/META-INF/versions/**",
                "DebugProbesKt.bin",
            )
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Cifrado del historial de casos (datos de investigacion): libreria
    // oficial de Jetpack, ligera, la unica forma correcta de hacer esto sin
    // montar un esquema propio.
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // Google Code Scanner: escaneo de QR/códigos de barras gestionado por
    // Play Services en su propia actividad. Ligero porque no empaqueta
    // CameraX ni el modelo de ML Kit en nuestro APK (los usa desde Play
    // Services), y no necesitamos declarar permiso de cámara nosotros mismos.
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")

    // OCR de «Datos de una captura»: variante de Play Services. La que lleva
    // el modelo dentro del APK lo inflaba de 2,5 a 45 MB (librería nativa por
    // cada procesador). Aquí el modelo lo descarga Play Services una vez (se
    // pide al instalar, ver DEPENDENCIES en el manifest) y después funciona
    // sin conexión; la imagen se procesa en el móvil y no sale de él.
    implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.12.2")
    testImplementation(platform("androidx.compose:compose-bom:2024.06.00"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-tooling-preview")
}
