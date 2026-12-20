import tavern.build.checks.CheckAdrIndex
import tavern.build.checks.CheckDisabled
import tavern.build.checks.WriteAdrIndex

// The repository's own checks, on the root project (ADR 0214): disabled tests name an ADR that STATUS.md's Next
// names (ADR 0208), and the ADRs' index is current (ADR 0212). `check` runs both.
plugins {
    base
}

val checkDisabled = tasks.register<CheckDisabled>("checkDisabled") {
    group = "verification"
    description = "Fails on a @Disabled test whose ADR is not in STATUS.md's Next."
    sources.from(fileTree(rootDir) {
        include("*/src/**/*.java")
        exclude("**/build/**")
    })
    status = layout.projectDirectory.file("docs/STATUS.md")
    base = layout.projectDirectory
    marker = layout.buildDirectory.file("checks/disabled.txt")
}

val adrFolder = layout.projectDirectory.dir("docs/adr")
val adrIndex = tasks.register<WriteAdrIndex>("adrIndex") {
    group = "documentation"
    description = "Writes docs/adr/README.md, the ADRs' index."
    adrs = adrFolder
}
val checkAdrIndex = tasks.register<CheckAdrIndex>("checkAdrIndex") {
    group = "verification"
    description = "Fails when docs/adr/README.md is not the index the ADRs make."
    mustRunAfter(adrIndex)
    adrs = adrFolder
    marker = layout.buildDirectory.file("checks/adr-index.txt")
}

tasks.check {
    dependsOn(checkDisabled, checkAdrIndex)
}
