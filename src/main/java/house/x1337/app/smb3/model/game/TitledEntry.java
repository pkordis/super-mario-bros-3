package house.x1337.app.smb3.model.game;

/**
 * Something stored under an id, with a title and a description the author may edit: a level scene or a world map.
 */
public interface TitledEntry {
    String getDescription();
    String getId();
    String getTitle();
    void setDescription(String description);
    void setTitle(String title);
}
