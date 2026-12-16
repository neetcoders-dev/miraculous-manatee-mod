package net.neetcoders.miraculousmanatee.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neetcoders.miraculousmanatee.MiraculousManateeMod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sound events. The actual .ogg files each one plays are listed in {@code assets/miraculousmanatee/sounds.json}. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister
            .create(Registries.SOUND_EVENT, MiraculousManateeMod.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> MANATEE_JUMPSCARE = register("manatee_jumpscare");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(MiraculousManateeMod.id(name)));
    }
}
