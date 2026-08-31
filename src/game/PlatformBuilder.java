package game;
import city.cs.engine.*;
import org.jbox2d.common.Vec2;
import java.util.ArrayList;
//PlatformBuilder:
//Responsible for creating all suspended platforms in the game level.
//Platforms are implemented as StaticBody objects in CityEngine, meaning they:
//Do not move or respond to forces
//Can interact with the player or other dynamic bodies
//This class also stores all created platforms for easy access.
//Platform images are passed in per level so each level can have its own look.
public class PlatformBuilder {
    private World world;
    private ArrayList<StaticBody> platforms;
    // Image paths for large and small platforms - set per level via constructor
    private String largePlatformImage;
    private String smallPlatformImage;
    public PlatformBuilder(World world, String largePlatformImage, String smallPlatformImage) {
        this.world = world;
        this.platforms = new ArrayList<>();
        this.largePlatformImage = largePlatformImage;
        this.smallPlatformImage = smallPlatformImage;
    }
    //Create all suspended platforms in the level
    public void createPlatforms() {
        // Create platform shapes
        Shape platformShape = new BoxShape(2, 0.5f);
        Shape platformShapeSmall = new BoxShape(1, 0.5f);

        // Create individual platforms - images come from level-specific paths
        createPlatform(platformShapeSmall, new Vec2(-2, 2f), smallPlatformImage, 6);
        createPlatform(platformShapeSmall, new Vec2(-7, 2f), smallPlatformImage, 6);
        createPlatform(platformShapeSmall, new Vec2(7, 2f), smallPlatformImage, 6);

        createPlatform(platformShape, new Vec2(-15, 0f), largePlatformImage, 6);
        createPlatform(platformShape, new Vec2(15, 0f), largePlatformImage, 6);

        createPlatform(platformShape, new Vec2(-15, -5f), largePlatformImage, 6);
        createPlatform(platformShape, new Vec2(15, -5f), largePlatformImage, 6);
        createPlatform(platformShapeSmall, new Vec2(3, 2f), smallPlatformImage, 6);
        createPlatform(platformShapeSmall, new Vec2(-3, -2f), smallPlatformImage, 6);
        createPlatform(platformShape, new Vec2(7, -3f), largePlatformImage, 6);
        createPlatform(platformShape, new Vec2(-8, -3f), largePlatformImage, 6);
    }
    private void createPlatform(Shape shape, Vec2 position, String imagePath, float imageScale) {
        // Create a new BoxShape for the custom platform
        StaticBody platform = new StaticBody(world, shape);
        platform.setPosition(position);
        platform.addImage(new BodyImage(imagePath, imageScale));
        platforms.add(platform);
    }
    //Get all platforms
    public ArrayList<StaticBody> getPlatforms() {
        return platforms;
    }
}
