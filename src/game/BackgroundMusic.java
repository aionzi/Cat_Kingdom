package game;
import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;

//BackgroundMusic
//Handles loading and looping a music file.
//Each level creates its own instance with its own .wav file.
//Key fix: stop() now calls clip.close() rather than clip.stop().
//clip.stop() only pauses playback — the Clip stays open and its
//loop can resume if start() is called again on a stale reference.
//clip.close() fully releases the audio line so the clip is silent
//and cannot be restarted, preventing old music leaking into new sessions.

public class BackgroundMusic {

    private Clip clip;

    public BackgroundMusic(String filePath) {
        try {
            AudioInputStream audioIn = AudioSystem.getAudioInputStream(new File(filePath));
            clip = AudioSystem.getClip();
            clip.open(audioIn);
            // Start silent — volume is applied by Game.applyVolumeToMusic()
            // via setVolume() before or immediately after play() is called.
            setVolume(0f);
            clip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
            e.printStackTrace();
        }
    }

    // Start playing (or resume from current position).
    public void play() {
        if (clip != null && !clip.isRunning()) {
            clip.start();
        }
    }

    //Permanently stop and release this clip.
    //After calling stop() this instance cannot be reused — create a new
    //BackgroundMusic if you need to play the track again.

    public void stop() {
        if (clip != null) {
            clip.stop();
            clip.close();  // fully release the audio line — prevents ghost playback
            clip = null;   // null out so any stale reference is a no-op
        }
    }

    //Set playback volume.
     // volume  0.0 (silent) → 1.0 (full volume)

    public void setVolume(float volume) {
        if (clip == null) return;
        try {
            FloatControl gain =
                    (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            if (volume <= 0f) {
                gain.setValue(gain.getMinimum());
            } else {
                float dB = 10f * (float) Math.log10(volume);
                dB = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB));
                gain.setValue(dB);
            }
        } catch (IllegalArgumentException e) {
            // exception in case failure in Background music
        }
    }

    //True if the clip is currently playing.
    public boolean isPlaying() {
        return clip != null && clip.isRunning();
    }
}