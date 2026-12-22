# Showcase

A Compose for Desktop app that shows every component and its states, two example forms (`Forms.kt`), and a light/dark switch.

```bash
./gradlew :apps:showcase:run
```

It has a desktop host only. Without a GPU, for example under Xvfb, Skiko prints a GL warning and renders in software.
