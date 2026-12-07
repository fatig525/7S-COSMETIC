# 7Sins Cosmetics (Fabric, Minecraft 1.21.11, Java 21)

Build (needs internet the first time):

    gradle wrapper --gradle-version 9.2.1    # generates gradlew + wrapper jar
    ./gradlew build                          # jar in build/libs/
    ./gradlew runClient                      # test in-game

Install the mod jar on BOTH client and server (server needs it for sync + death animations).
Press M in game to open the menu.

Packages: data (catalogue) | net (payloads) | client.gui | client.render | client.fx | client.mixin
