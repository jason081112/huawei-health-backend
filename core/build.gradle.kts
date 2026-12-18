plugins {
    kotlin("jvm")
    `java-library`
}

java {
    jvmToolchain(17)
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}

tasks.test {
    useJUnit()
}
