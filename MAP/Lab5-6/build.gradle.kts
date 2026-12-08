plugins {
    java
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.postgresql:postgresql:42.7.7")
}

application {
    mainClass.set("socialnetwork.Main")
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}
