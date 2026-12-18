plugins {
    kotlin("jvm")
    `java-library`
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    // JSON 解析（canonical JSON / samplePoints / detailData）
    implementation("com.google.code.gson:gson:2.11.0")
    testImplementation("junit:junit:4.13.2")
    // zip4j：华为导出 ZIP 是 AES 加密，先验其 API（2.11.5）
    testImplementation("net.lingala.zip4j:zip4j:2.11.5")
}

tasks.test {
    useJUnit()
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStandardStreams = true
    }
}
