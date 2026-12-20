plugins {
    id("tavern.java-library")
    `java-test-fixtures`
}

// Headless, deterministic rules core: state, actions, events, effect engine (plan section 4.1).
// Test fixtures (Given, TestCards, TestScripts, RandomPlay, EngineHarness) are shared with :cards and :sim tests.
