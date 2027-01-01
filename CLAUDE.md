# BuildTexturer

Client-only Fabric mod, Minecraft 26.3, Java 25 (set `JAVA_HOME` to a JDK 25).

- Build: `./gradlew jar` (output in `build/libs`)
- Test: `ALSOFT_DRIVERS=null ./gradlew runClientGameTest`. The window is hidden by a test-only mixin and that variable mutes it, so it can run while the user plays. Screenshots land in `build/run/clientGameTest/screenshots`.

Rule: the mod only changes the selected slot after the player's own placement. It must never click, place or send packets itself.
UI texts live in `lang/tr_tr.json` and `lang/en_us.json`; keep both in step.
