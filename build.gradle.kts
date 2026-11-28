plugins {
    id("java")
}

group = "usa.liez"
version = "2.0"

repositories {
    mavenCentral()
    maven("https://repo.lanink.cn/repository/maven-public/")
    maven("https://jitpack.io")
}

dependencies {
    compileOnly("cn.nukkit:Nukkit:MOT-SNAPSHOT")

    // вместо DataManager — напрямую
    implementation("org.sql2o:sql2o:1.6.0")
    implementation("org.xerial:sqlite-jdbc:3.45.3.0")

    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    archiveFileName.set("BladeProtect.jar")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from({
        configurations.runtimeClasspath.get()
            .filter { it.name.endsWith("jar") }
            .map { zipTree(it) }
    })
}
