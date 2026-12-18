# Game enums

An enum annotated `@GameEnum` (`annotation.GameEnum`) does not take its constants' properties in a constructor. They
live in `src/main/resources/game-enums/<fully qualified name>.json` and are set on the constants when the application
starts.

## The enums

Every enum whose constants had more than one constructor property:

`BrowseTableOwner.Field`, `EnemyType`, `FadeProfile`, `FireworksFade`, `ItemType`, `LevelCompletionCardType`,
`LevelObjectTypeMultiTiled`, `LevelObjectTypeSingleTiled`, `LevelSceneLayerType`, `MusicTrack`, `PortalType`,
`PiranhaPlantMode`, `SlopeProfile`, `SoundEffect`, `TileType`, `ToadHouseType`, `VirtualLevelObjectType`, `VirtualObjectType`, `WoodenPlatformBehaviour`, `WorldMapLayerType`,
`WorldMapObjectTypeSingleTiled`.

Enums with one property or none keep their constructors.

## The file

- **Name:** the enum's fully qualified class name, a nested enum's `$` written as a dot:
  `house.x1337.app.smb3.enumeration.TileType.json`,
  `house.x1337.app.smb3.ui.editor.component.browse.core.BrowseTableOwner.Field.json` (`GameEnumHydrator.resourceOf`).
- **Shape:** one root attribute per constant, holding one attribute per property, named as the field:

  ```json
  {
    "AIR": { "order": 0, "label": "Air" },
    "DECORATIONS_AIR": { "order": 1, "label": "Decorations (Air)" }
  }
  ```

- **Values:**

  | Field type | Written as |
  |---|---|
  | `String`, numbers, `boolean`, arrays | JSON as is |
  | an enum, when the field's type is that enum | the constant's name: `"STATIC_ENVIRONMENT"` |
  | a `List` of enums | a JSON array of constant names: `["LEVEL_SCENE", "WORLD_MAP"]` (`TileType.context`) |
  | `Class` | the class name: `"house.x1337.app.smb3.game.object.level.enemy.goomba.goomba.Goomba"` |
  | anything else (an interface such as `LevelObjectType` or `EnemyMode`, `Color`, `VariantData`) | `"<class name>#<public static field>"`: `"java.awt.Color#YELLOW"`, `"house.x1337.app.smb3.enumeration.enemy.GoombaMode#RED"` |
  | `null` | `null` (not allowed for a primitive) |

  A `Class` is loaded without being initialised, so naming a class never runs its static code early.

## The rules, checked on every start

`GameEnumHydrator.hydrate` throws `IllegalStateException`, naming the file and the reason, when:

- the file is missing, or its root is not an object;
- a constant is missing from the file, or the file names a constant the enum does not have;
- the constants do not all have the same properties;
- a property is not a declared instance field of the enum, or the field is `final`;
- a `#` reference is not a public static field, or holds a value of the wrong type.

So a typo stops the application (and the test run) at once instead of leaving a property at its default.

## Read-only from outside

The fields are `private` and not `final` (reflection sets them), and the enums only have Lombok `@Getter`s, no
setters. To the rest of the code a property can only be read. `GameEnumHydratorTest.propertiesAreReadOnly` checks it
for every game enum.

## When they are hydrated

- **Application:** `config.enumeration.GameEnumProcessor`, a `BeanFactoryPostProcessor` with the highest precedence,
  calls `GameEnumHydrator.hydrateAll()` before any bean is created. `hydrateAll` finds the enums by scanning
  `house.x1337.app.smb3` for `@GameEnum` (Spring's class path scanner reads the class files, it does not load them).
- **Tests:** most tests run without Spring, so `GameEnumLauncherSessionListener` (test sources, registered in
  `src/test/resources/META-INF/services/org.junit.platform.launcher.LauncherSessionListener`, needs the
  `junit-platform-launcher` test dependency) does the same once, before any test class is loaded.
- Hydrating again sets the same values, so a test that starts a Spring context is harmless.

## Static state built from properties

An enum's static fields are initialised when the class is loaded, which is before hydration. Anything static derived
from a property must therefore be built on first use:

- `LevelSceneLayerType.foregroundLayers()` reads a holder class (`ForegroundLayers`) built on its first call.
- `FireworksFade` reads its grid file on the first `isBright` / `isSeen`, as the path is only known after hydration.
- Lombok `@Getter(lazy = true)` fields (`LevelSceneLayerType.z`, `layerName`) are computed on first call, after
  hydration.

The same holds for other classes: a static field reading a game enum property is only safe in a class that is first
used by a bean or a test, never during start-up before the processor runs.

## Adding one

1. Annotate the enum `@GameEnum` and `@Getter`, drop its constructor and the constructor arguments of its constants,
   make the properties `private` and not `final`.
2. Write `game-enums/<fully qualified name>.json` with every constant and property.
3. Add the enum to `GameEnumHydratorTest.gameEnums()`.

A test-only enum that is meant to fail must not carry `@GameEnum`: the test run hydrates every annotated enum on the
class path before starting. `GameEnumHydratorTest` calls `hydrate` on its own enums directly, with their files in
`src/test/resources/game-enums/`.
