package game;
import city.cs.engine.*;
import org.jbox2d.common.Vec2;
import java.util.ArrayList;
public class GroundBuilder {
    private World world;
    private ArrayList<StaticBody> groundSegments;
    //Image path used for both the main ground and ground segments.
    //Each level passes its own image when constructing GroundBuilder.
    private String groundImagePath;
    public GroundBuilder(World world, String groundImagePath) {
        this.world = world;
        this.groundSegments = new ArrayList<>();
        this.groundImagePath = groundImagePath;
    }
    //Create the main ground platform and ground segments

    public void createGround() {
        // Make a main ground platform
        Shape shape = new BoxShape(60, 1f);
        StaticBody ground = new StaticBody(world, shape);
        ground.setPosition(new Vec2(0f, -11.5f));
        ground.addImage(new BodyImage(groundImagePath, 0.5f));
        //ground.setAlwaysOutline(true); // Shows  outline - delete later if needed
        // Store so destroyGround() cleans it up too
        groundSegments.add(ground);
        // Create ground segments
        createGroundSegments();
    }
    //Create individual ground segments that tile across the level

    private void createGroundSegments() {
        float groundSegmentWidth = 1f;      // width
        float groundSegmentHeight = 0.5f;   // height
        float groundStartX = -30f;          // starting x position left hand side
        float groundY = -11.5f;             // y position for ground
        for (int i = 0; i < 70; i++) {
            Shape groundShape = new BoxShape(groundSegmentWidth / 2, groundSegmentHeight);
            StaticBody groundSegment = new StaticBody(world, groundShape);
            //Position each segment next to the previous one
            groundSegment.setPosition(new Vec2(groundStartX + (i * groundSegmentWidth), groundY));
            //Add image to segment - uses level-specific image path
            groundSegment.addImage(new BodyImage(groundImagePath, 1.0f));
            //Store reference
            groundSegments.add(groundSegment);
        }
    }
    //Get all ground segments
    public ArrayList<StaticBody> getGroundSegments() {
        return groundSegments;
    }
    //Get the Y position of the ground level
    public float getGroundLevel() {
        return -11.5f;
    }
    //Destroys all ground bodies created by this builder.
    //Called during level cleanup so ground does not persist into the next level.

    public void destroyGround() {
        for (StaticBody segment : groundSegments) {
            segment.destroy();
        }
        groundSegments.clear();
    }
}
