plugins {
    id("tavern.java-library")
}

// Dependency-free JSON reader/writer shared by the tools and the runtime card catalog, and the record codec
// (ADR 0229) the wire and the Run file share.
