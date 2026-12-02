package traben.resource_explorer.explorer.display.detail.entries;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;
import traben.resource_explorer.ResourceExplorerClient;
import traben.resource_explorer.explorer.display.resources.entries.ResourceFileEntry;

class SoundPlayer implements SoundInstance {

    private final String id;
    private final Sound sound;
    private WeighedSoundEvents soundEvent = null;

    SoundPlayer(ResourceFileEntry fileEntry) {
        id = "re_" + fileEntry.getDisplayName() + "2";
        sound = new Sound(Identifier.fromNamespaceAndPath(ResourceExplorerClient.MOD_ID,"re_" + fileEntry.getDisplayName()),
                (a) -> 1, (a) -> 1, 1, Sound.Type.FILE, true, true, 1) {
            @Override
            public Identifier getPath() {
                return fileEntry.identifier;
            }
        };
    }

    @Override
    public Identifier getIdentifier() {
        return Identifier.parse(id);
    }

    @Nullable
    @Override
    public WeighedSoundEvents getOrResolve(SoundManager soundManager) {
        if (soundEvent == null) soundEvent = new WeighedSoundEvents(getIdentifier(), "wat");
        return soundEvent;
    }

    @Nullable
    @Override
    public WeighedSoundEvents getSoundEvent() {
        return soundEvent;
    }

    @Override
    public Sound getSound() {
        return sound;
    }

    @Override
    public SoundSource getSource() {
        return SoundSource.MASTER;
    }

    @Override
    public boolean isLooping() {
        return false;
    }

    @Override
    public boolean isRelative() {
        return false;
    }

    @Override
    public int getDelay() {
        return 0;
    }

    @Override
    public float getVolume() {
        return 1;
    }

    @Override
    public float getPitch() {
        return 1;
    }

    @Override
    public double getX() {
        return 0;
    }

    @Override
    public double getY() {
        return 0;
    }

    @Override
    public double getZ() {
        return 0;
    }

    @Override
    public Attenuation getAttenuation() {
        return Attenuation.NONE;
    }
}
