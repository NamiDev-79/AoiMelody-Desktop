import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
}

kotlin {
    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
            implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.6.2")
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
                implementation("org.eclipse.platform:org.eclipse.swt.win32.win32.x86_64:3.136.0")
                // Metadatos (ID3, Vorbis comments, FLAC, carátulas, letras)
                implementation("net.jthink:jaudiotagger:3.0.1")
                // Analizador japonés (lecturas de kanji) para romaji y hiragana de las letras, sin conexión
                implementation("com.atilika.kuromoji:kuromoji-ipadic:0.9.0")
                // Códigos QR de las tarjetas para compartir
                implementation("com.google.zxing:core:3.5.3")
                // Decodificadores Java Sound SPI: MP3, OGG Vorbis, FLAC
                implementation("com.googlecode.soundlibs:mp3spi:1.9.5.4") { exclude(group = "junit") }
                implementation("com.googlecode.soundlibs:vorbisspi:1.0.3.3") { exclude(group = "junit") }
                implementation("org.jflac:jflac-codec:1.5.2")
                // FFmpeg (JavaCV): M4A/AAC/ALAC, Opus, WebM, WMA, APE, WavPack…
                implementation("org.bytedeco:javacv:1.5.11") {
                    listOf(
                        "opencv", "openblas", "flycapture", "libdc1394", "libfreenect", "libfreenect2",
                        "librealsense", "librealsense2", "videoinput", "artoolkitplus", "leptonica", "tesseract",
                    ).forEach { exclude(group = "org.bytedeco", module = it) }
                }
                implementation("org.bytedeco:ffmpeg:7.1-1.5.11:windows-x86_64")
                implementation("org.bytedeco:javacpp:1.5.11:windows-x86_64")
            }
        }
        val desktopTest by getting {
            dependencies { implementation(kotlin("test")) }
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.aoimelody.MainKt"
        jvmArgs += listOf(
            "-Xmx1g", "-Dfile.encoding=UTF-8", "-Dsun.java2d.uiScale.enabled=true",
            // Recolector serie: menos hilos y memoria, y el montón se encoge cuando sobra sitio
            "-XX:+UseSerialGC", "-Xms32m", "-XX:MinHeapFreeRatio=15", "-XX:MaxHeapFreeRatio=30", "-XX:+UseStringDeduplication",
            // Compilador ligero: la mitad de memoria y de CPU al arrancar; lo pesado (dibujo, audio) ya es nativo o simple
            "-XX:TieredStopAtLevel=1", "-XX:ReservedCodeCacheSize=64m", "-Xss512k",
        )

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "AoiMelody"
            packageVersion = "1.1.0"
            description = "AoiMelody - reproductor de musica local con estetica J-pop"
            vendor = "AoiMelody"
            modules(
                "java.desktop", "java.instrument", "java.logging", "java.management", "java.naming", "java.net.http", "java.sql", "jdk.unsupported",
                // HTTPS con curvas elípticas (letras, traducción, yt-dlp) y letras en Shift-JIS: sin ellos solo fallaría la app instalada
                "jdk.crypto.ec", "jdk.charsets",
            )
            windows {
                iconFile.set(project.file("icons/aoimelody.ico"))
                menuGroup = "AoiMelody"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                upgradeUuid = "6f1c2c1e-8b0a-4d8e-9f3a-a01e1e5a0b11"
            }
        }
    }
}
