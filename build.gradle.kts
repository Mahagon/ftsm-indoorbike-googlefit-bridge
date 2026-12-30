buildscript {
    repositories {
        google()
        // Mirror of Maven Central, tried first because Central limits downloads.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }
    dependencies {
        constraints {
            classpath("com.google.guava:guava:33.7.2-jre")
            classpath("org.bouncycastle:bcpkix-jdk18on:1.87")
            classpath("org.bouncycastle:bcprov-jdk18on:1.87")
            classpath("org.bouncycastle:bcutil-jdk18on:1.87")
            classpath("org.apache.commons:commons-lang3:3.22.0")
            classpath("org.apache.httpcomponents:httpclient:4.5.14")
            classpath("org.bitbucket.b_c:jose4j:0.9.7")
            classpath("org.jdom:jdom2:2.0.6.1")
        }
    }
}

plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
    id("com.google.devtools.ksp") version "2.3.16" apply false
    id("com.diffplug.spotless") version "8.12.0"
}

allprojects {
    configurations.configureEach {
        resolutionStrategy.force(
            "com.google.guava:guava:33.7.2-jre",
            "io.netty:netty-buffer:4.2.22.Final",
            "io.netty:netty-codec:4.2.22.Final",
            "io.netty:netty-codec-http:4.2.22.Final",
            "io.netty:netty-codec-http2:4.2.22.Final",
            "io.netty:netty-codec-socks:4.2.22.Final",
            "io.netty:netty-common:4.2.22.Final",
            "io.netty:netty-handler:4.2.22.Final",
            "io.netty:netty-handler-proxy:4.2.22.Final",
            "io.netty:netty-resolver:4.2.22.Final",
            "io.netty:netty-transport:4.2.22.Final",
            "io.netty:netty-transport-native-unix-common:4.2.22.Final",
            "org.bouncycastle:bcpkix-jdk18on:1.87",
            "org.bouncycastle:bcprov-jdk18on:1.87",
            "org.bouncycastle:bcutil-jdk18on:1.87",
            "org.apache.commons:commons-lang3:3.22.0",
            "org.apache.httpcomponents:httpclient:4.5.14",
            "org.bitbucket.b_c:jose4j:0.9.7",
            "org.jdom:jdom2:2.0.6.1",
            "org.jsoup:jsoup:1.24.1",
        )
    }
}

spotless {
    kotlin {
        target("app/src/**/*.kt")
        ktlint("1.8.0").editorConfigOverride(
            mapOf("ktlint_function_naming_ignore_when_annotated_with" to "Composable"),
        )
    }
    kotlinGradle {
        target("*.gradle.kts", "app/*.gradle.kts")
        ktlint("1.8.0")
    }
    format("misc") {
        target("*.md", ".gitignore", ".github/**/*.yml", ".github/**/*.yaml")
        trimTrailingWhitespace()
        endWithNewline()
    }
}
