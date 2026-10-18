// A module whose JVMs call native libraries through FFM (ADR 0214): Goldberry's SDL, libgoldberry and FFmpeg. Its
// tests, and its application when it has one, may use restricted methods. The classifier of the natives for this
// machine is gwent.build.natives.NativeTarget's.
tasks.withType<Test>().configureEach {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

plugins.withId("application") {
    extensions.configure<JavaApplication> {
        applicationDefaultJvmArgs = applicationDefaultJvmArgs + "--enable-native-access=ALL-UNNAMED"
    }
}
