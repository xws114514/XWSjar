plugins {
    java
}

group = "com.yourname"
version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://jitpack.io")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.1-R0.1-SNAPSHOT")
    compileOnly("com.github.Slimefun:Slimefun4:RC-37")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

// 强制告诉 Gradle 去哪里找代码和资源文件
sourceSets {
    main {
        java.setSrcDirs(listOf("src/main/java"))
        resources.setSrcDirs(listOf("src/main/resources"))
    }
}

// 强制让 Java 编译器使用 UTF-8，防止终端里出现中文乱码报错
tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}