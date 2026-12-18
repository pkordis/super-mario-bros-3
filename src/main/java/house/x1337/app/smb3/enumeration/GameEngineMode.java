package house.x1337.app.smb3.enumeration;

/** Whether the game engine runs for building (the editor's testers, with the build keys live) or for playing. */
public enum GameEngineMode {
    BUILD,
    RUN;

    public boolean allowsBuildKeys() {
        return this == BUILD;
    }
}
