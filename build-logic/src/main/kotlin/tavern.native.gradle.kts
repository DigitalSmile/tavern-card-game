// A module whose JVMs call native libraries through FFM (ADR 0214): SDL, libgoldberry and libgoldberry-media. Its
// tests, and its application when it has one, may use restricted methods. The classifier of the natives for this
// machine is tavern.build.natives.NativeTarget's.
tasks.withType<Test>().configureEach {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

plugins.withId("application") {
    extensions.configure<JavaApplication> {
        applicationDefaultJvmArgs = applicationDefaultJvmArgs + "--enable-native-access=ALL-UNNAMED"
    }
}
