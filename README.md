# Cube Catcher

A small 3D game written in Java with [unigine-java](https://github.com/syncro/unigine-java), the Java bindings for the
[UNIGINE](https://unigine.com) engine. Powered by UNIGINE Technology. Unofficial, not affiliated with UNIGINE.

![Screenshot](screenshot.png)

Catch the falling gold cubes with the platform and avoid the red ones. A missed gold cube or a caught red one costs one of
three lives, and the cubes get faster.

| Key | |
|---|---|
| Left / Right or A / D | move |
| R or Space | play again |
| Esc | quit |

The game pauses while its window is not focused.

## Installation

Needs Linux x86-64, a GPU with Vulkan 1.3, and Java 17 or newer to start Gradle. Gradle downloads JDK 25 for the game if
needed.

1. Install the [UNIGINE SDK Browser](https://unigine.com/get-unigine/), sign in and install SDK 2.22.0.2. The free Community
   edition is enough.
2. In the SDK Browser create a C++ project: *Templates*, choose the empty C++ template, *Create Project*, set *Precision* to
   *Double*. This repository does not contain a UNIGINE project, so everyone creates their own; any name will do. There is no
   C++ to write or compile, the game is all Java. It takes the engine, the ground and the light from the project and does not
   change its files, except for the engine's own caches and settings.
3. Keep the SDK Browser running and signed in while you play: the project contains a development build of the engine, which
   checks the license through it. Release builds of the engine do not need it.
4. Run the game:

```bash
git clone https://github.com/syncro/unigine-cube-catcher.git
cd unigine-cube-catcher
UNIGINE_SDK_BROWSER_PROJECT=/path/to/unigine/project ./gradlew run
```

The first start can take a few minutes on a slow computer: Gradle downloads what it needs and the engine compiles its shaders.

`unigineSdkBrowserProject=/path/to/unigine/project` in `gradle.properties` works too. The project directory is the one with `bin/` and
`data/`.

## Options

```bash
./gradlew run -Dautoplay=true                 # the platform plays by itself
./gradlew run -Dseconds=30                    # quit after 30 seconds
./gradlew run -Dworld=my_world                # another world of the project; default: the first one
./gradlew run --args="-main_window_size 1920 1080"
```

## Problems

- **"Failed to connect to SDK Browser"**: start the SDK Browser, sign in, and run the game again.
- **`libUnigine_double_x64.so` not found**: the UNIGINE project was created with single precision.
- **"These bindings are for UNIGINE SDK 2.22.0.2"**: the UNIGINE project uses another SDK release. Upgrade it in the SDK
  Browser or create a new one.
- **Slow on a laptop GPU**: use a smaller window, for example `--args="-main_window_size 960 540"`.

## License

[MIT](LICENSE). It covers this project only, not UNIGINE itself, which has its own [license](https://unigine.com/en/company/legal/).
